package com.nmp90.mysimplediary.photos.impl.data

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.nmp90.mysimplediary.photos.impl.domain.Camera
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import java.io.File

class CameraFiles : FileProvider()

@Inject @ContributesBinding(AppScope::class)
class PhoneCamera(private val context: Context) : Camera {
    private val folder = File(context.cacheDir, "camera")
    override val there: Boolean get() = context.packageManager.resolveActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE), 0) != null
    override fun film(): String { clear(); folder.mkdirs(); return FileProvider.getUriForFile(context, "${context.packageName}.camera", File(folder, "photo.jpg")).toString() }
    override fun clear() { folder.deleteRecursively() }
}
