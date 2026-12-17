package com.nmp90.mysimplediary.widget.impl.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.faceBitmap
import com.nmp90.mysimplediary.base.GraphOwner
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.dictation.api.ui.DictateKey
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.navigation.FrontDoor
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.ui.Palette
import com.nmp90.mysimplediary.ui.colorsFor
import com.nmp90.mysimplediary.ui.text
import com.nmp90.mysimplediary.widget.impl.R
import com.nmp90.mysimplediary.widget.impl.domain.Asked
import com.nmp90.mysimplediary.widget.impl.domain.QuickMark
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first

/** What the widget takes from the app. */
@ContributesTo(AppScope::class) interface WidgetPart { val quickMark: QuickMark; val door: FrontDoor }
private val Context.part get() = (applicationContext as GraphOwner).graph as WidgetPart

/** "How are you feeling?" with five faces on the home screen. One press is an entry. */
class FacesWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, TALL))
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val part = context.part; val start = part.quickMark.asked.first()
        provideContent { val asked by part.quickMark.asked.collectAsState(start); GlanceTheme(colorsOf(asked.look)) { Faces(asked, part.door) } }
    }
    internal companion object { val SMALL = DpSize(250.dp, 48.dp); val TALL = DpSize(250.dp, 110.dp); val LEVEL = ActionParameters.Key<Int>("level") }
}

private fun colorsOf(look: Look) = (if (look.palette == LookPalette.Rose) Palette.Rose else Palette.Sage).let { p -> ColorProviders(colorsFor(DiaryLook(p, look.mode == LookMode.Dark)), colorsFor(DiaryLook(p, look.mode != LookMode.Light))) }

@Composable internal fun Faces(asked: Asked, door: FrontDoor) {
    val context = LocalContext.current; val tall = LocalSize.current.height >= FacesWidget.TALL.height; val t = asked.tracker; val ink = GlanceTheme.colors.onSurface
    Column(GlanceModifier.fillMaxSize().background(GlanceTheme.colors.surface).cornerRadius(26.dp).padding(horizontal = 4.dp, vertical = if (tall) 8.dp else 0.dp), Alignment.CenterVertically, Alignment.CenterHorizontally) {
        if (tall || t == null) Row(GlanceModifier.fillMaxWidth(), Alignment.Start, Alignment.CenterVertically) { Text(t?.question?.text(context) ?: context.getString(R.string.widget_write), GlanceModifier.defaultWeight().padding(horizontal = 14.dp, vertical = 8.dp).clickable(actionStartActivity(door.intent(EditorKey()))), TextStyle(ink, 17.sp, FontWeight.Medium))
            Box(GlanceModifier.size(48.dp).clickable(actionStartActivity(door.intent(DictateKey()))).semantics { contentDescription = context.getString(R.string.widget_tell) }, Alignment.Center) { Box(GlanceModifier.size(40.dp).cornerRadius(20.dp).background(GlanceTheme.colors.primary), Alignment.Center) { Image(ImageProvider(R.drawable.widget_microphone), null, GlanceModifier.size(20.dp), colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary)) } } }
        if (t != null) Row(GlanceModifier.fillMaxWidth(), Alignment.CenterHorizontally, Alignment.CenterVertically) { for (l in Level.entries) {
            val on = l.number == asked.level; val name = context.getString(l.title)
            Box(GlanceModifier.defaultWeight(), Alignment.Center) { Box(GlanceModifier.size(48.dp).cornerRadius(24.dp).run { if (on) background(GlanceTheme.colors.primaryContainer) else this }.clickable(actionRunCallback<MarkFace>(actionParametersOf(FacesWidget.LEVEL to l.number))).semantics { contentDescription = if (on) context.getString(R.string.widget_chosen, name) else name }, Alignment.Center) {
                Image(ImageProvider(faceBitmap(context, Character.of(t.character) ?: Character.Cat, l, t.tint, 132)), null, GlanceModifier.size(44.dp))
            } }
        } }
    }
}

class MarkFace : ActionCallback { override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) { parameters[FacesWidget.LEVEL]?.let { context.part.quickMark.mark(it) }; FacesWidget().update(context, glanceId) } }
class FacesReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = FacesWidget() }

/** While the app runs, the widget follows it: another look, another thing to follow, a face picked inside. */
@Inject @ContributesIntoSet(AppScope::class)
class WidgetFollows(private val context: Context, private val quickMark: QuickMark) : StartTask { override suspend fun run() = quickMark.asked.collect { FacesWidget().updateAll(context) } }
