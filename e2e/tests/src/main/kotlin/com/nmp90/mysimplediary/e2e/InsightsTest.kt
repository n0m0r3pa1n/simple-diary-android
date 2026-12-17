package com.nmp90.mysimplediary.e2e

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

/** What the diary can tell about two months, counted beforehand by hand. */
class InsightsTest {
    @get:Rule val phone = Phone()
    @Before fun begin() { phone.shell("find /sdcard/Download -name my-diary-* -delete"); phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?"); phone.sixtyDays() }

    @Test fun theNumbersAreRightWithPlusAndWithout() {
        // 60 days, yesterday the last. 60 entries of 6 words and one of 2.
        phone.press("Insights"); phone.see("60"); phone.see("days in a row"); phone.see("362"); phone.see("You have 60 days to look through. Plus finds the patterns and shows the days behind them."); assertThat(phone.sees("Last 30 days")).isFalse()
        phone.press("See Diary Plus"); phone.see("7 days free, then €19.99 a year"); phone.press("Start free trial"); phone.press("Back to my diary"); phone.see("Last 30 days"); phone.see("60"); phone.see("362"); phone.seePicture("29 of 30 days are marked. Mostly good")
        phone.press("See all"); phone.see("From 60 days. Worked out on your phone, without AI."); phone.see("You feel lower after a bad night"); phone.see("12 bad nights, 48 good ones"); phone.see("You feel better on days with #sport"); phone.see("20 days with, 40 without"); phone.see("Monday is your hardest day")
    }

    @Test fun theDaysBehindAFindingAndHidingIt() {
        phone.plus(); phone.press("Insights"); phone.press("See all"); phone.see("You feel better on days with #sport"); phone.pressPicture("See days: You feel better on days with #sport"); phone.see("These things happen together. It doesn't mean one causes the other."); phone.press("See all 20 entries"); phone.press("Morning run"); phone.see("Save"); phone.back(); phone.back()
        phone.see("You feel better on days with #sport"); phone.pressPicture("Hide: You feel better on days with #sport"); phone.see("Hidden for good"); phone.stop(); phone.open(); phone.press("Insights"); phone.press("See all"); phone.see("You feel lower after a bad night"); assertThat(phone.words()).doesNotContain("You feel better on days with #sport")
    }

    @Test fun lookingBack() {
        phone.plus(); phone.press("Calendar"); phone.press("On this day"); phone.see("преди година"); phone.back()
        phone.press("Insights"); phone.press("Week in review"); phone.see("Your whole diary"); phone.press("Month"); phone.press("Your whole diary"); phone.press("#sport"); phone.back(); phone.see("#sport"); phone.press("Keep in my diary"); phone.see("Save"); assertThat(phone.written).contains("most often about #sport"); phone.press("Save"); assertThat(phone.tell("count")).isEqualTo("122")
    }

    @Test fun theYearAsABook() {
        phone.plus(); phone.press("Export, recently deleted"); phone.press("Make a book"); phone.seePart("Your book, "); phone.press("Save as PDF"); phone.saveFile(); phone.see("Your book is in the file you chose.")
        val name = phone.shell("ls /sdcard/Download").lines().first { it.startsWith("my-diary-") && it.endsWith(".pdf") }; val file = File(phone.files, "book.pdf").apply { writeBytes(phone.bytes("/sdcard/Download/$name")) }
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { PdfRenderer(it).use { r -> assertThat(r.pageCount).isAtLeast(10); r.openPage(1).use { p -> val b = Bitmap.createBitmap(p.width, p.height, Bitmap.Config.ARGB_8888); b.eraseColor(Color.WHITE); p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT); val all = IntArray(b.width * b.height); b.getPixels(all, 0, b.width, 0, 0, b.width, b.height); assertThat(all.count { c -> Color.red(c) < 130 }).isGreaterThan(100) } } }
    }
}
