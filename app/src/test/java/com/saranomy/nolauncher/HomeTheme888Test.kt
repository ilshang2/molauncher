// molauncher contributors: added for 888theme multi-theme launcher tests, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class HomeTheme888Test {
    @Test fun registryResolvesClassicByDefaultAndSupportsProphet() {
        assertEquals(HomeThemeRegistry.ID_CLASSIC, HomeThemeRegistry.resolve(null).id)
        assertEquals(HomeThemeRegistry.ID_CLASSIC, HomeThemeRegistry.resolve("unknown").id)
        val prophet = HomeThemeRegistry.resolve(HomeThemeRegistry.ID_DAILY_PROPHET)
        assertEquals(2, prophet.order)
        assertTrue(prophet.defaultFullscreen)
        assertFalse(HomeThemeRegistry.resolve(HomeThemeRegistry.ID_CLASSIC).defaultFullscreen)
    }

    @Test fun seasonEditionCoversAllTwelveMonths() {
        assertEquals("WINTER EDITION", DailyProphetRules.seasonEdition(12))
        assertEquals("WINTER EDITION", DailyProphetRules.seasonEdition(1))
        assertEquals("SPRING EDITION", DailyProphetRules.seasonEdition(3))
        assertEquals("SUMMER EDITION", DailyProphetRules.seasonEdition(7))
        assertEquals("AUTUMN EDITION", DailyProphetRules.seasonEdition(10))
    }

    @Test fun englishMonthDayFormatsInUppercase() {
        assertEquals("DEC 14", DailyProphetRules.englishMonthDay(LocalDate.of(2026, 12, 14)))
    }

    @Test fun quoteCyclesSafelyAcrossPositiveAndNegativeOffsets() {
        val first = DailyProphetRules.quoteFor(1, 0)
        val next = DailyProphetRules.quoteFor(1, 1)
        val wrapped = DailyProphetRules.quoteFor(1, DailyProphetRules.QUOTES.size)
        assertNotEquals(first, next)
        assertEquals(first, wrapped)
        assertTrue(DailyProphetRules.quoteFor(0, -1).isNotBlank())
    }

    @Test fun initialSlotsRespectInstalledLimitNineAndKeepClassicOrderFirst() {
        val installed = setOf(
            "org.koreader.launcher",
            "com.bilingify.readest",
            "com.android.vending",
            "org.localsend.localsend_app",
            "com.topjohnwu.magisk",
            "com.android.settings",
            "com.example.a",
            "com.example.b",
            "com.example.c",
            "com.example.d"
        )
        val classic = listOf("com.example.d", "org.koreader.launcher", "com.not.installed")
        val slots = DailyProphetRules.initialSlots(installed, classic)
        assertEquals(9, slots.size)
        assertEquals("com.example.d", slots[0])
        assertEquals("org.koreader.launcher", slots[1])
        assertFalse("com.not.installed" in slots)
    }

    @Test fun defaultIconAndSubtitleMatchKnownPackagesAndActions() {
        assertEquals("魔法總覽", DailyProphetRules.defaultSubtitle(ProphetActions.ALL_APPS, "全部 App"))
        assertEquals(ProphetIconKey.CASTLE, DailyProphetRules.defaultIconKey(ProphetActions.ALL_APPS, "全部 App"))
        assertEquals("系統設定", DailyProphetRules.defaultSubtitle("com.android.settings", "設定"))
        assertEquals(ProphetIconKey.GEAR_SUN, DailyProphetRules.defaultIconKey("com.android.settings", "設定"))
        assertEquals("飛路傳書", DailyProphetRules.defaultSubtitle("org.localsend.localsend_app", "LocalSend"))
        assertEquals(ProphetIconKey.COMPASS, DailyProphetRules.defaultIconKey("org.localsend.localsend_app", "LocalSend"))
    }
}
