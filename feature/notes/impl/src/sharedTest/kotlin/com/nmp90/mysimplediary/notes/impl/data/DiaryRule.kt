package com.nmp90.mysimplediary.notes.impl.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.DiaryFile
import org.junit.rules.ExternalResource
import java.io.File

/** A real diary in a real file, empty before each test. */
class DiaryRule : ExternalResource() {
    private val context: Context = ApplicationProvider.getApplicationContext()
    val clock = FakeClock()
    val file = DiaryFile(context, clock, DiaryDispatchers())
    lateinit var db: DiaryDatabase private set
    val notes by lazy { StoredNotes(db, clock) }
    val trash by lazy { StoredTrash(db, clock) }
    val versions by lazy { StoredVersions(db, clock) }
    override fun before() { file.file.parentFile!!.run { deleteRecursively(); mkdirs() }; File(context.noBackupFilesDir, "before-2.0").deleteRecursively(); db = file.database() }
    override fun after() = db.close()
}
