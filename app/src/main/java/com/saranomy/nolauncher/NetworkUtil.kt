// molauncher contributors: shared bounded HTTP client and pure-Kotlin JSON parser, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicReference

object NetworkUtil {
    const val DEFAULT_DEADLINE_MS = 12_000L
    const val DEFAULT_MAX_BYTES = 1024 * 1024 // 1 MiB

    suspend fun httpGetBounded(
        url: String,
        deadlineMs: Long = DEFAULT_DEADLINE_MS,
        maxBytes: Int = DEFAULT_MAX_BYTES
    ): String = String(httpGetBytesBounded(url, deadlineMs, maxBytes, accept = "application/json"), Charsets.UTF_8)

    suspend fun httpGetBytesBounded(
        url: String,
        deadlineMs: Long = DEFAULT_DEADLINE_MS,
        maxBytes: Int = DEFAULT_MAX_BYTES,
        accept: String = "*/*"
    ): ByteArray = withTimeout(deadlineMs) {
        withContext(Dispatchers.IO) {
            currentCoroutineContext().ensureActive()
            val deadlineNs = deadlineMs * 1_000_000L
            val startedNs = System.nanoTime()
            val connRef = AtomicReference<HttpURLConnection?>(null)
            val jobHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause != null) {
                    runCatching { connRef.getAndSet(null)?.disconnect() }
                }
            }
            val conn = URL(url).openConnection() as HttpURLConnection
            connRef.set(conn)
            try {
                val remainingMs = ((deadlineNs - (System.nanoTime() - startedNs)) / 1_000_000L).toInt().coerceAtLeast(1)
                conn.connectTimeout = minOf(4_000, remainingMs)
                conn.readTimeout = minOf(6_000, remainingMs)
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("Accept", accept)
                conn.setRequestProperty("User-Agent", "molauncher/1.0")
                val code = conn.responseCode
                currentCoroutineContext().ensureActive()
                if (System.nanoTime() - startedNs > deadlineNs) {
                    throw IOException("Request exceeded total deadline (${deadlineMs}ms)")
                }
                if (code != 200) throw IOException("HTTP $code from service")
                val contentLength = conn.contentLengthLong
                if (contentLength > maxBytes) throw IOException("Response exceeds byte limit ($contentLength)")
                conn.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        if (System.nanoTime() - startedNs > deadlineNs) {
                            throw IOException("Request exceeded total deadline (${deadlineMs}ms)")
                        }
                        val read = input.read(buf)
                        if (System.nanoTime() - startedNs > deadlineNs) {
                            throw IOException("Request exceeded total deadline (${deadlineMs}ms)")
                        }
                        if (read == -1) break
                        if (read == 0) continue
                        total += read
                        if (total > maxBytes) throw IOException("Response exceeded byte limit ($maxBytes)")
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
            } finally {
                jobHandle?.dispose()
                connRef.set(null)
                conn.disconnect()
            }
        }
    }
}

sealed interface JsonVal

data class JsonObj(val fields: Map<String, JsonVal>) : JsonVal {
    fun obj(key: String): JsonObj? = fields[key] as? JsonObj
    fun arr(key: String): JsonArr? = fields[key] as? JsonArr
    fun str(key: String): String? = (fields[key] as? JsonStr)?.value
    fun bool(key: String): Boolean? = (fields[key] as? JsonBool)?.value
    fun num(key: String): Double? = when (val v = fields[key]) {
        is JsonNum -> v.value.takeIf { it.isFinite() }
        is JsonStr -> v.value.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
        else -> null
    }
    fun intVal(key: String): Int? = when (val v = fields[key]) {
        is JsonNum -> if (
            v.value.isFinite() &&
            v.value % 1.0 == 0.0 &&
            v.value >= Int.MIN_VALUE.toDouble() &&
            v.value <= Int.MAX_VALUE.toDouble()
        ) v.value.toInt() else null
        is JsonStr -> v.value.trim().toIntOrNull()
        else -> null
    }
}

data class JsonArr(val items: List<JsonVal>) : JsonVal
data class JsonStr(val value: String) : JsonVal
data class JsonNum(val value: Double) : JsonVal
data class JsonBool(val value: Boolean) : JsonVal
data object JsonNull : JsonVal

/** Lightweight pure-Kotlin JSON parser so raw-payload parsing is deterministic in JVM unit tests. */
object MiniJson {
    private const val MAX_DEPTH = 32

    fun parse(raw: String): JsonVal {
        val clean = if (raw.startsWith("\uFEFF")) raw.substring(1) else raw
        val parser = Parser(clean)
        val value = parser.readValue(0)
        parser.skipWhitespace()
        if (!parser.eof()) throw IllegalArgumentException("Unexpected trailing JSON content")
        return value
    }

    fun parseObject(raw: String): JsonObj =
        parse(raw) as? JsonObj ?: throw IllegalArgumentException("Expected JSON object")

    fun parseArray(raw: String): JsonArr =
        parse(raw) as? JsonArr ?: throw IllegalArgumentException("Expected JSON array")

    private class Parser(private val s: String) {
        private var pos = 0

        fun eof(): Boolean = pos >= s.length

        fun skipWhitespace() {
            while (pos < s.length) {
                val c = s[pos]
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') pos++ else break
            }
        }

        fun readValue(depth: Int): JsonVal {
            if (depth > MAX_DEPTH) throw IllegalArgumentException("JSON nesting too deep")
            skipWhitespace()
            if (pos >= s.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = s[pos]) {
                '{' -> readObject(depth + 1)
                '[' -> readArray(depth + 1)
                '"' -> JsonStr(readString())
                't', 'f' -> readBoolean()
                'n' -> readNull()
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected JSON char '$ch' at $pos")
            }
        }

        private fun readObject(depth: Int): JsonObj {
            pos++ // '{'
            skipWhitespace()
            val map = LinkedHashMap<String, JsonVal>()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return JsonObj(map)
            }
            while (true) {
                skipWhitespace()
                if (pos >= s.length || s[pos] != '"') throw IllegalArgumentException("Expected key at $pos")
                val key = readString()
                skipWhitespace()
                if (pos >= s.length || s[pos] != ':') throw IllegalArgumentException("Expected ':' at $pos")
                pos++
                map[key] = readValue(depth)
                skipWhitespace()
                if (pos >= s.length) throw IllegalArgumentException("Unterminated object")
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return JsonObj(map) }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun readArray(depth: Int): JsonArr {
            pos++ // '['
            skipWhitespace()
            val list = ArrayList<JsonVal>()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return JsonArr(list)
            }
            while (true) {
                list.add(readValue(depth))
                skipWhitespace()
                if (pos >= s.length) throw IllegalArgumentException("Unterminated array")
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return JsonArr(list) }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun readString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < s.length) {
                val ch = s[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= s.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = s[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > s.length) throw IllegalArgumentException("Invalid unicode escape")
                                var codePoint = 0
                                for (i in 0 until 4) {
                                    val c = s[pos + i]
                                    val digit = when (c) {
                                        in '0'..'9' -> c - '0'
                                        in 'a'..'f' -> c - 'a' + 10
                                        in 'A'..'F' -> c - 'A' + 10
                                        else -> throw IllegalArgumentException("Invalid unicode hex char '$c'")
                                    }
                                    codePoint = (codePoint shl 4) or digit
                                }
                                sb.append(codePoint.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun readBoolean(): JsonBool {
            return if (s.startsWith("true", pos)) {
                pos += 4
                JsonBool(true)
            } else if (s.startsWith("false", pos)) {
                pos += 5
                JsonBool(false)
            } else {
                throw IllegalArgumentException("Invalid boolean at $pos")
            }
        }

        private fun readNull(): JsonNull {
            if (s.startsWith("null", pos)) {
                pos += 4
                return JsonNull
            }
            throw IllegalArgumentException("Invalid null at $pos")
        }

        private fun readNumber(): JsonNum {
            val start = pos
            if (s[pos] == '-') pos++
            if (pos >= s.length || s[pos] !in '0'..'9') throw IllegalArgumentException("Invalid number at $start")
            if (s[pos] == '0') {
                pos++
                if (pos < s.length && s[pos] in '0'..'9') throw IllegalArgumentException("Leading zero in number at $start")
            } else {
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            if (pos < s.length && s[pos] == '.') {
                pos++
                if (pos >= s.length || s[pos] !in '0'..'9') throw IllegalArgumentException("Invalid fraction at $start")
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            if (pos < s.length && (s[pos] == 'e' || s[pos] == 'E')) {
                pos++
                if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
                if (pos >= s.length || s[pos] !in '0'..'9') throw IllegalArgumentException("Invalid exponent at $start")
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            val num = s.substring(start, pos).toDoubleOrNull()
                ?.takeIf { it.isFinite() }
                ?: throw IllegalArgumentException("Invalid or infinite number at $start")
            return JsonNum(num)
        }
    }
}
