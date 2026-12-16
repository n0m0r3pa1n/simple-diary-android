package com.nmp90.mysimplediary.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * A history for each tab. Back from another tab leads to the first one, and from the first one out of the app.
 * Everything can be written down with [save], because the system may close the app at any moment.
 */
class BackStacks(tabs: Collection<Tab>, screens: Collection<Screen<*>>) : Navigator {
    val tabs = tabs.sortedBy(Tab::position)
    val screens: Map<kotlin.reflect.KClass<*>, Screen<*>> = screens.associateBy(Screen<*>::key)
    private val first = this.tabs.first().key
    private val stacks = mutableStateMapOf<NavKey, SnapshotStateList<NavKey>>()
    var tab: NavKey by mutableStateOf(first); private set

    /** True while the person must finish something first, such as choosing a look the first time. */
    private val gate = mutableStateListOf<NavKey>()

    init {
        val twice = screens.groupBy(Screen<*>::key).filterValues { it.size > 1 }.keys
        require(twice.isEmpty()) { "more than one screen for $twice" }
        this.tabs.forEach { require(it.key::class in this.screens) { "no screen for the tab ${it.key}" }; stacks[it.key] = mutableStateListOf(it.key) }
    }

    fun stackOf(tab: NavKey): List<NavKey> = stacks.getValue(tab)

    /** The tabs whose entries are on screen or under it, the first one lowest. */
    val inUse: List<NavKey> get() = if (tab == first) listOf(first) else listOf(first, tab)
    val current: NavKey get() = gate.lastOrNull() ?: stacks.getValue(tab).last()
    /** The first screen of the gate, or null when the way is open. */
    val gated: NavKey? get() = gate.firstOrNull()
    val gateStack: List<NavKey> get() = gate
    val canGoBack: Boolean get() = if (gate.isEmpty()) tab != first || stacks.getValue(tab).size > 1 else gate.size > 1

    override fun goTo(key: NavKey) {
        if (gate.isEmpty() && key in stacks) return openTab(key)
        require(key::class in screens) { "no screen for $key" }
        if (gate.isNotEmpty()) { if (gate.last() != key) gate.add(key); return }
        // A second tap on the same button must not open the screen twice.
        if (stacks.getValue(tab).last() != key) stacks.getValue(tab).add(key)
    }

    override fun back() { if (gate.isNotEmpty()) { if (gate.size > 1) gate.removeAt(gate.lastIndex); return }; val stack = stacks.getValue(tab); if (stack.size > 1) stack.removeAt(stack.lastIndex) else tab = first }

    /** Opens the tab where it was left. Pressing the open tab again goes to its beginning. */
    override fun openTab(key: NavKey) { require(key in stacks); if (key == tab) stacks.getValue(key).let { while (it.size > 1) it.removeAt(it.lastIndex) } else tab = key }

    /** From a notification or the widget: back leads to the first tab and not out of the app. */
    fun openFromOutside(key: NavKey) { tab = first; val stack = stacks.getValue(first); while (stack.size > 1) stack.removeAt(stack.lastIndex); if (key in stacks) tab = key else { require(key::class in screens) { "no screen for $key" }; stack.add(key) } }

    fun hold(key: NavKey) { require(key::class in screens); if (gate.firstOrNull() != key) { gate.clear(); gate.add(key) } }
    fun release() { gate.clear() }

    fun save(): String = Json.encodeToString(Saved.serializer(), Saved(tabs.indexOfFirst { it.key == tab }, tabs.map { t -> stacks.getValue(t.key).drop(1).map { Saved.Key(name(it), encode(it)) } }))

    /** Takes back what [save] wrote. Addresses that no longer exist, after an update, are left out with everything above them. */
    fun restore(text: String) {
        stacks.values.forEach { while (it.size > 1) it.removeAt(it.lastIndex) }; tab = first
        val saved = runCatching { Json.decodeFromString(Saved.serializer(), text) }.getOrNull() ?: return
        if (saved.stacks.size != tabs.size) return
        tabs.forEachIndexed { i, t -> val stack = stacks.getValue(t.key); for (k in saved.stacks[i]) stack.add(decode(k) ?: break) }
        tab = tabs.getOrNull(saved.tab)?.key ?: first
    }

    /** One address as text, for a notification or the widget. */
    fun write(key: NavKey): String = Json.encodeToString(Saved.Key.serializer(), Saved.Key(name(key), encode(key)))
    fun read(text: String): NavKey? = runCatching { Json.decodeFromString(Saved.Key.serializer(), text) }.getOrNull()?.let(::decode)

    private fun name(key: NavKey) = screens.getValue(key::class).serializer.descriptor.serialName
    @Suppress("UNCHECKED_CAST") private fun encode(key: NavKey) = Json.encodeToJsonElement(screens.getValue(key::class).serializer as KSerializer<NavKey>, key)
    private fun decode(k: Saved.Key): NavKey? = screens.values.firstOrNull { it.serializer.descriptor.serialName == k.name }?.let { s -> runCatching { Json.decodeFromJsonElement(s.serializer, k.value) }.getOrNull() }

    @Serializable private class Saved(val tab: Int, val stacks: List<List<Key>>) { @Serializable class Key(val name: String, val value: JsonElement) }
}
