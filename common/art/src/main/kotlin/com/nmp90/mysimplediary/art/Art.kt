package com.nmp90.mysimplediary.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.ui.Palette

/** The ten characters. [id] is what entries and backups keep, so it never changes. */
enum class Character(val id: String) { Cat("cat"), SleepyDog("sleepy-dog"), Bowl("bowl"), Sun("sun"), Butterfly("butterfly"), Cloud("cloud"), Drop("drop"), FlowerPot("flower-pot"), Heart("heart"), Dog("dog");
    companion object { fun of(id: String): Character? = entries.firstOrNull { it.id == id } }
}

/** Five faces, the same everywhere in the app. */
enum class Level(val number: Int, internal val id: String) { Awful(1, "awful"), Bad(2, "bad"), Okay(3, "okay"), Good(4, "good"), Great(5, "great");
    /** The word that always stands with the face, because a face alone is not for everyone. */
    val title: Int get() = listOf(R.string.level_awful, R.string.level_bad, R.string.level_okay, R.string.level_good, R.string.level_great)[ordinal]
    companion object { fun of(number: Int): Level? = entries.getOrNull(number - 1) }
}

const val TINTS = 5

enum class Place(val id: String) { Hills("hills"), Sea("sea"), Lake("lake"), City("city"), Spring("spring"), Summer("summer"), Autumn("autumn"), Winter("winter") }

enum class Scene(internal val id: String, internal val nook: Boolean = false) {
    Desk("desk"), Garden("garden"), Shelf("shelf"), Plants("plants"), Hall("hall"), NightHouse("night-house"), Chest("chest"), ListeningCat("listening-cat"), ListeningIntro("listening-intro"), Locked("locked"), Day("day"), DaysBehind("days-behind"), Evening("evening"), Room("room"),
    Tracking("tracking"), TrackingNew("tracking-new"), Findings("findings"), Memories("memories"), Deleted("deleted"), BackupPassword("backup-password"), Restore("restore"), Versions("versions"), Icons("icons"),
    Nook("nook", true), NookAnswer("nook-answer", true), NookLookBack("nook-look-back", true), NookSetup("nook-setup", true), NookShelf("nook-shelf", true)
}

/** A character with a face. Give [description] when the picture is the only thing that says it. */
@Composable fun Face(character: Character, level: Level, modifier: Modifier = Modifier, tint: Int = 0, size: Dp = 46.dp, description: String? = null) {
    // Drawn once at each size and then only shown: a list of days has dozens of them, and their lines are many.
    val context = LocalContext.current; val px = with(LocalDensity.current) { size.roundToPx() }
    val image = remember(context, character, level, tint, px) { faceImage(context, character, level, tint, px) }
    Canvas(modifier.size(size).then(if (description == null) Modifier else Modifier.semantics { contentDescription = description; role = Role.Image })) { drawImage(image) }
}

/** How near one stands: the whole land, the house with what is around it, or the house alone for small pictures. */
enum class HouseView(internal val part: androidx.compose.ui.geometry.Rect?) { Wide(null), Near(androidx.compose.ui.geometry.Rect(40f, 0f, 390f, 236f)), Close(androidx.compose.ui.geometry.Rect(190f, 24f, 390f, 224f)) }

/** The house where the person put it. After dark its windows are lit. */
@Composable fun HouseAt(place: Place, modifier: Modifier = Modifier, look: DiaryLook = Diary.look, view: HouseView = HouseView.Wide, description: String? = null) {
    val shelf = ArtShelf.of(LocalContext.current)
    Artwork(remember(shelf, place, look.palette, look.dark, view) { shelf.place(place, look.dark, look.palette == Palette.Rose).let { d -> view.part?.let { d.part(it.left, it.top, it.width, it.height) } ?: d } }, modifier, description)
}

/** A corner of the house behind a screen, in the colors of the look. It says nothing that the screen does not, so it has no description. */
@Composable fun Corner(scene: Scene, modifier: Modifier = Modifier, look: DiaryLook = Diary.look, alignment: Alignment = Alignment.TopCenter) {
    val shelf = ArtShelf.of(LocalContext.current)
    Artwork(remember(shelf, scene, look.palette, look.dark) { shelf.scene(scene, look.dark, look.palette == Palette.Rose) }, modifier, null, alignment)
}

/** Fills the width and keeps the proportions; what does not fit in height is cut at the side away from [alignment]. */
@Composable internal fun Artwork(drawing: Drawing, modifier: Modifier, description: String?, alignment: Alignment = Alignment.TopCenter) {
    val down = (alignment as? BiasAlignment)?.verticalBias ?: -1f
    Canvas(modifier.clipToBounds().then(if (description == null) Modifier else Modifier.semantics { contentDescription = description; role = Role.Image })) {
        val scale = size.width / drawing.width; val left = size.height - drawing.height * scale
        withTransform({ translate(0f, left * (down + 1) / 2); scale(scale, scale, androidx.compose.ui.geometry.Offset.Zero); translate(-drawing.left, -drawing.top) }) { drawing.draw(this) }
    }
}
