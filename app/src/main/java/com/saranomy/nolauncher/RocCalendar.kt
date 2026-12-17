// molauncher contributors: added for ROC government calendar integration, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class RocCalendarDay(
    val date: LocalDate,
    val isHoliday: Boolean,
    val description: String,
    val isMakeupWorkday: Boolean = false
)

data class RocYearSchedule(
    val year: Int,
    val source: String,
    val fetchedAt: Long,
    val days: Map<LocalDate, RocCalendarDay>
)

enum class RocYearLoadState {
    IDLE, LOADING, LOADED, FAILED
}

object RocCalendarRules {
    const val CACHE_MS = 30L * 24 * 60 * 60 * 1000L
    const val SOURCE_TAIWAN_CALENDAR = "TaiwanCalendar"
    const val SOURCE_NTPC = "政府開放資料"
    private val MAKEUP_KEYWORDS = listOf("補行上班", "補上班", "調整上班", "補班")

    fun rocYear(adYear: Int): Int = adYear - 1911

    fun isMakeupKeyword(text: String): Boolean = MAKEUP_KEYWORDS.any { it in text }

    fun dayBadge(day: RocCalendarDay?): String {
        if (day == null) return ""
        return when {
            day.isMakeupWorkday -> {
                if (day.description.isNotBlank() && !isMakeupKeyword(day.description)) "補班·${day.description}"
                else "補班"
            }
            day.isHoliday && day.description.isNotBlank() -> "休·${day.description}"
            day.isHoliday -> "例假"
            else -> ""
        }
    }

    fun compactBadge(day: RocCalendarDay?): String {
        if (day == null) return ""
        return when {
            day.isMakeupWorkday -> "補班"
            day.isHoliday && day.description.isNotBlank() -> day.description
            else -> ""
        }
    }

    fun nextNamedHoliday(
        schedulesByYear: Map<Int, RocYearSchedule>,
        fromDate: LocalDate
    ): Pair<RocCalendarDay, Long>? {
        val startYear = fromDate.year
        val thisYear = schedulesByYear[startYear] ?: return null
        val candidateInYear = thisYear.days.values
            .filter { it.date.isAfter(fromDate) && it.isHoliday && it.description.isNotBlank() }
            .minByOrNull { it.date }
        if (candidateInYear != null) {
            return candidateInYear to ChronoUnit.DAYS.between(fromDate, candidateInYear.date)
        }
        // Only check next year when contiguous coverage exists; never skip an unloaded intervening year.
        val nextYear = schedulesByYear[startYear + 1] ?: return null
        val candidateNext = nextYear.days.values
            .filter { it.date.isAfter(fromDate) && it.isHoliday && it.description.isNotBlank() }
            .minByOrNull { it.date }
            ?: return null
        return candidateNext to ChronoUnit.DAYS.between(fromDate, candidateNext.date)
    }

    fun monthlyHighlights(
        schedule: RocYearSchedule?,
        yearMonth: YearMonth
    ): List<RocCalendarDay> {
        if (schedule == null || schedule.year != yearMonth.year) return emptyList()
        return schedule.days.values
            .filter {
                it.date.year == yearMonth.year &&
                    it.date.monthValue == yearMonth.monthValue &&
                    (it.isMakeupWorkday || (it.isHoliday && it.description.isNotBlank()))
            }
            .sortedBy { it.date }
    }

    fun formatCompactStatus(
        schedulesByYear: Map<Int, RocYearSchedule>,
        today: LocalDate
    ): String {
        val schedule = schedulesByYear[today.year] ?: return ""
        val day = schedule.days[today]
        val todayTag = dayBadge(day)
        if (todayTag.isNotEmpty() && (day?.isMakeupWorkday == true || day?.description?.isNotBlank() == true)) {
            return todayTag
        }
        val next = nextNamedHoliday(schedulesByYear, today)
        if (next != null) {
            val (holiday, diff) = next
            val prefix = if (todayTag.isNotEmpty()) "$todayTag · " else ""
            return "${prefix}距${holiday.description} ${diff}天"
        }
        return todayTag
    }

    fun parseTaiwanCalendar(raw: String, expectedYear: Int, now: Long): RocYearSchedule {
        val arr = MiniJson.parseArray(raw)
        val expectedLength = Year.of(expectedYear).length()
        val map = LinkedHashMap<LocalDate, RocCalendarDay>(expectedLength)
        for (item in arr.items) {
            val obj = item as? JsonObj ?: throw IOException("Invalid TaiwanCalendar item")
            val dateStr = obj.str("date")?.trim() ?: throw IOException("Missing date")
            if (dateStr.length != 8) throw IOException("Invalid date '$dateStr'")
            val date = try {
                LocalDate.parse(dateStr, DateTimeFormatter.BASIC_ISO_DATE)
            } catch (e: DateTimeException) {
                throw IOException("Invalid calendar date '$dateStr'", e)
            }
            if (date.year != expectedYear) throw IOException("Wrong year ${date.year} in $expectedYear feed")
            if (date in map) throw IOException("Duplicate date $date in TaiwanCalendar feed")
            val isHoliday = obj.bool("isHoliday") ?: throw IOException("Malformed isHoliday for $date")
            val desc = obj.str("description")?.trim().orEmpty()
            val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            val isMakeup = !isHoliday && (weekend || isMakeupKeyword(desc))
            map[date] = RocCalendarDay(
                date = date,
                isHoliday = isHoliday,
                description = if (isMakeup && desc.isBlank()) "補行上班" else desc,
                isMakeupWorkday = isMakeup
            )
        }
        if (map.size != expectedLength) {
            throw IOException("Incomplete TaiwanCalendar year $expectedYear: got ${map.size}/$expectedLength days")
        }
        return RocYearSchedule(expectedYear, SOURCE_TAIWAN_CALENDAR, now, map)
    }

    fun parseNtpcPages(pages: List<String>, expectedYear: Int, now: Long, maxPages: Int = 10): RocYearSchedule {
        if (pages.isEmpty()) throw IOException("No NTPC pages")
        val special = LinkedHashMap<LocalDate, RocCalendarDay>(160)
        var reachedEnd = false
        for (raw in pages) {
            val arr = MiniJson.parseArray(raw)
            if (arr.items.isEmpty()) {
                reachedEnd = true
                break
            }
            for (item in arr.items) {
                val obj = item as? JsonObj ?: throw IOException("Invalid NTPC row")
                val rowYearStr = obj.str("year")?.trim()
                if (rowYearStr != null && rowYearStr != expectedYear.toString()) {
                    throw IOException("Wrong year $rowYearStr in NTPC $expectedYear feed")
                }
                val dateStr = obj.str("date")?.trim() ?: throw IOException("Missing NTPC date")
                if (dateStr.length != 8) throw IOException("Invalid NTPC date '$dateStr'")
                val date = try {
                    LocalDate.parse(dateStr, DateTimeFormatter.BASIC_ISO_DATE)
                } catch (e: DateTimeException) {
                    throw IOException("Invalid NTPC date '$dateStr'", e)
                }
                if (date.year != expectedYear) throw IOException("Wrong date year ${date.year} in NTPC $expectedYear feed")
                if (date in special) throw IOException("Duplicate NTPC date $date")
                val flag = obj.str("isholiday")?.trim()
                val isHoliday = when (flag) {
                    "是" -> true
                    "否" -> false
                    else -> throw IOException("Malformed NTPC isholiday '$flag' for $date")
                }
                val cat = obj.str("holidaycategory")?.trim().orEmpty()
                val name = obj.str("name")?.trim().orEmpty()
                val desc = obj.str("description")?.trim().orEmpty()
                val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
                val isMakeup = !isHoliday && (weekend || isMakeupKeyword(cat) || isMakeupKeyword(name) || isMakeupKeyword(desc))
                val label = when {
                    name.isNotBlank() -> name
                    isMakeup -> "補行上班"
                    isHoliday && ("補假" in cat || "補假" in desc || "調整放假" in cat || "調整放假" in desc) ->
                        desc.ifBlank { cat }
                    else -> ""
                }
                special[date] = RocCalendarDay(
                    date = date,
                    isHoliday = isHoliday,
                    description = label,
                    isMakeupWorkday = isMakeup
                )
            }
        }
        if (!reachedEnd && pages.size >= maxPages) {
            throw IOException("NTPC pagination exceeded $maxPages pages without terminating")
        }
        if (special.isEmpty()) throw IOException("Empty NTPC calendar entries for $expectedYear")

        val fullMap = LinkedHashMap<LocalDate, RocCalendarDay>(Year.of(expectedYear).length())
        var cursor = LocalDate.of(expectedYear, 1, 1)
        val end = LocalDate.of(expectedYear, 12, 31)
        while (!cursor.isAfter(end)) {
            val existing = special[cursor]
            if (existing != null) {
                fullMap[cursor] = existing
            } else {
                val weekend = cursor.dayOfWeek == DayOfWeek.SATURDAY || cursor.dayOfWeek == DayOfWeek.SUNDAY
                fullMap[cursor] = RocCalendarDay(date = cursor, isHoliday = weekend, description = "")
            }
            cursor = cursor.plusDays(1)
        }
        return RocYearSchedule(expectedYear, SOURCE_NTPC, now, fullMap)
    }

    fun parseCachedSchedule(raw: String, expectedYear: Int, source: String?, fetchedAt: Long): RocYearSchedule? {
        return try {
            val arr = MiniJson.parseArray(raw)
            val expectedLength = Year.of(expectedYear).length()
            if (arr.items.size != expectedLength) return null
            val map = LinkedHashMap<LocalDate, RocCalendarDay>(expectedLength)
            for (item in arr.items) {
                val obj = item as? JsonObj ?: return null
                val date = LocalDate.parse(obj.str("d") ?: return null)
                if (date.year != expectedYear || date in map) return null
                val isHoliday = obj.bool("h") ?: return null
                val desc = obj.str("s").orEmpty()
                val isMakeup = obj.bool("m") ?: false
                map[date] = RocCalendarDay(date, isHoliday, desc, isMakeup)
            }
            if (map.size != expectedLength) null
            else RocYearSchedule(expectedYear, normalizeSource(source), fetchedAt, map)
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeSource(source: String?): String = when (source) {
        SOURCE_NTPC -> SOURCE_NTPC
        else -> SOURCE_TAIWAN_CALENDAR
    }
}

class RocCalendarRepository(
    context: Context,
    private val httpGet: suspend (String) -> String = { url -> NetworkUtil.httpGetBounded(url) },
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val prefs = context.getSharedPreferences("roc_calendar", Context.MODE_PRIVATE)

    fun cached(year: Int): RocYearSchedule? {
        val packed = prefs.getString("schedule_$year", null)
        if (packed != null) {
            return runCatching {
                val obj = MiniJson.parseObject(packed)
                val arr = obj.arr("days") ?: return null
                val source = obj.str("source")
                val fetchedAt = obj.num("fetchedAt")?.toLong() ?: 0L
                val expectedLength = Year.of(year).length()
                if (arr.items.size != expectedLength) return null
                val map = LinkedHashMap<LocalDate, RocCalendarDay>(expectedLength)
                for (item in arr.items) {
                    val row = item as? JsonObj ?: return null
                    val date = LocalDate.parse(row.str("d") ?: return null)
                    if (date.year != year || date in map) return null
                    val isHoliday = row.bool("h") ?: return null
                    val desc = row.str("s").orEmpty()
                    val isMakeup = row.bool("m") ?: false
                    map[date] = RocCalendarDay(date, isHoliday, desc, isMakeup)
                }
                if (map.size != expectedLength) null
                else RocYearSchedule(
                    year,
                    if (source == RocCalendarRules.SOURCE_NTPC) RocCalendarRules.SOURCE_NTPC else RocCalendarRules.SOURCE_TAIWAN_CALENDAR,
                    fetchedAt,
                    map
                )
            }.getOrNull()
        }
        val raw = prefs.getString("days_$year", null) ?: return null
        val source = prefs.getString("source_$year", null)
        val fetchedAt = prefs.getLong("fetched_$year", 0L)
        return RocCalendarRules.parseCachedSchedule(raw, year, source, fetchedAt)
    }

    fun shouldFetch(cached: RocYearSchedule?, now: Long, force: Boolean): Boolean {
        if (force || cached == null) return true
        val age = now - cached.fetchedAt
        return age < 0 || age >= RocCalendarRules.CACHE_MS
    }

    suspend fun fetchYear(year: Int, persist: Boolean = true): RocYearSchedule {
        currentCoroutineContext().ensureActive()
        val now = clock()
        val schedule = try {
            val raw = httpGet("https://cdn.jsdelivr.net/gh/ruyut/TaiwanCalendar/data/$year.json")
            RocCalendarRules.parseTaiwanCalendar(raw, year, now)
        } catch (primaryErr: Exception) {
            if (primaryErr is CancellationException) throw primaryErr
            currentCoroutineContext().ensureActive()
            try {
                fetchNtpcAllPages(year, now)
            } catch (fallbackErr: Exception) {
                if (fallbackErr is CancellationException) throw fallbackErr
                primaryErr.addSuppressed(fallbackErr)
                throw primaryErr
            }
        }
        currentCoroutineContext().ensureActive()
        if (persist) save(schedule)
        return schedule
    }

    private suspend fun fetchNtpcAllPages(year: Int, now: Long): RocYearSchedule {
        val pageSize = 500
        val maxPages = 10
        val pages = ArrayList<String>(2)
        for (page in 0 until maxPages) {
            currentCoroutineContext().ensureActive()
            val url = "https://data.ntpc.gov.tw/api/datasets/308dcd75-6434-45bc-a95f-584da4fed251/json?%24filter=year%20eq%20$year&page=$page&size=$pageSize"
            val raw = httpGet(url)
            pages.add(raw)
            val arr = MiniJson.parseArray(raw)
            if (arr.items.isEmpty()) break
        }
        return RocCalendarRules.parseNtpcPages(pages, year, now, maxPages)
    }

    fun save(schedule: RocYearSchedule) {
        val arr = JSONArray()
        schedule.days.values.sortedBy { it.date }.forEach { day ->
            arr.put(
                JSONObject()
                    .put("d", day.date.toString())
                    .put("h", day.isHoliday)
                    .put("s", day.description)
                    .put("m", day.isMakeupWorkday)
            )
        }
        val packed = JSONObject()
            .put("source", schedule.source)
            .put("fetchedAt", schedule.fetchedAt)
            .put("days", arr)
            .toString()
        prefs.edit()
            .putString("schedule_${schedule.year}", packed)
            .apply()
    }
}
