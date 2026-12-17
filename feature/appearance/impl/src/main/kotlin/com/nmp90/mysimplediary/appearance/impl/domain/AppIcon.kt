package com.nmp90.mysimplediary.appearance.impl.domain

import kotlinx.coroutines.flow.Flow

/** [id] is a part of the name of its entrance in the app's manifest, so it never changes: icons on people's home screens lead there. */
enum class AppIcon(val id: String) { House("House"), Night("Night"), Winter("Winter"), Cat("Cat"), Dog("Dog"), Cloud("Cloud"), Sun("Sun"), Heart("Heart"), Plain("Plain") }

interface AppIcons { val now: Flow<AppIcon>; suspend fun use(icon: AppIcon) }
