import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private fun no(from: String, to: String, tests: Boolean = false) = assertNotNull("$from -> $to", ModuleRules.project(from, to, tests))
    private fun yes(from: String, to: String, tests: Boolean = false) = assertNull("$from -> $to", ModuleRules.project(from, to, tests))

    @Test fun `common knows no feature`() { no(":common:ui", ":feature:notes:api"); no(":common:testing", ":feature:notes:api", true); no(":common:drive:impl", ":feature:backup:api"); yes(":common:richtext", ":common:markdown") }
    @Test fun `impl is seen only by the app`() { no(":feature:journal:impl", ":feature:editor:impl"); no(":feature:journal:impl", ":feature:editor:impl", true); no(":feature:plus:impl", ":common:billing:impl"); yes(":feature:plus:impl", ":common:billing:api"); yes(":app", ":feature:editor:impl"); yes(":feature:journal:impl", ":feature:editor:api") }
    @Test fun `api stays small`() { no(":feature:editor:api", ":common:ui"); no(":feature:editor:api", ":feature:editor:impl"); yes(":feature:editor:api", ":feature:notes:api"); yes(":feature:editor:api", ":common:base") }
    @Test fun `database belongs to notes and tracking`() { no(":feature:search:impl", ":common:database"); yes(":feature:notes:impl", ":common:database"); yes(":feature:tracking:impl", ":common:database") }
    @Test fun `who talks to the outside has one owner`() { no(":feature:editor:impl", ":common:billing"); no(":feature:yourdata:impl", ":common:drive"); yes(":feature:plus:impl", ":common:billing"); yes(":feature:backup:impl", ":common:drive"); yes(":app", ":common:billing") }
    @Test fun `test helpers stay in tests`() { no(":feature:editor:impl", ":common:uitesting"); yes(":feature:editor:impl", ":common:uitesting", true) }
    @Test fun `nobody uses the app`() { no(":feature:notes:impl", ":app") }
    @Test fun `api shows only portable libraries`() {
        for (l in listOf("androidx.room:room-runtime", "androidx.compose.ui:ui", "dev.zacsweers.metro:runtime")) assertNotNull(l, ModuleRules.library(":feature:notes:api", l))
        for (l in listOf("androidx.navigation3:navigation3-runtime", "androidx.paging:paging-common", "org.jetbrains.kotlinx:kotlinx-datetime")) assertNull(l, ModuleRules.library(":feature:notes:api", l))
        assertNull(ModuleRules.library(":feature:notes:impl", "androidx.room:room-runtime"))
    }

    private fun src(module: String, pkg: String, body: String, set: String = "main") = SourceRules.Source(module, set, "F.kt", "package com.nmp90.mysimplediary.$pkg\n\n$body")
    private fun bad(vararg s: SourceRules.Source) = SourceRules.check(s.toList())
    private val impl = ":feature:notes:impl"

    @Test fun `domain is portable and knows only itself`() {
        for (i in listOf("android.content.Context", "java.time.LocalDate", "androidx.room.Dao", "com.nmp90.mysimplediary.notes.impl.data.Row", "com.nmp90.mysimplediary.notes.api.ui.NotesKey")) assertEquals(i, 1, bad(src(impl, "notes.impl.domain", "import $i")).size)
        assertTrue(bad(src(impl, "notes.impl.domain", "import androidx.paging.PagingData\nimport kotlinx.datetime.LocalDate\nimport com.nmp90.mysimplediary.notes.api.domain.Note")).isEmpty())
    }
    @Test fun `api and base are portable`() { assertEquals(1, bad(src(":feature:notes:api", "notes.api.domain", "import java.util.Date")).size); assertEquals(1, bad(src(":common:base", "base", "import java.util.Date")).size); assertTrue(bad(src(":feature:notes:api", "notes.api.ui", "import androidx.navigation3.runtime.NavKey")).isEmpty()) }
    @Test fun `ui does not read data`() = assertEquals(1, bad(src(impl, "notes.impl.ui", "import com.nmp90.mysimplediary.notes.impl.data.NotesDao")).size)
    @Test fun `every file has a layer`() = assertEquals(1, bad(src(impl, "notes.impl.stuff", "")).size)
    @Test fun `no colors or texts in a screen`() {
        for (l in listOf("val c = Color(0xFF00FF00)", "val c = Color.Red", "Text(\"Save\")", "Icon(contentDescription = \"Назад\")")) assertEquals(l, 1, bad(src(impl, "notes.impl.ui", l)).size)
        assertTrue(bad(src(impl, "notes.impl.ui", "Text(\"\$count\"); val c = Color.Transparent; Text(\"·\")")).isEmpty())
    }
    @Test fun `a screen without tests is an error`() {
        val s = src(impl, "notes.impl.ui", "@Composable\ninternal fun NotesScreen(state: Int) {}"); val ui = src(impl, "notes.impl.ui", "class NotesScreenTest", "androidTest"); val pic = src(impl, "notes.impl.ui", "class NotesScreenPictureTest", "test")
        assertEquals(2, bad(s).size); assertEquals(1, bad(s, ui).size); assertEquals(1, bad(s, pic).size); assertTrue(bad(s, ui, pic).isEmpty())
        assertEquals(2, bad(src(impl, "notes.impl.ui", "@Composable internal fun TagsSheet() {}")).size)
    }
    @Test fun `every address has exactly one screen`() {
        val key = src(":feature:notes:api", "notes.api.ui", "@Serializable public data class NoteKey(val id: Long = 1, val day: String? = null) : NavKey\npublic data object ListKey : NavKey"); fun draws(k: String) = src(impl, "notes.impl.di", "screen<$k> {}")
        assertEquals(2, SourceRules.checkScreens(listOf(key)).size); assertTrue(SourceRules.checkScreens(listOf(key, draws("NoteKey"), draws("ListKey"))).isEmpty())
        assertEquals(1, SourceRules.checkScreens(listOf(key, draws("NoteKey"), draws("NoteKey"), draws("ListKey"))).size); assertEquals(1, SourceRules.checkScreens(listOf(draws("LostKey"))).size)
    }
}
