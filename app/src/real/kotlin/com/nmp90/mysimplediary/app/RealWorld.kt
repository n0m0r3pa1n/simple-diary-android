package com.nmp90.mysimplediary.app

import android.content.Context
import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.SystemDiaryClock
import com.nmp90.mysimplediary.billing.Goods
import com.nmp90.mysimplediary.billing.PlayShop
import com.nmp90.mysimplediary.billing.Shop
import com.nmp90.mysimplediary.drive.Drive
import com.nmp90.mysimplediary.drive.GoogleDrive
import com.nmp90.mysimplediary.drive.GoogleKeys
import com.nmp90.mysimplediary.speech.Ear
import com.nmp90.mysimplediary.speech.PhoneEar
import com.nmp90.mysimplediary.ai.impl.data.ThisPhone
import com.nmp90.mysimplediary.ai.impl.domain.Catalogue
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts
import com.nmp90.mysimplediary.ondeviceai.Engines
import com.nmp90.mysimplediary.ondeviceai.LiteEngines
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@ContributesTo(AppScope::class) @BindingContainer
object RealWorld {
    @Provides fun clock(): DiaryClock = SystemDiaryClock()
    @Provides @SingleIn(AppScope::class) fun drive(context: Context): Drive = GoogleDrive(GoogleKeys(context))
    @Provides @SingleIn(AppScope::class) fun ear(context: Context): Ear = PhoneEar(context)
    @Provides fun engines(): Engines = LiteEngines()
    @Provides fun phone(context: Context): PhoneFacts = ThisPhone(context)
    @Provides fun models(): Catalogue = Catalogue { it.model }
    /** The same names are in Play Console. They cannot be changed there once they are for sale. */
    @Provides @SingleIn(AppScope::class) fun shop(context: Context): Shop = PlayShop(context, Goods("diary_plus", "monthly", "yearly", "diary_plus_lifetime"))
}
