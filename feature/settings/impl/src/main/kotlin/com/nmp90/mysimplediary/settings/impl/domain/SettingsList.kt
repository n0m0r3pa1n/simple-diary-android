package com.nmp90.mysimplediary.settings.impl.domain

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

data class SettingsLine(val entry: SettingsEntry, val detail: Words?, val on: Boolean?, val badge: Words? = null)

/** Puts the lines that the features bring into their groups, with their current values. Empty groups are left out. */
@Inject class SettingsList(private val entries: Set<SettingsEntry>) {
    init { require(entries.map { it.id }.toSet().size == entries.size) { "two settings share an id" } }

    operator fun invoke(): Flow<Map<SettingsGroup, List<SettingsLine>>> {
        val sorted = entries.sortedWith(compareBy({ it.group }, { it.position }, { it.id }))
        if (sorted.isEmpty()) return flowOf(emptyMap())
        return combine(sorted.map { e ->
            val on: Flow<Boolean?> = when (val a = e.action) { is SettingsEntry.Action.Switch -> a.on.map { it }; is SettingsEntry.Action.Open -> flowOf(null) }
            combine(e.detail, on, e.shown, e.badge) { detail, value, shown, badge -> if (shown) SettingsLine(e, detail, value, badge) else null }
        }) { lines -> lines.filterNotNull().groupBy { it.entry.group } }
    }
}
