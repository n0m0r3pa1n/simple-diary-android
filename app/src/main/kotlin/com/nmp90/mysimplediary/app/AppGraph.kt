package com.nmp90.mysimplediary.app

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import com.nmp90.mysimplediary.appearance.api.domain.Appearance
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.database.DiaryDatabase
import com.nmp90.mysimplediary.database.DiaryFile
import com.nmp90.mysimplediary.navigation.BackStacks
import com.nmp90.mysimplediary.navigation.Cover
import com.nmp90.mysimplediary.navigation.FrontDoor
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.Tab
import com.nmp90.mysimplediary.notes.api.domain.DayFacts
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.api.domain.NotesRepository
import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.preferences.Preferences
import com.nmp90.mysimplediary.preferences.StoredPreferences
import com.nmp90.mysimplediary.reminders.api.domain.Reminders
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.photos.api.domain.Photos
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import kotlin.reflect.KClass

/** Everything the app is made of. The features add themselves; nothing here names their screens. */
@DependencyGraph(AppScope::class)
interface AppGraph : ViewModelGraph {
    val stacks: BackStacks
    val appearance: Appearance
    val clock: DiaryClock
    val opening: DiaryOpening
    val startTasks: Set<StartTask>
    val search: NotesSearch
    val notes: NotesRepository
    val facts: DayFacts
    val reminders: Reminders
    val trackers: Trackers
    val notices: Notices
    val photos: Photos
    val cover: Cover

    @Provides fun context(app: Application): Context = app
    @Provides @SingleIn(AppScope::class) fun dispatchers(): DiaryDispatchers = DiaryDispatchers()
    @Provides @SingleIn(AppScope::class) fun preferences(context: Context, dispatchers: DiaryDispatchers): Preferences = StoredPreferences(File(context.filesDir, "settings.preferences_pb"), CoroutineScope(SupervisorJob() + dispatchers.io))
    @Provides @SingleIn(AppScope::class) fun file(context: Context, clock: DiaryClock, dispatchers: DiaryDispatchers): DiaryFile = DiaryFile(context, clock, dispatchers)
    @Provides @SingleIn(AppScope::class) fun database(file: DiaryFile): DiaryDatabase = file.database()
    @Provides @SingleIn(AppScope::class) fun stacks(tabs: Set<Tab>, screens: Set<Screen<*>>): BackStacks = BackStacks(tabs, screens)
    @Provides @SingleIn(AppScope::class) fun notices(): Notices = Notices()
    /** For work that must end even when the screen it came from is gone. */
    @Provides @SingleIn(AppScope::class) fun scope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Provides fun door(context: Context, stacks: BackStacks): FrontDoor = object : FrontDoor { override fun intent(key: NavKey?) = Intent(context, DiaryActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply { if (key != null) putExtra(DiaryActivity.OPEN, stacks.write(key)) } }
    @Provides fun navigator(stacks: BackStacks): Navigator = stacks

    @DependencyGraph.Factory fun interface Factory { fun create(@Provides app: Application): AppGraph }
}

@Inject @ContributesBinding(AppScope::class) @SingleIn(AppScope::class)
class DiaryViewModels(
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>,
    override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory>,
    override val manualAssistedFactoryProviders: Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory>,
) : MetroViewModelFactory()
