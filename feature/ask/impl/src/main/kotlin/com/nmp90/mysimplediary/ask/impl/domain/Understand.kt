package com.nmp90.mysimplediary.ask.impl.domain

import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Span
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** Days from the question, both ends included. [period] is there when they are exactly a day, a week or a month, for which the numbers are counted already. */
data class Days(val from: LocalDate, val to: LocalDate) { val period: Period? get() = Span.entries.map { Period.around(it, from) }.firstOrNull { it.from == from && it.to == to } }

/**
 * What can be understood from a question without any AI, in English and in Bulgarian. [about] is what is left when the time, the tags and the usual words of a question are
 * taken away; when it is empty the question is about everything in those days. [felt] asks for the last time of a certain feeling.
 */
data class Question(val days: Days? = null, val tags: Set<String> = emptySet(), val about: List<String> = emptyList(), val felt: Set<Int> = emptySet())

object Understand {
    private const val EDGE = "(?<![\\p{L}\\d#@])"; private const val END = "(?![\\p{L}\\d])"
    private fun re(words: String) = Regex("$EDGE(?:$words)$END", RegexOption.IGNORE_CASE)
    private class Rule(words: String, val days: (LocalDate, MatchResult) -> Days?) { val on = re(words) }
    private fun rule(words: String, days: (LocalDate, MatchResult) -> Days?) = Rule(words, days)

    private fun LocalDate.less(n: Int, u: DateTimeUnit.DateBased = DateTimeUnit.DAY) = minus(n, u)
    private fun one(d: LocalDate) = Days(d, d)
    private fun of(p: Period) = Days(p.from, p.to)
    private fun year(y: Int) = Days(LocalDate(y, 1, 1), LocalDate(y, 12, 31))
    private fun weekend(today: LocalDate, back: Int): Days { val monday = Period.around(Span.Week, today).from; val saturday = monday.plus(5, DateTimeUnit.DAY).let { if (it > today) it.less(7) else it }.less(7 * back); return Days(saturday, saturday.plus(1, DateTimeUnit.DAY)) }
    private val MatchResult.n get() = groupValues.drop(1).firstNotNullOfOrNull { it.toIntOrNull() ?: NUMBERS[it.lowercase()] } ?: 1
    private val NUMBERS = mapOf("a" to 1, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "ten" to 10, "един" to 1, "една" to 1, "два" to 2, "две" to 2, "три" to 3, "четири" to 4, "пет" to 5, "шест" to 6, "седем" to 7, "десет" to 10)
    private const val N = "(\\d{1,3}|one|two|three|four|five|six|seven|ten|един|една|два|две|три|четири|пет|шест|седем|десет)"

    private val MONTHS = listOf("january|януари", "february|февруари", "march|март", "april|април", "may|май", "june|юни", "july|юли", "august|август", "september|септември", "october|октомври", "november|ноември", "december|декември")
    private val WEEKDAYS = listOf("monday|понеделник", "tuesday|вторник", "wednesday|сряда", "thursday|четвъртък", "friday|петък", "saturday|събота", "sunday|неделя")
    private const val LAST = "last|past|previous|миналата|миналия|миналият|предишната|предишния|предната|предния"
    private fun month(name: String) = MONTHS.indexOfFirst { name.lowercase() in it.split('|') } + 1
    private const val LETTERS = "\\p{L}+"
    private val ANY_MONTH = MONTHS.joinToString("|")

    /** Their order matters: the longer ones first. */
    private val rules = buildList {
        add(rule("(?:the )?day before yesterday|онзи ден|завчера") { t, _ -> one(t.less(2)) }); add(rule("yesterday|last night|вчера|снощи") { t, _ -> one(t.less(1)) })
        add(rule("$N days? ago|преди $N (?:дни|ден|дена)") { t, m -> one(t.less(m.n)) }); add(rule("$N weeks? ago|преди $N (?:седмици|седмица)") { t, m -> of(Period.around(Span.Week, t.less(7 * m.n))) }); add(rule("$N months? ago|преди $N (?:месеца|месец)") { t, m -> of(Period.around(Span.Month, t.less(m.n, DateTimeUnit.MONTH))) })
        add(rule("(?:in |over |during )?(?:the )?(?:last|past) $N days|(?:през |за )?последните $N (?:дни|дена)") { t, m -> Days(t.less(m.n - 1), t) }); add(rule("(?:in |over |during )?(?:the )?(?:last|past) $N weeks|(?:през |за )?последните $N седмици") { t, m -> Days(t.less(7 * m.n - 1), t) })
        add(rule("(?:in |over |during )?(?:the )?(?:last|past) $N months|(?:през |за )?последните $N месеца") { t, m -> Days(t.less(m.n, DateTimeUnit.MONTH).plus(1, DateTimeUnit.DAY), t) })
        add(rule("(?:през |в )?(?:(?:$LAST) weekend|(?:$LAST) уикенд)") { t, _ -> weekend(t, if (t.dayOfWeek.isoDayNumber >= 6) 1 else 0) }); add(rule("(?:at |on |over |during )?(?:the |this )?weekend|(?:през |в )?(?:този )?уикенд(?:а|ът)?|(?:през )?почивните дни") { t, _ -> weekend(t, 0) })
        add(rule("(?:през |за )?(?:$LAST) (?:week|седмица)") { t, _ -> of(Period.around(Span.Week, t).move(-1)) }); add(rule("(?:през |за )?(?:$LAST) (?:month|месец)") { t, _ -> of(Period.around(Span.Month, t).move(-1)) }); add(rule("(?:през |за )?(?:$LAST) (?:year|година)|лани") { t, _ -> year(t.year - 1) })
        add(rule("this week|(?:през |за )?тази седмица") { t, _ -> of(Period.around(Span.Week, t)) }); add(rule("this month|(?:през |за )?този месец") { t, _ -> of(Period.around(Span.Month, t)) }); add(rule("this year|(?:през |за )?тази година") { t, _ -> year(t.year) })
        add(rule("(?:my |the )week|седмицата(?: ми)?") { t, _ -> of(Period.latest(Span.Week, t)) }); add(rule("(?:my |the )month|месеца(?: ми)?") { t, _ -> of(Period.latest(Span.Month, t)) }); add(rule("(?:my |the )year|годината(?: ми)?") { t, _ -> year(if (t.dayOfYear <= 31) t.year - 1 else t.year) })
        add(rule("today|this morning|tonight|my day|днес|тази сутрин|тази вечер|деня(?: ми)?|денят(?: ми)?") { t, _ -> one(t) })
        add(rule("(?:on )?(\\d{1,2})(?:st|nd|rd|th)?(?: of)? ($ANY_MONTH)(?:,? (20\\d\\d|19\\d\\d))?|(?:на )(\\d{1,2})(?:-ти|-ви|-ри|-ми)? ($ANY_MONTH)(?:,? (20\\d\\d|19\\d\\d))?") { t, m -> val g = m.groupValues.drop(1).filter { it.isNotEmpty() }; date(t, g[0].toInt(), month(g[1]), g.getOrNull(2)?.toInt()) })
        add(rule("(?:on )?($ANY_MONTH) (\\d{1,2})(?:st|nd|rd|th)?(?:,? (20\\d\\d|19\\d\\d))?") { t, m -> val g = m.groupValues; date(t, g[2].toInt(), month(g[1]), g[3].toIntOrNull()) })
        add(rule("(?:in |during |since |this |през |от |в |тоя |този )?($ANY_MONTH),? (?:of )?(20\\d\\d|19\\d\\d)") { _, m -> of(Period.around(Span.Month, LocalDate(m.groupValues[2].toInt(), month(m.groupValues[1]), 1))) })
        // "may", "march" and "май" are also other words, so a month needs something before it.
        add(rule("(in|during|last|this|през|миналия|миналият|този|в) ($ANY_MONTH)") { t, m -> val last = m.groupValues[1].lowercase() in listOf("last", "миналия", "миналият"); val n = month(m.groupValues[2]); val y = if (n > t.month.number || last && n == t.month.number) t.year - 1 else t.year; of(Period.around(Span.Month, LocalDate(y, n, 1))) })
        add(rule("(?:on |last |this |в |във |миналия |миналият |миналата )?(${WEEKDAYS.joinToString("|")})(?:та|я)?") { t, m -> val n = WEEKDAYS.indexOfFirst { m.groupValues[1].lowercase() in it.split('|') } + 1; one(t.less((t.dayOfWeek.isoDayNumber - n + 6) % 7 + 1)) })
        add(rule("(?:in |during |през )(20\\d\\d|19\\d\\d)(?: година)?") { _, m -> year(m.groupValues[1].toInt()) })
    }
    /** A day that has not come this year was last year. Null when there is no such day. */
    private fun date(today: LocalDate, day: Int, month: Int, year: Int?): Days? {
        fun at(y: Int): LocalDate? = runCatching { LocalDate(y, month, day) }.getOrNull()
        return (if (year != null) at(year) else at(today.year)?.let { if (it > today) at(today.year - 1) else it })?.let(::one)
    }

    private val lastTime = re("last time|when was i last|when did i last|last (?:really |truly |so )?(?:$LETTERS)|кога (?:за )?последно|за последно|последния(?:т)? път|кога бях"); private val great = re("happy|great|wonderful|happiest|best|щастлив|щастлива|щастливо|страхотно|хубаво|най-добре|прекрасно"); private val awful = re("awful|terrible|worst|miserable|sad|ужасно|зле|най-зле|тъжен|тъжна|тъжно|нещастен|нещастна")

    private val usual = ("a an the and or of to in on at for with from about by i me my mine we us our you it its is am are was were be been do did does doing have has had can could would should what when where who whom why how which that this these those there here " +
        "tell show find give sum summarize summarise recap describe remember look back write wrote written diary entry entries day days week month year time last really much many most so very ever happen happened happening go went going feel felt feeling feelings mood like please up out all any some something anything think thought say said " +
        "а ако аз беше бях бил била били в във до за и или из как каква какви какво какъв кой коя кое кои кога къде защо колко ли ме ми мен мене мой моя моето моите на не ни но от по при през с са се си със съм сме сте така там те ти то това тази този тези той тя ще че " +
        "кажи покажи намери обобщи разкажи опиши припомни погледни назад пиша писах написах написал написала дневник дневника запис записи записите ден дни деня седмица месец година път последно много най все всичко нещо някога случи случило става стана правих направих ходих чувствам чувствах чувствал чувствала чувства настроение настроението моля").split(' ').toSet()

    fun question(text: String, today: LocalDate, known: List<String>): Question {
        var rest = " $text "; var days: Days? = null
        for (r in rules) { val m = r.on.find(rest) ?: continue; val d = r.days(today, m) ?: continue; days = d; rest = rest.replaceRange(m.range, " "); break }
        val felt = if (days == null && lastTime.containsMatchIn(rest)) when { great.containsMatchIn(rest) -> setOf(5); awful.containsMatchIn(rest) -> setOf(1, 2); else -> emptySet() } else emptySet()
        // "#work" and "@Ana" as they are written, and "Ana" or "with Ana" when she is in the diary.
        val tags = LinkedHashSet<String>(); val about = ArrayList<String>()
        for (w in Regex("[#@]?[\\p{L}\\p{N}_-]+").findAll(rest).map { it.value }) {
            val tag = known.firstOrNull { it.equals(w, ignoreCase = true) } ?: known.firstOrNull { it.startsWith("@") && it.drop(1).equals(w, ignoreCase = true) && w.first().isUpperCase() }
            when { tag != null -> tags += tag; w.startsWith("#") || w.startsWith("@") -> tags += w; w.lowercase() in usual || w.length < 2 -> Unit; else -> about += w }
        }
        return Question(days, tags, if (felt.isEmpty()) about else emptyList(), felt)
    }
}
