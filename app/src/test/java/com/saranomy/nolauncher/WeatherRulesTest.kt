// molauncher contributors: added or modified for the reading dashboard, 2026-12-03. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant

class WeatherRulesTest {
    private val city = WeatherCity.TAIPEI
    private val now = Instant.parse("2026-12-03T05:00:00Z").toEpochMilli()
    private fun data() = WeatherForecast(city.key, city.today(now), 22.4, 17.2, 28.9, 45, now)

    @Test fun sameDayFreshCacheDoesNotFetchButExpiredDoes() {
        assertFalse(WeatherRules.shouldFetch(data(), city, now + 1000, 0, false))
        assertTrue(WeatherRules.shouldFetch(data(), city, now + WeatherRules.CACHE_MS, 0, false))
    }

    @Test fun yesterdayAndOtherCityAreNeverShownAsToday() {
        assertFalse(WeatherRules.usable(data().copy(date = city.today(now).minusDays(1)), city, now))
        assertFalse(WeatherRules.usable(data(), WeatherCity.QUICK[1], now))
        assertTrue(WeatherRules.shouldFetch(data().copy(date = city.today(now).minusDays(1)), city, now, 0, false))
    }

    @Test fun cityTimezoneDefinesTheDay() {
        val la = WeatherCity("Los Angeles", 34.05, -118.24, "America/Los_Angeles")
        assertEquals("2026-12-02", la.today(now).toString())
        assertEquals("2026-12-03", city.today(now).toString())
    }

    @Test fun failureBackoffAndMidnightCrossBehaveCorrectly() {
        assertFalse(WeatherRules.shouldFetch(null, city, now, now - 1000, false))
        assertFalse(WeatherRules.shouldFetch(null, city, now, now - 1000, true))
        assertTrue(WeatherRules.shouldFetch(data(), city, now, now - 10000, true))
        assertTrue(WeatherRules.shouldFetch(null, city, now, now - 900000, false))

        // Crossing local midnight (23:55 -> 00:02 Taipei) permits auto retry despite recent pre-midnight fetch.
        val beforeMidnight = Instant.parse("2026-12-03T15:55:00Z").toEpochMilli()
        val afterMidnight = Instant.parse("2026-12-03T16:02:00Z").toEpochMilli()
        val prevDayData = data().copy(date = city.today(beforeMidnight), fetchedAt = beforeMidnight)
        assertTrue(WeatherRules.shouldFetch(prevDayData, city, afterMidnight, beforeMidnight, false))

        // If an attempt ALREADY failed today after midnight, 15-min cooldown must hold even while cached forecast is yesterday's.
        val failedAfterMidnight = Instant.parse("2026-12-03T16:01:00Z").toEpochMilli()
        assertFalse(WeatherRules.shouldFetch(prevDayData, city, afterMidnight, failedAfterMidnight, false))
    }

    @Test fun invalidValuesAndClockRollbackInvalidateCache() {
        assertTrue(WeatherRules.usable(data().copy(temp = 16.5), city, now))
        assertFalse(WeatherRules.usable(data().copy(temp = Double.NaN), city, now))
        assertFalse(WeatherRules.usable(data().copy(low = Double.NaN), city, now))
        assertFalse(WeatherRules.usable(data().copy(low = 30.0), city, now))
        assertTrue(WeatherRules.shouldFetch(data(), city, now - 1000, now, false))
    }

    @Test fun codesIncludeFogFreezingRainSleetThunderAndUnknown() {
        assertEquals(WeatherKind.FOG, WeatherRules.kind(45))
        assertEquals(WeatherKind.FREEZING_RAIN, WeatherRules.kind(67))
        assertEquals(WeatherKind.SLEET, WeatherRules.kind(68))
        assertEquals(WeatherKind.THUNDER, WeatherRules.kind(97))
        assertEquals(WeatherKind.UNKNOWN, WeatherRules.kind(-1))
    }

    @Test fun wttrCodesMapToExpectedWeatherKinds() {
        assertEquals(WeatherKind.SUN, WeatherRules.kind(WeatherRules.wmoFromWttrCode(113)))
        assertEquals(WeatherKind.PARTLY_CLOUDY, WeatherRules.kind(WeatherRules.wmoFromWttrCode(116)))
        assertEquals(WeatherKind.CLOUD, WeatherRules.kind(WeatherRules.wmoFromWttrCode(122)))
        assertEquals(WeatherKind.FOG, WeatherRules.kind(WeatherRules.wmoFromWttrCode(248)))
        assertEquals(WeatherKind.DRIZZLE, WeatherRules.kind(WeatherRules.wmoFromWttrCode(266)))
        assertEquals(WeatherKind.RAIN, WeatherRules.kind(WeatherRules.wmoFromWttrCode(296)))
        assertEquals(WeatherKind.RAIN, WeatherRules.kind(WeatherRules.wmoFromWttrCode(302)))
        assertEquals(WeatherKind.FREEZING_RAIN, WeatherRules.kind(WeatherRules.wmoFromWttrCode(311)))
        assertEquals(WeatherKind.SLEET, WeatherRules.kind(WeatherRules.wmoFromWttrCode(317)))
        assertEquals(WeatherKind.SLEET, WeatherRules.kind(WeatherRules.wmoFromWttrCode(320)))
        assertEquals(WeatherKind.SNOW, WeatherRules.kind(WeatherRules.wmoFromWttrCode(332)))
        assertEquals(WeatherKind.THUNDER, WeatherRules.kind(WeatherRules.wmoFromWttrCode(389)))
        assertEquals(WeatherKind.UNKNOWN, WeatherRules.kind(WeatherRules.wmoFromWttrCode(999)))
    }

    @Test fun openMeteoParserRejectsMissingDayAndParsesObservationTime() {
        val valid = """
            {
              "current": {"time": "2026-12-03T12:45", "temperature_2m": 21.5, "weather_code": 2},
              "daily": {
                "time": ["2026-12-03", "2026-12-04"],
                "temperature_2m_min": [17.0, 16.0],
                "temperature_2m_max": [24.0, 23.0]
              }
            }
        """.trimIndent()
        val parsed = WeatherRepository.parseOpenMeteoForecast(valid, city, now)
        assertEquals(WeatherForecast.SOURCE_OPEN_METEO, parsed.source)
        assertEquals(21.5, parsed.temp, 0.01)
        assertFalse(WeatherRules.isObservationStale(parsed, city, now))
        assertTrue(WeatherRules.isObservationStale(parsed, city, now + 3 * 60 * 60 * 1000L))

        val missingDay = """
            {
              "current": {"time": "2026-12-04T12:00", "temperature_2m": 20.0, "weather_code": 0},
              "daily": {"time": ["2026-12-04"], "temperature_2m_min": [16.0], "temperature_2m_max": [22.0]}
            }
        """.trimIndent()
        assertThrows(IOException::class.java) {
            WeatherRepository.parseOpenMeteoForecast(missingDay, city, now)
        }
    }

    @Test fun wttrParserRequiresExactDateIgnoresMalformedSiblingAndRejectsEmptyOrReversed() {
        val withMalformedSibling = """
            {
              "current_condition": [{"temp_C": "19", "weatherCode": "296", "localObsDateTime": "2026-12-03 1:05 PM"}],
              "weather": [
                "bad-sibling-row",
                {"date": "2026-12-03", "mintempC": "18", "maxtempC": "22"}
              ]
            }
        """.trimIndent()
        val parsed = WeatherRepository.parseWttrForecast(withMalformedSibling, city, now)
        assertEquals(WeatherForecast.SOURCE_WTTR, parsed.source)
        assertEquals(WeatherKind.RAIN, WeatherRules.kind(parsed.code))
        assertEquals(18.0, parsed.low, 0.01)
        assertEquals(22.0, parsed.high, 0.01)
        // Single-digit hour (1:05 PM = 5 min ahead of 13:00 local `now`) must not trigger false stale.
        assertFalse(WeatherRules.isObservationStale(parsed, city, now))
        // Observation > 2h old is stale.
        assertTrue(WeatherRules.isObservationStale(parsed, city, parsed.observedAt!! + 3 * 60 * 60 * 1000L))

        val absentDate = """
            {
              "current_condition": [{"temp_C": "19", "weatherCode": "113"}],
              "weather": [{"date": "2026-12-04", "mintempC": "18", "maxtempC": "22"}]
            }
        """.trimIndent()
        assertThrows(IOException::class.java) {
            WeatherRepository.parseWttrForecast(absentDate, city, now)
        }

        val emptyCurrent = """{"current_condition": [], "weather": [{"date": "2026-12-03", "mintempC": "18", "maxtempC": "22"}]}"""
        assertThrows(IOException::class.java) {
            WeatherRepository.parseWttrForecast(emptyCurrent, city, now)
        }

        val reversedRange = """
            {
              "current_condition": [{"temp_C": "19", "weatherCode": "113"}],
              "weather": [{"date": "2026-12-03", "mintempC": "25", "maxtempC": "20"}]
            }
        """.trimIndent()
        assertThrows(IOException::class.java) {
            WeatherRepository.parseWttrForecast(reversedRange, city, now)
        }
    }
}
