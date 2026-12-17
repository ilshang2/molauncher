// molauncher contributors: added for MiniJson unit tests, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import org.junit.Assert.*
import org.junit.Test

class NetworkUtilTest {
    @Test fun parsesObjectsArraysPrimitivesAndBom() {
        val raw = "\uFEFF  {\"name\":\"台北\",\"temp\":21.5,\"code\":2,\"ok\":true,\"note\":null,\"arr\":[1,2,3]}"
        val obj = MiniJson.parseObject(raw)
        assertEquals("台北", obj.str("name"))
        assertEquals(21.5, obj.num("temp")!!, 0.001)
        assertEquals(2, obj.intVal("code"))
        assertEquals(true, obj.bool("ok"))
        assertNull(obj.str("note"))
        assertEquals(3, obj.arr("arr")!!.items.size)
    }

    @Test fun rejectsInfiniteOverflowAndOutOfRangeIntegers() {
        val obj = MiniJson.parseObject("""{"big":3000000000,"neg":-3000000000,"nanStr":"NaN","infStr":"Infinity"}""")
        assertNull(obj.intVal("big"))
        assertNull(obj.intVal("neg"))
        assertNull(obj.num("nanStr"))
        assertNull(obj.num("infStr"))

        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parseObject("""{"overflow":1e500}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parseObject("""{"bad":01}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parseObject("""{"bad":1.}""")
        }
    }

    @Test fun validatesUnicodeEscapesAndNestingDepth() {
        val valid = MiniJson.parseObject("""{"s":"\u53f0\u5317"}""")
        assertEquals("台北", valid.str("s"))

        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parseObject("""{"s":"\u-001"}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parseObject("""{"s":"\u+041"}""")
        }

        val tooDeep = "[".repeat(40) + "]".repeat(40)
        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parse(tooDeep)
        }
    }

    @Test fun rejectsTrailingContent() {
        assertThrows(IllegalArgumentException::class.java) {
            MiniJson.parse("""{"a":1} extra""")
        }
    }
}
