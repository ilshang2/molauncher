// molauncher contributors: added for Bing standby archive parser and gallery tests, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class StandbyGalleryTest {
    @Test fun parsesBingArchiveEntriesAndFiltersIncompleteRows() {
        val raw = """
            {
              "images": [
                {
                  "startdate": "20261217",
                  "urlbase": "/th?id=OHR.BosqueGeese_ROW7807907805",
                  "title": "Snow geese",
                  "copyright": "Snow geese fly in Bosque del Apache"
                },
                {
                  "startdate": "20261216",
                  "urlbase": "",
                  "title": "Broken row"
                },
                {
                  "startdate": "20261215",
                  "urlbase": "/th?id=OHR.FallbackTitle_ROW123",
                  "title": "",
                  "copyright": "Fallback test"
                }
              ]
            }
        """.trimIndent()
        val parsed = BingArchiveParser.parse(raw)
        assertEquals(2, parsed.size)
        assertEquals("20261217", parsed[0].startDate)
        assertEquals("Snow geese", parsed[0].title)
        assertEquals("Bing 每日精選 (20261215)", parsed[1].title)

        assertThrows(IOException::class.java) {
            BingArchiveParser.parse("""{"other":[]}""")
        }
    }

    @Test fun sanitizesFilenamesAndIncludesTwoBuiltInStandbyImages() {
        assertEquals("bing_20261217_.png", BingArchiveParser.sanitizeFileName("bing/20261217?.png"))
        assertEquals("standby_wallpaper.png", BingArchiveParser.sanitizeFileName(""))
        assertEquals(2, StandbyGalleryRepository.BUILT_INS.size)
        assertTrue(StandbyGalleryRepository.BUILT_INS.all { it.isBuiltIn && it.assetPath != null })
    }
}
