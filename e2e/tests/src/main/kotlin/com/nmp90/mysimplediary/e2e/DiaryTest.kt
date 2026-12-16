package com.nmp90.mysimplediary.e2e

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Living with the diary: the journal, the calendar, a day, the search and the page of a tag, with the real ways between them. */
class DiaryTest {
    @get:Rule val phone = Phone()
    private val today get() = LocalDate.parse(phone.moveClock(0))
    private fun said(day: LocalDate) = day.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US))
    private fun write(text: String) { phone.press("What happened today?"); phone.page().text = text; phone.press("Save"); phone.see("What happened today?") }
    private fun mark(what: String, how: String) { phone.press(what); phone.press(how); phone.press("Save"); phone.see("$what, ${how.lowercase()}") }
    @Before fun begin() { phone.fresh(); phone.open(); phone.press("Continue"); phone.see("What happened today?") }

    @Test fun theFirstDay() { phone.see("Your first day here"); write("# Здравей\nпърви запис"); phone.see("Здравей"); phone.see("So far"); assertThat(phone.sees("Your first day here")).isFalse(); phone.stop(); phone.open(); phone.see("Здравей") }

    @Test fun oneDayInTheJournalTheDayAndTheCalendar() {
        write("сутрин"); mark("Sleep", "Great"); write("обед"); mark("Feeling", "Bad"); write("вечер")
        val order = phone.words().filter { it in setOf("вечер", "обед", "сутрин", "Feeling, bad", "Sleep, great") }; assertThat(order).isInOrder(compareBy<String> { listOf("вечер", "Feeling, bad", "обед", "Sleep, great", "сутрин").indexOf(it) }); assertThat(order).isNotEmpty()
        phone.press("Calendar"); phone.seePicture("${said(today)}, Bad, 5 entries"); phone.press("Sleep"); phone.seePicture("${said(today)}, Great, 5 entries")
        phone.press(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))); phone.see("Add to this day"); phone.see("Feeling, bad"); phone.see("сутрин")
    }

    @Test fun anEntryForAPastDay() {
        val day = today.withDayOfMonth(1).minusDays(1); phone.press("Calendar"); phone.pressPicture("Earlier month"); phone.pressPicture(said(day)); phone.press("Write for this day"); phone.page().text = "забравих"; phone.press("Save"); phone.see("забравих"); phone.seePicture("${said(day)}, 1 entry")
        phone.press("Journal"); phone.see("забравих"); assertThat(phone.tell("notes")).startsWith("$day null")
    }

    @Test fun aBackgroundIsOfOneEntry() {
        write("обикновен"); phone.press("What happened today?"); phone.page().text = "с лисица"; phone.pressPicture("More"); phone.press("Background"); phone.press("Animals"); phone.pressPicture("Sleeping fox"); phone.press("Apply"); phone.press("Save"); phone.see("с лисица"); phone.see("обикновен"); assertThat(phone.tell("looks")).isEqualTo("scene:animal-fox|null")
    }

    @Test fun tagsPeopleAndWordsAreFound() {
        write("Бягах в Парка #sport с @Ана"); write("друго нещо"); phone.press("#sport"); phone.see("1 entry, 1 of them in ${today.format(DateTimeFormatter.ofPattern("LLLL", Locale.US))}")
        phone.press("Write in #sport"); phone.page().text = "плуване"; phone.press("Save"); phone.see("плуване"); phone.back()
        phone.pressPicture("Search entries"); phone.page().text = "парк"; phone.see("1 entry"); phone.see("Бягах в Парка #sport с @Ана"); phone.pressPicture("Clear"); phone.press("@Ана"); phone.see("Write about @Ана"); phone.back(); phone.back(); phone.see("What happened today?")
    }

    @Test fun aGoalIsKeptInSight() {
        write("# Да бягам\n- [ ] обувки\n- [ ] пет км"); phone.press("Да бягам"); phone.pressPicture("More"); phone.press("Keep in sight"); phone.press("Save"); phone.see("0 of 2"); phone.see("Next: обувки")
        phone.moveClock(24 * 60); phone.stop(); phone.open(); phone.see("0 of 2"); phone.press("0 of 2"); phone.page().text = "# Да бягам\n- [x] обувки\n- [ ] пет км"; phone.press("Save"); phone.see("1 of 2"); phone.see("Next: пет км")
        for (i in 1..2) { write("цел $i"); phone.press("цел $i"); phone.pressPicture("More"); phone.press("Keep in sight"); phone.press("Save") }
        write("четвърта"); phone.press("четвърта"); phone.pressPicture("More"); phone.press("Keep in sight"); phone.see("Three entries are in sight already. Take one away first.")
    }
}
