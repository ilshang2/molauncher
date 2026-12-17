// molauncher contributors: added for ROC calendar rules and parser tests, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class RocCalendarRulesTest {
    private val days2026 = mapOf(
        LocalDate.of(2026, 12, 17) to RocCalendarDay(LocalDate.of(2026, 12, 17), isHoliday = false, description = ""),
        LocalDate.of(2026, 12, 19) to RocCalendarDay(LocalDate.of(2026, 12, 19), isHoliday = false, description = "調整上班", isMakeupWorkday = true),
        LocalDate.of(2026, 12, 20) to RocCalendarDay(LocalDate.of(2026, 12, 20), isHoliday = true, description = ""),
        LocalDate.of(2026, 12, 25) to RocCalendarDay(LocalDate.of(2026, 12, 25), isHoliday = true, description = "行憲紀念日")
    )
    private val days2027 = mapOf(
        LocalDate.of(2027, 1, 1) to RocCalendarDay(LocalDate.of(2027, 1, 1), isHoliday = true, description = "開國紀念日")
    )
    private val schedules = mapOf(
        2026 to RocYearSchedule(2026, RocCalendarRules.SOURCE_TAIWAN_CALENDAR, 1000L, days2026),
        2027 to RocYearSchedule(2027, RocCalendarRules.SOURCE_TAIWAN_CALENDAR, 1000L, days2027)
    )

    private fun buildTaiwanCalendarJson(year: Int, overrideDay: Map<LocalDate, Pair<Boolean, String>> = emptyMap()): String {
        val sb = StringBuilder("[")
        var cur = LocalDate.of(year, 1, 1)
        val end = LocalDate.of(year, 12, 31)
        var first = true
        while (!cur.isAfter(end)) {
            if (!first) sb.append(',')
            first = false
            val weekend = cur.dayOfWeek == DayOfWeek.SATURDAY || cur.dayOfWeek == DayOfWeek.SUNDAY
            val (hol, desc) = overrideDay[cur] ?: (weekend to "")
            sb.append("""{"date":"${cur.format(DateTimeFormatter.BASIC_ISO_DATE)}","week":"一","isHoliday":$hol,"description":"$desc"}""")
            cur = cur.plusDays(1)
        }
        sb.append(']')
        return sb.toString()
    }

    @Test fun rocYearConvertsCorrectly() {
        assertEquals(115, RocCalendarRules.rocYear(2026))
        assertEquals(116, RocCalendarRules.rocYear(2027))
    }

    @Test fun badgesFormatHolidaysWeekendsAndMakeupDays() {
        assertEquals("", RocCalendarRules.dayBadge(days2026[LocalDate.of(2026, 12, 17)]))
        assertEquals("補班", RocCalendarRules.dayBadge(days2026[LocalDate.of(2026, 12, 19)]))
        assertEquals("例假", RocCalendarRules.dayBadge(days2026[LocalDate.of(2026, 12, 20)]))
        assertEquals("休·行憲紀念日", RocCalendarRules.dayBadge(days2026[LocalDate.of(2026, 12, 25)]))
    }

    @Test fun countdownRequiresContiguousYearsAndNeverSkipsUnloadedYear() {
        val contiguous = RocCalendarRules.nextNamedHoliday(schedules, LocalDate.of(2026, 12, 26))
        assertNotNull(contiguous)
        assertEquals("開國紀念日", contiguous!!.first.description)
        assertEquals(6L, contiguous.second)

        val gapped = mapOf(
            2026 to schedules[2026]!!,
            2028 to RocYearSchedule(
                2028,
                RocCalendarRules.SOURCE_TAIWAN_CALENDAR,
                1000L,
                mapOf(LocalDate.of(2028, 1, 1) to RocCalendarDay(LocalDate.of(2028, 1, 1), true, "開國紀念日"))
            )
        )
        assertNull(RocCalendarRules.nextNamedHoliday(gapped, LocalDate.of(2026, 12, 26)))
    }

    @Test fun monthlyHighlightsOnlyReadTargetYearSchedule() {
        val highlights = RocCalendarRules.monthlyHighlights(schedules[2026], YearMonth.of(2026, 12))
        assertEquals(2, highlights.size)
        assertEquals(LocalDate.of(2026, 12, 19), highlights[0].date)
        assertEquals(LocalDate.of(2026, 12, 25), highlights[1].date)
        assertTrue(RocCalendarRules.monthlyHighlights(schedules[2026], YearMonth.of(2027, 1)).isEmpty())
    }

    @Test fun compactStatusShowsTodayHolidayOrCountdown() {
        assertEquals("距行憲紀念日 8天", RocCalendarRules.formatCompactStatus(schedules, LocalDate.of(2026, 12, 17)))
        assertEquals("補班", RocCalendarRules.formatCompactStatus(schedules, LocalDate.of(2026, 12, 19)))
        assertEquals("例假 · 距行憲紀念日 5天", RocCalendarRules.formatCompactStatus(schedules, LocalDate.of(2026, 12, 20)))
        assertEquals("休·行憲紀念日", RocCalendarRules.formatCompactStatus(schedules, LocalDate.of(2026, 12, 25)))
    }

    @Test fun taiwanCalendarParserHandlesLeapYearMakeupLabelsAndRejectsCorruptFeeds() {
        val leapRaw = buildTaiwanCalendarJson(
            2024,
            mapOf(
                LocalDate.of(2024, 2, 17) to (false to "調整上班"),
                LocalDate.of(2024, 2, 28) to (true to "和平紀念日")
            )
        )
        val leap = RocCalendarRules.parseTaiwanCalendar(leapRaw, 2024, 5000L)
        assertEquals(366, leap.days.size)
        assertTrue(leap.days[LocalDate.of(2024, 2, 17)]!!.isMakeupWorkday)
        assertEquals("和平紀念日", leap.days[LocalDate.of(2024, 2, 28)]!!.description)

        // Wrong year rejected
        assertThrows(IOException::class.java) {
            RocCalendarRules.parseTaiwanCalendar(leapRaw, 2025, 5000L)
        }
        // Incomplete year rejected
        assertThrows(IOException::class.java) {
            RocCalendarRules.parseTaiwanCalendar("""[{"date":"20260101","week":"四","isHoliday":true,"description":"開國紀念日"}]""", 2026, 5000L)
        }
        // Duplicate date rejected
        assertThrows(IOException::class.java) {
            RocCalendarRules.parseTaiwanCalendar(
                """[{"date":"20260101","week":"四","isHoliday":true,"description":"A"},{"date":"20260101","week":"四","isHoliday":true,"description":"B"}]""",
                2026,
                5000L
            )
        }
        // Malformed holiday flag rejected
        assertThrows(IOException::class.java) {
            RocCalendarRules.parseTaiwanCalendar("""[{"date":"20260101","week":"四","isHoliday":"true","description":"A"}]""", 2026, 5000L)
        }
    }

    @Test fun ntpcParserPreservesSubstituteHolidaysMakeupDaysAndRejectsInvalidRows() {
        val raw = """
            [
              {"date":"20260101","year":"2026","name":"中華民國開國紀念日","isholiday":"是","holidaycategory":"放假之紀念日及節日","description":"全國各機關學校放假一日。"},
              {"date":"20260220","year":"2026","name":null,"isholiday":"是","holidaycategory":"補假","description":"小年夜補假"},
              {"date":"20260221","year":"2026","name":null,"isholiday":"否","holidaycategory":"補行上班日","description":"補2月20日上班"}
            ]
        """.trimIndent()
        val parsed = RocCalendarRules.parseNtpcPages(listOf(raw), 2026, 9000L)
        assertEquals(Year.of(2026).length(), parsed.days.size)
        assertEquals(RocCalendarRules.SOURCE_NTPC, parsed.source)
        assertEquals("小年夜補假", parsed.days[LocalDate.of(2026, 2, 20)]!!.description)
        assertTrue(parsed.days[LocalDate.of(2026, 2, 21)]!!.isMakeupWorkday)
        assertFalse(parsed.days[LocalDate.of(2026, 2, 21)]!!.isHoliday)

        val badFlag = """[{"date":"20260101","year":"2026","name":"X","isholiday":"MAYBE"}]"""
        assertThrows(IOException::class.java) {
            RocCalendarRules.parseNtpcPages(listOf(badFlag), 2026, 9000L)
        }

        val wrongYear = """[{"date":"20250101","year":"2025","name":"X","isholiday":"是"}]"""
        assertThrows(IOException::class.java) {
            RocCalendarRules.parseNtpcPages(listOf(wrongYear), 2026, 9000L)
        }
    }

    @Test fun cachedScheduleParserRoundTripsValidYearAndRejectsIncompleteOrCorruptPayload() {
        assertNull(RocCalendarRules.parseCachedSchedule("not-json", 2026, null, 0L))
        assertNull(RocCalendarRules.parseCachedSchedule("""[{"d":"2026-01-01","h":true,"s":"元旦","m":false}]""", 2026, null, 0L))

        val sb = StringBuilder("[")
        var cur = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 12, 31)
        var first = true
        while (!cur.isAfter(end)) {
            if (!first) sb.append(',')
            first = false
            val isJan1 = cur == LocalDate.of(2026, 1, 1)
            sb.append("""{"d":"$cur","h":$isJan1,"s":"${if (isJan1) "開國紀念日" else ""}","m":false}""")
            cur = cur.plusDays(1)
        }
        sb.append(']')
        val roundTripped = RocCalendarRules.parseCachedSchedule(sb.toString(), 2026, RocCalendarRules.SOURCE_NTPC, 1234L)
        assertNotNull(roundTripped)
        assertEquals(365, roundTripped!!.days.size)
        assertEquals(RocCalendarRules.SOURCE_NTPC, roundTripped.source)
        assertEquals("開國紀念日", roundTripped.days[LocalDate.of(2026, 1, 1)]!!.description)
    }

    @Test fun ntpcPaginationRejectsExceedingMaxPagesWithoutTermination() {
        val page = """[{"date":"20260101","year":"2026","name":"元旦","isholiday":"是"}]"""
        assertThrows(IOException::class.java) {
            RocCalendarRules.parseNtpcPages(listOf(page, page), 2026, 1000L, maxPages = 2)
        }
    }
}
