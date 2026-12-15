package com.nmp90.mysimplediary.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.nmp90.mysimplediary.base.Words
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import kotlin.reflect.KClass

/** What a feature hands to the app for each of its addresses. A sheet is shown over the screen it was opened from. */
class Screen<K : NavKey>(val key: KClass<K>, val serializer: KSerializer<K>, val sheet: Boolean, val content: @Composable (K) -> Unit)

inline fun <reified K : NavKey> screen(sheet: Boolean = false, noinline content: @Composable (K) -> Unit): Screen<K> = Screen(K::class, serializer<K>(), sheet, content)

/** A place in the bar at the bottom. A feature that is not ready adds none, so nothing empty is ever shown. */
class Tab(val key: NavKey, val position: Int, val label: Words, val icon: ImageVector)

/** Where the app goes from any screen. Features get this and never see who draws the next screen. */
interface Navigator {
    fun goTo(key: NavKey)
    fun back()
    fun openTab(key: NavKey)
}
