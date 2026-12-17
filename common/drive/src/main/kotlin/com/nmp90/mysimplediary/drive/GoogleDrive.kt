package com.nmp90.mysimplediary.drive

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.add
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.time.Instant

/** Gives the key for one hour that Google asks for with every call. */
interface DriveKeys { suspend fun knock(): Pair<Door, String?>; suspend fun answered(data: Intent?): String? }

class GoogleKeys(private val context: Context) : DriveKeys {
    private val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.appdata"))).build()
    private suspend fun <T> Task<T>.wait(): Result<T> = suspendCancellableCoroutine { go -> addOnCompleteListener { t -> go.resume(if (t.isSuccessful) Result.success(t.result) else Result.failure(t.exception ?: IOException("no reason"))) } }

    override suspend fun knock(): Pair<Door, String?> = Identity.getAuthorizationClient(context).authorize(request).wait().fold({ r: AuthorizationResult ->
        val screen = r.pendingIntent; if (r.hasResolution() && screen != null) Door.Ask(screen.intentSender) to null else r.accessToken.let { if (it == null) Door.Closed(Outcome.Reason.NotAllowed) to null else Door.Open to it }
    }, { e -> Door.Closed(if ((e as? ApiException)?.statusCode in setOf(CommonStatusCodes.NETWORK_ERROR, CommonStatusCodes.TIMEOUT, CommonStatusCodes.INTERRUPTED)) Outcome.Reason.NoConnection else Outcome.Reason.NotAllowed) to null })

    override suspend fun answered(data: Intent?): String? = try { data?.let { Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(it).accessToken } } catch (_: ApiException) { null }
}

/** Talks to Google Drive directly, without its large library: there are four calls. */
class GoogleDrive(private val keys: DriveKeys, private val at: String = "https://www.googleapis.com", private val io: CoroutineDispatcher = Dispatchers.IO) : Drive {
    @Volatile private var key: String? = null

    override suspend fun knock(from: Activity?): Door { val (door, k) = keys.knock(); key = k; return door }
    override suspend fun answered(data: Intent?): Boolean { key = keys.answered(data); return key != null }

    override suspend fun files(): Outcome<List<DriveFile>> {
        val all = ArrayList<DriveFile>(); var page: String? = null
        do {
            val next = page?.let { "&pageToken=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
            val json = when (val a = json("/drive/v3/files?spaces=appDataFolder&pageSize=1000&fields=nextPageToken,files(id,name,size,createdTime)$next")) { is Outcome.Failed -> return a; is Outcome.Done -> a.value }
            for (f in json["files"] as? JsonArray ?: return Outcome.Failed(Outcome.Reason.Damaged)) f.jsonObject.run { all += DriveFile(text("name").orEmpty(), text("size")?.toLongOrNull() ?: 0, text("createdTime")?.let { Instant.parseOrNull(it) }?.toEpochMilliseconds() ?: 0, text("id").orEmpty()) }
            page = json.text("nextPageToken")
        } while (page != null)
        return Outcome.Done(all)
    }

    override suspend fun read(file: DriveFile): Outcome<ByteArray> = call("GET", "/drive/v3/files/${file.id}?alt=media")
    override suspend fun delete(file: DriveFile): Outcome<Unit> = when (val a = call("DELETE", "/drive/v3/files/${file.id}", gone = true)) { is Outcome.Done -> Outcome.Done(Unit); is Outcome.Failed -> a }

    override suspend fun write(name: String, bytes: ByteArray): Outcome<Unit> {
        val before = when (val a = json("/drive/v3/files?spaces=appDataFolder&fields=files(id)&q=${URLEncoder.encode("name = '$name'", "UTF-8")}")) { is Outcome.Failed -> return a; is Outcome.Done -> (a.value["files"] as? JsonArray)?.mapNotNull { it.jsonObject.text("id") }.orEmpty() }
        val about = buildJsonObject { put("name", name); put("parents", buildJsonArray { add("appDataFolder") }) }.toString(); val edge = "diary-${bytes.size}-edge"
        val head = "--$edge\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$about\r\n--$edge\r\nContent-Type: application/octet-stream\r\n\r\n".encodeToByteArray(); val tail = "\r\n--$edge--".encodeToByteArray()
        val sent = call("POST", "/upload/drive/v3/files?uploadType=multipart&fields=id", "multipart/related; boundary=$edge", listOf(head, bytes, tail)); if (sent is Outcome.Failed) return sent
        for (id in before) delete(DriveFile(name, 0, 0, id)).let { if (it is Outcome.Failed) return it }
        return Outcome.Done(Unit)
    }

    private fun JsonObject.text(name: String) = get(name)?.jsonPrimitive?.contentOrNull
    private suspend fun json(path: String): Outcome<JsonObject> = when (val a = call("GET", path)) { is Outcome.Failed -> a; is Outcome.Done -> runCatching { Json.parseToJsonElement(a.value.decodeToString()).jsonObject }.fold({ Outcome.Done(it) }, { Outcome.Failed(Outcome.Reason.Damaged) }) }

    /** Once more with a fresh key when the old one has run out. */
    private suspend fun call(method: String, path: String, type: String? = null, body: List<ByteArray> = emptyList(), gone: Boolean = false): Outcome<ByteArray> {
        repeat(2) { again ->
            val k = key ?: run { val door = knock(null); when (door) { is Door.Closed -> return Outcome.Failed(door.why); is Door.Ask -> return Outcome.Failed(Outcome.Reason.NotAllowed); Door.Open -> key!! } }
            val (code, answer) = try { withContext(io) { once(method, path, k, type, body) } } catch (_: IOException) { return Outcome.Failed(Outcome.Reason.NoConnection) }
            when {
                code in 200..299 -> return Outcome.Done(answer)
                code == 404 && gone -> return Outcome.Done(answer)
                code == 401 && again == 0 -> key = null
                code == 401 -> return Outcome.Failed(Outcome.Reason.NotAllowed)
                code == 403 -> return Outcome.Failed(why(answer))
                code == 429 || code >= 500 -> return Outcome.Failed(Outcome.Reason.NoConnection)
                else -> return Outcome.Failed(Outcome.Reason.Damaged)
            }
        }
        return Outcome.Failed(Outcome.Reason.NotAllowed)
    }
    private fun why(answer: ByteArray): Outcome.Reason {
        val reason = runCatching { Json.parseToJsonElement(answer.decodeToString()).jsonObject["error"]!!.jsonObject["errors"]!!.jsonArray.first().jsonObject.text("reason") }.getOrNull()
        return when (reason) { "storageQuotaExceeded" -> Outcome.Reason.NoSpace; "rateLimitExceeded", "userRateLimitExceeded" -> Outcome.Reason.NoConnection; else -> Outcome.Reason.NotAllowed }
    }

    private fun once(method: String, path: String, key: String, type: String?, body: List<ByteArray>): Pair<Int, ByteArray> {
        val c = URL(at + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method; c.connectTimeout = 20_000; c.readTimeout = 60_000; c.setRequestProperty("Authorization", "Bearer $key")
            if (type != null) { c.doOutput = true; c.setRequestProperty("Content-Type", type); c.setFixedLengthStreamingMode(body.sumOf { it.size }); c.outputStream.use { o -> body.forEach(o::write) } }
            val code = c.responseCode; return code to ((if (code < 400) c.inputStream else c.errorStream)?.use { it.readBytes() } ?: ByteArray(0))
        } finally { c.disconnect() }
    }
}
