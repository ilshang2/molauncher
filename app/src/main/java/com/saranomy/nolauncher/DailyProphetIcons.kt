// molauncher contributors: added for 888theme Daily Prophet layout, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProphetLineIcon(
    key: ProphetIconKey,
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF111111)
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = 1.65f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (key) {
            ProphetIconKey.BOOK -> drawBook(s, tint, stroke)
            ProphetIconKey.NOVEL -> drawNovel(s, tint, stroke)
            ProphetIconKey.OWL -> drawOwl(s, tint, stroke)
            ProphetIconKey.WAND -> drawWand(s, tint, stroke)
            ProphetIconKey.COMPASS -> drawCompass(s, tint, stroke)
            ProphetIconKey.CRYSTAL -> drawCrystal(s, tint, stroke)
            ProphetIconKey.FLASK -> drawFlask(s, tint, stroke)
            ProphetIconKey.GEAR_SUN -> drawGearSun(s, tint, stroke)
            ProphetIconKey.CASTLE -> drawCastle(s, tint, stroke)
            ProphetIconKey.QUILL -> drawQuill(s, tint, stroke)
            ProphetIconKey.LANTERN -> drawLantern(s, tint, stroke)
            ProphetIconKey.FOLDER -> drawFolder(s, tint, stroke)
            ProphetIconKey.GLASSES -> drawGlasses(s, tint, stroke)
            ProphetIconKey.LIGHTNING -> drawLightning(s, tint, stroke)
            ProphetIconKey.BOOKMARK -> drawBookmark(s, tint, stroke)
            ProphetIconKey.MAIL -> drawMail(s, tint, stroke)
        }
    }
}

@Composable
fun ProphetCrestIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF111111)
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = 1.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(tint, radius = 10.5f * s, center = Offset(12f * s, 12f * s), style = stroke)
        drawCircle(tint, radius = 8.3f * s, center = Offset(12f * s, 12f * s), style = Stroke(width = 0.8f * s))
        // Mini owl crest in center
        val path = Path().apply {
            moveTo(7.5f * s, 8.5f * s)
            lineTo(9.5f * s, 10f * s)
            lineTo(14.5f * s, 10f * s)
            lineTo(16.5f * s, 8.5f * s)
            lineTo(15.5f * s, 15.5f * s)
            lineTo(12f * s, 17f * s)
            lineTo(8.5f * s, 15.5f * s)
            close()
        }
        drawPath(path, tint, style = stroke)
        drawCircle(tint, radius = 1.1f * s, center = Offset(10.3f * s, 12.2f * s))
        drawCircle(tint, radius = 1.1f * s, center = Offset(13.7f * s, 12.2f * s))
    }
}

@Composable
fun ProphetBatteryIcon(
    percent: Int,
    charging: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF111111)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (h * 0.11f).coerceAtLeast(1.5f)
        val bodyW = w * 0.86f
        val bodyH = h * 0.72f
        val top = (h - bodyH) / 2f
        drawRoundRect(
            color = tint,
            topLeft = Offset(0f, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(h * 0.12f, h * 0.12f),
            style = Stroke(width = strokeW)
        )
        // Battery tip
        val tipW = w * 0.1f
        val tipH = bodyH * 0.44f
        drawRect(
            color = tint,
            topLeft = Offset(bodyW + strokeW * 0.3f, (h - tipH) / 2f),
            size = Size(tipW, tipH)
        )
        // Fill level
        val clamped = percent.coerceIn(0, 100) / 100f
        val pad = strokeW * 1.4f
        val fillMaxW = (bodyW - pad * 2f).coerceAtLeast(0f)
        if (clamped > 0f) {
            drawRect(
                color = tint,
                topLeft = Offset(pad, top + pad),
                size = Size(fillMaxW * clamped, (bodyH - pad * 2f).coerceAtLeast(0f))
            )
        }
        if (charging) {
            // Small indicator dot at tip
            drawCircle(
                color = tint,
                radius = strokeW,
                center = Offset(bodyW * 0.5f, h * 0.5f)
            )
        }
    }
}

@Composable
fun ProphetRefreshIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF333333)) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = 1.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(
            color = tint,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(4f * s, 4f * s),
            size = Size(16f * s, 16f * s),
            style = stroke
        )
        val arrow = Path().apply {
            moveTo(16.5f * s, 3.8f * s)
            lineTo(18.8f * s, 7.8f * s)
            lineTo(14.5f * s, 8.2f * s)
        }
        drawPath(arrow, tint, style = stroke)
    }
}

@Composable
fun ProphetGearIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF111111)) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = 1.7f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawGearSun(s, tint, stroke)
    }
}

private fun DrawScope.drawBook(s: Float, tint: Color, stroke: Stroke) {
    drawRoundRect(
        color = tint,
        topLeft = Offset(4.5f * s, 3.5f * s),
        size = Size(15f * s, 17f * s),
        cornerRadius = CornerRadius(1.2f * s, 1.2f * s),
        style = stroke
    )
    drawLine(tint, Offset(8.5f * s, 3.5f * s), Offset(8.5f * s, 20.5f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(11.5f * s, 8f * s), Offset(16.5f * s, 8f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(11.5f * s, 11.5f * s), Offset(16.5f * s, 11.5f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(11.5f * s, 15f * s), Offset(15f * s, 15f * s), strokeWidth = stroke.width)
}

private fun DrawScope.drawNovel(s: Float, tint: Color, stroke: Stroke) {
    drawRoundRect(
        color = tint,
        topLeft = Offset(5f * s, 4f * s),
        size = Size(14f * s, 16f * s),
        cornerRadius = CornerRadius(1.5f * s, 1.5f * s),
        style = stroke
    )
    drawLine(tint, Offset(3.8f * s, 7.2f * s), Offset(20.2f * s, 7.2f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(8.5f * s, 11f * s), Offset(15.5f * s, 11f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(8.5f * s, 14.5f * s), Offset(15.5f * s, 14.5f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(10f * s, 17.5f * s), Offset(14f * s, 17.5f * s), strokeWidth = stroke.width)
}

private fun DrawScope.drawOwl(s: Float, tint: Color, stroke: Stroke) {
    val body = Path().apply {
        moveTo(6.5f * s, 4.8f * s)
        lineTo(9.2f * s, 7.2f * s)
        lineTo(14.8f * s, 7.2f * s)
        lineTo(17.5f * s, 4.8f * s)
        lineTo(17.8f * s, 10f * s)
        cubicTo(19f * s, 14.5f * s, 17.2f * s, 19.5f * s, 12f * s, 20f * s)
        cubicTo(6.8f * s, 19.5f * s, 5f * s, 14.5f * s, 6.2f * s, 10f * s)
        close()
    }
    drawPath(body, tint, style = stroke)
    drawCircle(tint, radius = 2.2f * s, center = Offset(9.5f * s, 11.2f * s), style = stroke)
    drawCircle(tint, radius = 2.2f * s, center = Offset(14.5f * s, 11.2f * s), style = stroke)
    drawCircle(tint, radius = 0.7f * s, center = Offset(9.5f * s, 11.2f * s))
    drawCircle(tint, radius = 0.7f * s, center = Offset(14.5f * s, 11.2f * s))
    val beak = Path().apply {
        moveTo(11.1f * s, 13.2f * s)
        lineTo(12.9f * s, 13.2f * s)
        lineTo(12f * s, 15.2f * s)
        close()
    }
    drawPath(beak, tint, style = stroke)
}

private fun DrawScope.drawWand(s: Float, tint: Color, stroke: Stroke) {
    drawLine(tint, Offset(4.5f * s, 19.5f * s), Offset(17.5f * s, 6.5f * s), strokeWidth = stroke.width * 1.15f, cap = StrokeCap.Round)
    drawLine(tint, Offset(14.2f * s, 9.8f * s), Offset(15.6f * s, 8.4f * s), strokeWidth = stroke.width * 1.5f)
    // Sparkles
    val sparks = listOf(Offset(18.5f * s, 4f * s), Offset(20.5f * s, 8f * s), Offset(13.5f * s, 4.5f * s))
    for (p in sparks) {
        drawLine(tint, Offset(p.x - 1.2f * s, p.y), Offset(p.x + 1.2f * s, p.y), strokeWidth = 1.2f * s)
        drawLine(tint, Offset(p.x, p.y - 1.2f * s), Offset(p.x, p.y + 1.2f * s), strokeWidth = 1.2f * s)
    }
}

private fun DrawScope.drawCompass(s: Float, tint: Color, stroke: Stroke) {
    drawCircle(tint, radius = 8.5f * s, center = Offset(12f * s, 12f * s), style = stroke)
    val needle = Path().apply {
        moveTo(15.5f * s, 8.5f * s)
        lineTo(13.2f * s, 13.2f * s)
        lineTo(8.5f * s, 15.5f * s)
        lineTo(10.8f * s, 10.8f * s)
        close()
    }
    drawPath(needle, tint, style = stroke)
    drawCircle(tint, radius = 0.9f * s, center = Offset(12f * s, 12f * s))
}

private fun DrawScope.drawCrystal(s: Float, tint: Color, stroke: Stroke) {
    drawCircle(tint, radius = 6.5f * s, center = Offset(12f * s, 10.2f * s), style = stroke)
    drawArc(
        color = tint,
        startAngle = 210f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(7.8f * s, 6f * s),
        size = Size(8.4f * s, 8.4f * s),
        style = Stroke(width = 1.1f * s, cap = StrokeCap.Round)
    )
    val base = Path().apply {
        moveTo(7.5f * s, 16.5f * s)
        lineTo(16.5f * s, 16.5f * s)
        lineTo(18f * s, 20f * s)
        lineTo(6f * s, 20f * s)
        close()
    }
    drawPath(base, tint, style = stroke)
}

private fun DrawScope.drawFlask(s: Float, tint: Color, stroke: Stroke) {
    val flask = Path().apply {
        moveTo(9f * s, 4f * s)
        lineTo(15f * s, 4f * s)
        moveTo(10.2f * s, 4f * s)
        lineTo(10.2f * s, 9.2f * s)
        lineTo(5.2f * s, 18.2f * s)
        cubicTo(4.7f * s, 19.2f * s, 5.4f * s, 20.2f * s, 6.6f * s, 20.2f * s)
        lineTo(17.4f * s, 20.2f * s)
        cubicTo(18.6f * s, 20.2f * s, 19.3f * s, 19.2f * s, 18.8f * s, 18.2f * s)
        lineTo(13.8f * s, 9.2f * s)
        lineTo(13.8f * s, 4f * s)
    }
    drawPath(flask, tint, style = stroke)
    drawLine(tint, Offset(7.3f * s, 15.2f * s), Offset(16.7f * s, 15.2f * s), strokeWidth = 1.2f * s)
}

private fun DrawScope.drawGearSun(s: Float, tint: Color, stroke: Stroke) {
    val cx = 12f * s
    val cy = 12f * s
    drawCircle(tint, radius = 5.2f * s, center = Offset(cx, cy), style = stroke)
    drawCircle(tint, radius = 2.2f * s, center = Offset(cx, cy), style = stroke)
    for (i in 0 until 8) {
        val angle = i * Math.PI / 4.0
        val x1 = cx + (5.8f * s * cos(angle)).toFloat()
        val y1 = cy + (5.8f * s * sin(angle)).toFloat()
        val x2 = cx + (8.8f * s * cos(angle)).toFloat()
        val y2 = cy + (8.8f * s * sin(angle)).toFloat()
        drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawCastle(s: Float, tint: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(4f * s, 20f * s)
        lineTo(20f * s, 20f * s)
        moveTo(5.5f * s, 20f * s)
        lineTo(5.5f * s, 11f * s)
        lineTo(7.5f * s, 8.5f * s)
        lineTo(9.5f * s, 11f * s)
        lineTo(9.5f * s, 13f * s)
        lineTo(10.5f * s, 13f * s)
        lineTo(10.5f * s, 7.5f * s)
        lineTo(12f * s, 4.5f * s)
        lineTo(13.5f * s, 7.5f * s)
        lineTo(13.5f * s, 13f * s)
        lineTo(14.5f * s, 13f * s)
        lineTo(14.5f * s, 11f * s)
        lineTo(16.5f * s, 8.5f * s)
        lineTo(18.5f * s, 11f * s)
        lineTo(18.5f * s, 20f * s)
    }
    drawPath(path, tint, style = stroke)
    // Arch door
    val door = Path().apply {
        moveTo(10.3f * s, 20f * s)
        lineTo(10.3f * s, 16.5f * s)
        cubicTo(10.3f * s, 15f * s, 13.7f * s, 15f * s, 13.7f * s, 16.5f * s)
        lineTo(13.7f * s, 20f * s)
    }
    drawPath(door, tint, style = stroke)
}

private fun DrawScope.drawQuill(s: Float, tint: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(5f * s, 19.5f * s)
        lineTo(19.5f * s, 4.5f * s)
        cubicTo(18.5f * s, 10.5f * s, 15.5f * s, 14f * s, 9.5f * s, 15f * s)
        lineTo(5f * s, 19.5f * s)
    }
    drawPath(path, tint, style = stroke)
    drawLine(tint, Offset(4f * s, 20f * s), Offset(13f * s, 20f * s), strokeWidth = 1.2f * s)
}

private fun DrawScope.drawLantern(s: Float, tint: Color, stroke: Stroke) {
    drawCircle(tint, radius = 1.5f * s, center = Offset(12f * s, 4.5f * s), style = stroke)
    val body = Path().apply {
        moveTo(8f * s, 7.5f * s)
        lineTo(16f * s, 7.5f * s)
        lineTo(17.2f * s, 10f * s)
        lineTo(6.8f * s, 10f * s)
        close()
        moveTo(8f * s, 10f * s)
        lineTo(8f * s, 18.5f * s)
        lineTo(16f * s, 18.5f * s)
        lineTo(16f * s, 10f * s)
    }
    drawPath(body, tint, style = stroke)
    drawLine(tint, Offset(6.5f * s, 20f * s), Offset(17.5f * s, 20f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(12f * s, 12.5f * s), Offset(12f * s, 16f * s), strokeWidth = 1.4f * s)
}

private fun DrawScope.drawFolder(s: Float, tint: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(4f * s, 6.5f * s)
        lineTo(9.5f * s, 6.5f * s)
        lineTo(11.5f * s, 8.8f * s)
        lineTo(20f * s, 8.8f * s)
        lineTo(20f * s, 18.5f * s)
        lineTo(4f * s, 18.5f * s)
        close()
    }
    drawPath(path, tint, style = stroke)
    drawLine(tint, Offset(7.5f * s, 13.5f * s), Offset(16.5f * s, 13.5f * s), strokeWidth = 1.2f * s)
}

private fun DrawScope.drawGlasses(s: Float, tint: Color, stroke: Stroke) {
    drawCircle(tint, radius = 3.8f * s, center = Offset(7.6f * s, 13.2f * s), style = stroke)
    drawCircle(tint, radius = 3.8f * s, center = Offset(16.4f * s, 13.2f * s), style = stroke)
    drawLine(tint, Offset(11.4f * s, 13f * s), Offset(12.6f * s, 13f * s), strokeWidth = stroke.width)
    drawLine(tint, Offset(4f * s, 12f * s), Offset(6.2f * s, 7.5f * s), strokeWidth = 1.3f * s)
    drawLine(tint, Offset(20f * s, 12f * s), Offset(17.8f * s, 7.5f * s), strokeWidth = 1.3f * s)
}

private fun DrawScope.drawLightning(s: Float, tint: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(13.5f * s, 3.5f * s)
        lineTo(6.5f * s, 13f * s)
        lineTo(11.5f * s, 13f * s)
        lineTo(10.5f * s, 20.5f * s)
        lineTo(17.5f * s, 11f * s)
        lineTo(12.5f * s, 11f * s)
        close()
    }
    drawPath(path, tint, style = stroke)
}

private fun DrawScope.drawBookmark(s: Float, tint: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(6.5f * s, 4f * s)
        lineTo(17.5f * s, 4f * s)
        lineTo(17.5f * s, 20f * s)
        lineTo(12f * s, 16f * s)
        lineTo(6.5f * s, 20f * s)
        close()
    }
    drawPath(path, tint, style = stroke)
    drawLine(tint, Offset(9.5f * s, 9.5f * s), Offset(14.5f * s, 9.5f * s), strokeWidth = 1.3f * s)
}

private fun DrawScope.drawMail(s: Float, tint: Color, stroke: Stroke) {
    drawRoundRect(
        color = tint,
        topLeft = Offset(4f * s, 6f * s),
        size = Size(16f * s, 12f * s),
        cornerRadius = CornerRadius(1.2f * s, 1.2f * s),
        style = stroke
    )
    val flap = Path().apply {
        moveTo(4.3f * s, 6.5f * s)
        lineTo(12f * s, 12.6f * s)
        lineTo(19.7f * s, 6.5f * s)
    }
    drawPath(flap, tint, style = stroke)
    drawCircle(tint, radius = 1.5f * s, center = Offset(12f * s, 12.6f * s))
}
