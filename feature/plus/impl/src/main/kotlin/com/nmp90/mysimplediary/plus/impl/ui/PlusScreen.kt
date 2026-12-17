package com.nmp90.mysimplediary.plus.impl.ui

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Offer
import com.nmp90.mysimplediary.billing.Term
import com.nmp90.mysimplediary.plus.api.ui.PlusKey
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.plus.impl.R
import com.nmp90.mysimplediary.plus.impl.domain.Deal
import com.nmp90.mysimplediary.ui.ChoiceDot
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryTheme
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.StatusBarOver
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import java.text.NumberFormat
import java.util.Currency

internal class PlusActions(val onClose: () -> Unit = {}, val onChoose: (Term) -> Unit = {}, val onBuy: () -> Unit = {}, val onRestore: () -> Unit = {}, val onAgain: () -> Unit = {}, val onManage: () -> Unit = {})

@Composable internal fun PlusRoute(key: PlusKey, onClose: () -> Unit, model: PlusViewModel = assistedMetroViewModel<PlusViewModel, PlusViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle(); val activity = LocalActivity.current; val context = LocalContext.current
    state?.let { PlusScreen(it, key.wanted, PlusActions(onClose, model::choose, { activity?.let(model::buy) }, model::restore, model::ask, {
        // The page in Google Play where a subscription is changed or stopped.
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://play.google.com/store/account/subscriptions?package=${context.packageName}".toUri())) }
    })) }
}

@Composable internal fun PlusScreen(state: PlusState, wanted: Wanted?, actions: PlusActions) {
    val large = LocalDensity.current.fontScale > 1.3f; if (!large) StatusBarOver(dark = true)
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                // With large letters the words need the place of the picture.
                if (large) Head(state, actions.onClose) else Box { Corner(Scene.NightHouse, Modifier.fillMaxWidth().heightIn(min = 300.dp).matchParentSize()); DiaryTheme(Diary.look.copy(dark = true, wallpaper = false)) { Head(state, actions.onClose, Modifier.heightIn(min = 300.dp)) } }
                Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp)) {
                    if (state.has) Mine(state, actions) else ForSale(state, wanted, actions)
                    Box(Modifier.size(4.dp))
                }
            }
            Foot(state, actions)
        }
    }
}

@Composable private fun Head(state: PlusState, onClose: () -> Unit, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.fillMaxWidth().padding(4.dp)) { IconButton(onClose, Modifier.size(48.dp)) { Icon(DiaryIcons.Close, stringResource(R.string.plus_close)) } }
    Text(stringResource(R.string.plus_name), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(if (state.has) R.string.plus_yours else R.string.plus_about), Modifier.padding(horizontal = 40.dp, vertical = 6.dp), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
}

private class Good(val text: Int, vararg val of: Wanted)
private val Goods = listOf(
    Good(R.string.plus_gives_insights, Wanted.Insights), Good(R.string.plus_gives_past, Wanted.OnThisDay, Wanted.Book),
    Good(R.string.plus_gives_photos, Wanted.Photos), Good(R.string.plus_gives_backup, Wanted.Backup), Good(R.string.plus_gives_looks, Wanted.Place, Wanted.Background, Wanted.Font, Wanted.AppIcon),
    Good(R.string.plus_gives_own, Wanted.OwnPhoto, Wanted.OwnFont), Good(R.string.plus_gives_day, Wanted.Reminders, Wanted.Questions, Wanted.Templates),
)
private val Wanted.free get() = when (this) {
    Wanted.Place -> R.string.plus_place; Wanted.Background -> R.string.plus_background; Wanted.Font -> R.string.plus_font; Wanted.Photos -> R.string.plus_photos; Wanted.OwnPhoto -> R.string.plus_own_photo; Wanted.OwnFont -> R.string.plus_own_font
    Wanted.AppIcon -> R.string.plus_app_icon; Wanted.Reminders -> R.string.plus_reminders; Wanted.Questions -> R.string.plus_questions; Wanted.Templates -> R.string.plus_templates; Wanted.Backup -> R.string.plus_backup
    Wanted.Insights -> R.string.plus_insights; Wanted.OnThisDay -> R.string.plus_on_this_day; Wanted.Book -> R.string.plus_book; Wanted.Answers -> R.string.plus_answers
}

@Composable private fun Goods() = Column(Modifier.padding(vertical = 4.dp), Arrangement.spacedBy(9.dp)) {
    for (g in Goods) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), Alignment.Center) { Icon(DiaryIcons.Check, null, Modifier.size(16.dp), MaterialTheme.colorScheme.onPrimaryContainer) }
        Text(stringResource(g.text), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable private fun ForSale(state: PlusState, wanted: Wanted?, actions: PlusActions) {
    // First what was just touched, and what of it is free.
    if (wanted != null) Surface(Modifier.fillMaxWidth(), RoundedCornerShape(18.dp), MaterialTheme.colorScheme.tertiaryContainer) { Text(stringResource(wanted.free), Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium) }
    Goods()
    if (state.mine.waiting) Told(stringResource(R.string.plus_waiting))
    when (val o = state.offers) {
        Offers.Asking -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
        is Offers.None -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { Told(stringResource(if (o.why == Outcome.Reason.NoConnection) R.string.plus_no_connection else R.string.plus_no_shop)); TextButton(actions.onAgain, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.plus_again)) } }
        is Offers.There -> Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) { for (offer in o.all) Plan(offer, o.all, offer.term == state.chosen) { actions.onChoose(offer.term) } }
    }
}

@Composable private fun Mine(state: PlusState, actions: PlusActions) {
    Goods()
    if (state.mine.subscription) { Told(stringResource(if (state.mine.forever) R.string.plus_both else R.string.plus_subscribed)); TextButton(actions.onManage, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.plus_manage)) } } else Told(stringResource(R.string.plus_forever))
}

@Composable private fun Told(text: String) = Text(text, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium)

@Composable private fun Plan(offer: Offer, all: List<Offer>, on: Boolean, onPick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp); val saving = Deal.saving(all).takeIf { offer.term == Term.Year }; val name = stringResource(when (offer.term) { Term.Month -> R.string.plus_monthly; Term.Year -> R.string.plus_yearly; Term.Forever -> R.string.plus_lifetime })
    val detail = when (offer.term) { Term.Month -> stringResource(R.string.plus_monthly_detail); Term.Forever -> stringResource(R.string.plus_lifetime_detail); Term.Year -> yearly(offer) }
    val price = if (offer.term == Term.Year) stringResource(R.string.plus_per_month, money(Deal.perMonth(offer), offer.currency)) else offer.price
    Surface(Modifier.fillMaxWidth().clip(shape).selectable(on, role = Role.RadioButton, onClick = onPick), shape, if (on) Diary.colors.soft else MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            ChoiceDot(on); val title = if (saving == null) name else stringResource(R.string.plus_saving, name, saving); val large = LocalDensity.current.fontScale > 1.3f
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleSmall); if (large) Text(price, style = MaterialTheme.typography.titleSmall); Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
            if (!large) Text(price, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable private fun yearly(offer: Offer) = if (offer.trialDays > 0) pluralStringResource(R.plurals.plus_trial, offer.trialDays, offer.trialDays, offer.price) else stringResource(R.string.plus_yearly_detail, offer.price)

@Composable private fun money(micros: Long, currency: String): String = NumberFormat.getCurrencyInstance(LocalConfiguration.current.locales[0]).also { f -> runCatching { f.currency = Currency.getInstance(currency) } }.format(micros / 1_000_000.0)

@Composable private fun Foot(state: PlusState, actions: PlusActions) = Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    val said = when (state.said) { Said.NothingToRestore -> R.string.plus_nothing; Said.NoConnection -> R.string.plus_no_connection; Said.NoShop -> R.string.plus_no_shop; null -> null }
    // Where the prices are missing the same is already said above.
    if (said != null && (state.offers !is Offers.None || state.said == Said.NothingToRestore)) Told(stringResource(said))
    if (state.has) { MainButton(stringResource(R.string.plus_back), actions.onClose); return@Column }
    val offer = (state.offers as? Offers.There)?.all?.firstOrNull { it.term == state.chosen }
    // The prices may be out of sight above, and nobody should agree to one that is not seen.
    if (offer != null) Text(if (offer.term == Term.Year) yearly(offer) else offer.price, Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
    if (offer != null) MainButton(stringResource(if (offer.trialDays > 0) R.string.plus_start_trial else if (offer.term == Term.Forever) R.string.plus_buy_once else R.string.plus_subscribe), actions.onBuy, enabled = !state.busy)
    if (offer != null && offer.term != Term.Forever) Text(stringResource(R.string.plus_cancel), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    TextButton(actions.onRestore, Modifier.heightIn(min = 48.dp), enabled = !state.busy) { Text(stringResource(R.string.plus_restore)) }
}
