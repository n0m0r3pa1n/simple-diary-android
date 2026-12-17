package com.nmp90.mysimplediary.ondeviceai

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.EmbeddingOptions
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.InputData
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sqrt

/** LiteRT-LM from Google, the same library for both models. */
class LiteEngines : Engines {
    override suspend fun reader(model: File): Reader? = started { EmbeddingEngine(EmbeddingEngineConfig(model.path, Backend.CPU(), cacheDir = model.parent)).also { it.initialize() }.let(::LiteReader) }
    override suspend fun writer(model: File): Writer? = started { gpu(model) ?: Engine(EngineConfig(model.path, Backend.CPU(), cacheDir = model.parent)).also { it.initialize() }.let(::LiteWriter) }
    /** Several times faster, where the phone has one that is good for it. */
    private fun gpu(model: File): Writer? = try { Engine(EngineConfig(model.path, Backend.GPU(), cacheDir = model.parent)).also { it.initialize() }.let(::LiteWriter) } catch (_: Exception) { null }

    /** Phones differ. One without the right processor fails in its own way, also while the library itself is loaded. */
    private suspend fun <T> started(start: () -> T): T? = withContext(Dispatchers.Default) { try { start() } catch (e: CancellationException) { throw e } catch (_: Exception) { null } catch (_: LinkageError) { null } }
}

private class LiteReader(private val engine: EmbeddingEngine) : Reader {
    private val one = Mutex()
    override suspend fun read(text: String): FloatArray = one.withLock { withContext(Dispatchers.Default) { unit(engine.computeEmbedding(listOf(InputData.Text(text)), EmbeddingOptions()).embedding) } }
    override fun close() = engine.close()
}

internal fun unit(v: FloatArray): FloatArray { val n = sqrt(v.sumOf { (it * it).toDouble() }).toFloat(); return if (n == 0f) v else FloatArray(v.size) { v[it] / n } }

private class LiteWriter(private val engine: Engine) : Writer {
    override fun write(rules: String, text: String): Flow<String> = flow {
        // The most likely word each time, so that the same diary gives the same answer.
        engine.createConversation(ConversationConfig(systemInstruction = Contents.of(rules), samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0))).use { talk ->
            talk.sendMessageAsync(text).map { m -> m.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text } }.collect { emit(it) }
        }
    }.flowOn(Dispatchers.Default)
    override fun close() = engine.close()
}
