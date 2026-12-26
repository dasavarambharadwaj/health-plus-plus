package io.github.dasavarambharadwaj.healthplusplus.widgets

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Off-screen high-DPI `Canvas -> Bitmap` renderer for all 7 configurable Glance widgets.
 * Produces vibrant, size-adaptive Material 3 Expressive cards matching the app's visual language:
 * - Category-tinted rounded cards (Teal / Amber / Purple / Rose / Blue)
 * - Custom vector icon badge per metric
 * - Goal progress bars filling out (`target vs achieved`) for Steps, Distance, Burn, Intensity, Floors
 * - Radial ring arc gauges for `Readiness` and `Sleep score`
 * - 7-bar segmented strain meter for `Cardio load`
 * - Sleep stage proportion ribbon for `Sleep`
 * - Pulse wave bars for `Heart Rate`, `Resting HR`, and `HRV`
 * - Automatically adapts to Light, Dark, and AMOLED modes!
 */
object WidgetBitmapRenderer {

    private data class AccentPalette(
        val accent: Int,
        val accentEnd: Int,
        val cardBgDark: Int,
        val cardBgLight: Int,
        val trackDark: Int,
        val trackLight: Int,
    )

    private fun paletteFor(family: WidgetAccentFamily): AccentPalette = when (family) {
        WidgetAccentFamily.TEAL -> AccentPalette(
            accent = Color.parseColor("#2DD4BF"),
            accentEnd = Color.parseColor("#0D9488"),
            cardBgDark = Color.parseColor("#112625"),
            cardBgLight = Color.parseColor("#DFF6F2"),
            trackDark = Color.parseColor("#214744"),
            trackLight = Color.parseColor("#B8EAE1"),
        )
        WidgetAccentFamily.AMBER -> AccentPalette(
            accent = Color.parseColor("#FBBF24"),
            accentEnd = Color.parseColor("#EA580C"),
            cardBgDark = Color.parseColor("#2B2112"),
            cardBgLight = Color.parseColor("#FEF2D8"),
            trackDark = Color.parseColor("#4D391A"),
            trackLight = Color.parseColor("#FADAA0"),
        )
        WidgetAccentFamily.PURPLE -> AccentPalette(
            accent = Color.parseColor("#C4B5FD"),
            accentEnd = Color.parseColor("#7C3AED"),
            cardBgDark = Color.parseColor("#201A36"),
            cardBgLight = Color.parseColor("#F0EBFF"),
            trackDark = Color.parseColor("#382D5E"),
            trackLight = Color.parseColor("#D8CDFA"),
        )
        WidgetAccentFamily.ROSE -> AccentPalette(
            accent = Color.parseColor("#FB7185"),
            accentEnd = Color.parseColor("#E11D48"),
            cardBgDark = Color.parseColor("#2E1720"),
            cardBgLight = Color.parseColor("#FFE8ED"),
            trackDark = Color.parseColor("#542736"),
            trackLight = Color.parseColor("#FAC7D2"),
        )
        WidgetAccentFamily.BLUE -> AccentPalette(
            accent = Color.parseColor("#38BDF8"),
            accentEnd = Color.parseColor("#2563EB"),
            cardBgDark = Color.parseColor("#122436"),
            cardBgLight = Color.parseColor("#E3F3FF"),
            trackDark = Color.parseColor("#203F5E"),
            trackLight = Color.parseColor("#BFE0FA"),
        )
    }

    fun renderWidgetBitmap(
        context: Context,
        tiles: List<WidgetMetricTile>,
        widthDp: Float,
        heightDp: Float,
        columns: Int,
        isAmoled: Boolean = false,
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 3.0f)
        val safeW = widthDp.coerceAtLeast(110f)
        val safeH = heightDp.coerceAtLeast(56f)
        val pxW = (safeW * density).roundToInt().coerceIn(220, 1200)
        val pxH = (safeH * density).roundToInt().coerceIn(120, 1600)

        val isDark = isAmoled ||
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val bitmap = Bitmap.createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Outer rounded container background
        val outerBg = when {
            isAmoled -> Color.parseColor("#050505")
            isDark -> Color.parseColor("#13151A")
            else -> Color.parseColor("#F8F6F2")
        }
        val inkPrimary = if (isDark) Color.parseColor("#F4F5F7") else Color.parseColor("#1A1D21")
        val inkSecondary = if (isDark) Color.parseColor("#AEB6C2") else Color.parseColor("#5B6470")

        val outerRadius = 24f * density
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outerBg }
        canvas.drawRoundRect(RectF(0f, 0f, pxW.toFloat(), pxH.toFloat()), outerRadius, outerRadius, bgPaint)

        // Subtle outer border for depth over colorful wallpapers
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
            color = if (isDark) Color.argb(40, 255, 255, 255) else Color.argb(24, 0, 0, 0)
        }
        val inset = borderPaint.strokeWidth / 2f
        canvas.drawRoundRect(
            RectF(inset, inset, pxW - inset, pxH - inset),
            outerRadius,
            outerRadius,
            borderPaint,
        )

        val pad = 9f * density
        val gap = 7f * density
        val headerH = if (tiles.size <= 1) 0f else 18f * density

        if (tiles.size > 1) {
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkSecondary
                textSize = 9.5f * density
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
            }
            canvas.drawText("HEALTH ++", pad + 3f * density, pad + 10.5f * density, headerPaint)
        }

        val gridTop = pad + headerH
        val gridH = (pxH - gridTop - pad).coerceAtLeast(40f)
        val gridW = (pxW - pad * 2f).coerceAtLeast(80f)

        val safeCols = columns.coerceAtLeast(1)
        val rows = ((tiles.size + safeCols - 1) / safeCols).coerceAtLeast(1)
        val cellW = (gridW - gap * (safeCols - 1)) / safeCols
        val cellH = (gridH - gap * (rows - 1)) / rows

        tiles.forEachIndexed { index, tile ->
            val r = index / safeCols
            val c = index % safeCols
            val left = pad + c * (cellW + gap)
            val top = gridTop + r * (cellH + gap)
            val rect = RectF(left, top, left + cellW, top + cellH)
            drawMetricCard(
                canvas = canvas,
                rect = rect,
                tile = tile,
                isDark = isDark,
                inkPrimary = inkPrimary,
                inkSecondary = inkSecondary,
                density = density,
            )
        }

        return bitmap
    }

    private fun drawMetricCard(
        canvas: Canvas,
        rect: RectF,
        tile: WidgetMetricTile,
        isDark: Boolean,
        inkPrimary: Int,
        inkSecondary: Int,
        density: Float,
    ) {
        val pal = paletteFor(tile.accentFamily)
        val cardRadius = min(18f * density, min(rect.width(), rect.height()) * 0.28f)
        val cardBg = if (isDark) pal.cardBgDark else pal.cardBgLight
        val trackColor = if (isDark) pal.trackDark else pal.trackLight

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
        canvas.drawRoundRect(rect, cardRadius, cardRadius, cardPaint)

        // Subtle colored top/edge highlight
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.9f * density
            color = Color.argb(if (isDark) 52 else 36, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
        }
        canvas.drawRoundRect(rect, cardRadius, cardRadius, cardBorder)

        val innerPad = min(10f * density, min(rect.width(), rect.height()) * 0.12f)
        val compact = rect.height() < 78f * density || rect.width() < 110f * density
        val contentLeft = rect.left + innerPad
        val contentRight = rect.right - innerPad
        val contentTop = rect.top + innerPad
        val contentBottom = rect.bottom - innerPad

        // Icon badge
        val badgeSize = if (compact) 18f * density else 24f * density
        val badgeCx = contentLeft + badgeSize / 2f
        val badgeCy = contentTop + badgeSize / 2f
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(if (isDark) 55 else 45, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
        }
        canvas.drawCircle(badgeCx, badgeCy, badgeSize / 2f, badgePaint)
        drawGlyph(canvas, badgeCx, badgeCy, badgeSize * 0.56f, tile.accentFamily, pal.accent, density)

        // Metric label next to icon badge
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = if (compact) 9.5f * density else 11f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelMaxW = (contentRight - (contentLeft + badgeSize + 6f * density)).coerceAtLeast(24f)
        val labelText = ellipsize(tile.label, labelPaint, labelMaxW)
        canvas.drawText(
            labelText,
            contentLeft + badgeSize + 6f * density,
            badgeCy + labelPaint.textSize * 0.35f,
            labelPaint,
        )

        // Visual-specific right-hand / bottom rendering
        if (tile.visualStyle == WidgetVisualStyle.SCORE_RING && rect.height() >= 68f * density) {
            val ringRadius = min(rect.height() * 0.25f, rect.width() * 0.16f).coerceIn(13f * density, 26f * density)
            val cx = contentRight - ringRadius - 2f * density
            val cy = contentBottom - ringRadius - 2f * density
            val strokeW = (ringRadius * 0.26f).coerceIn(3f * density, 6.5f * density)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW
                color = trackColor
            }
            val arcRect = RectF(cx - ringRadius, cy - ringRadius, cx + ringRadius, cy + ringRadius)
            canvas.drawOval(arcRect, trackPaint)
            val frac = (tile.progressFraction ?: 0f).coerceIn(0f, 1f)
            if (frac > 0f) {
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokeW
                    strokeCap = Paint.Cap.ROUND
                    shader = LinearGradient(arcRect.left, arcRect.top, arcRect.right, arcRect.bottom, pal.accent, pal.accentEnd, Shader.TileMode.CLAMP)
                }
                canvas.drawArc(arcRect, -90f, 360f * frac, false, arcPaint)
            }
            val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.accent
                textSize = (ringRadius * 0.62f).coerceIn(8f * density, 13f * density)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                if (tile.hasData) "${(frac * 100).roundToInt()}" else "—",
                cx,
                cy + pctPaint.textSize * 0.35f,
                pctPaint,
            )

            // Big value on left
            drawValueAndSubtitle(
                canvas = canvas,
                left = contentLeft,
                bottom = contentBottom,
                maxW = (cx - ringRadius - 8f * density - contentLeft).coerceAtLeast(32f),
                tile = tile,
                inkPrimary = inkPrimary,
                accentColor = pal.accent,
                compact = compact,
                density = density,
            )
            return
        }

        // Bottom bar visual area
        val barH = if (compact) 6f * density else 8f * density
        val bottomReserve = when (tile.visualStyle) {
            WidgetVisualStyle.PROGRESS_BAR,
            WidgetVisualStyle.SLEEP_BAR,
            WidgetVisualStyle.STRAIN_BARS,
            WidgetVisualStyle.PULSE_WAVE,
            -> barH + 5f * density
            else -> 0f
        }

        val valueBottom = contentBottom - bottomReserve
        drawValueAndSubtitle(
            canvas = canvas,
            left = contentLeft,
            bottom = valueBottom,
            maxW = (contentRight - contentLeft).coerceAtLeast(32f),
            tile = tile,
            inkPrimary = inkPrimary,
            accentColor = pal.accent,
            compact = compact,
            density = density,
        )

        when (tile.visualStyle) {
            WidgetVisualStyle.PROGRESS_BAR,
            WidgetVisualStyle.SLEEP_BAR,
            -> {
                val barTop = contentBottom - barH
                val barRect = RectF(contentLeft, barTop, contentRight, contentBottom)
                val barTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor }
                canvas.drawRoundRect(barRect, barH / 2f, barH / 2f, barTrack)
                val frac = (tile.progressFraction ?: 0f).coerceIn(0f, 1f)
                if (frac > 0.01f) {
                    val fillW = (barRect.width() * frac).coerceAtLeast(barH)
                    val fillRect = RectF(contentLeft, barTop, (contentLeft + fillW).coerceAtMost(contentRight), contentBottom)
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(fillRect.left, fillRect.top, fillRect.right, fillRect.bottom, pal.accent, pal.accentEnd, Shader.TileMode.CLAMP)
                    }
                    canvas.drawRoundRect(fillRect, barH / 2f, barH / 2f, fillPaint)
                }
            }
            WidgetVisualStyle.STRAIN_BARS -> {
                val count = 7
                val bGap = 3.5f * density
                val bW = ((contentRight - contentLeft) - bGap * (count - 1)) / count
                val activeCount = ((tile.progressFraction ?: 0f) * count).roundToInt().coerceIn(0, count)
                val bTop = contentBottom - barH
                for (i in 0 until count) {
                    val x = contentLeft + i * (bW + bGap)
                    val segRect = RectF(x, bTop, x + bW, contentBottom)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (i < activeCount) pal.accent else trackColor
                    }
                    canvas.drawRoundRect(segRect, barH / 3f, barH / 3f, p)
                }
            }
            WidgetVisualStyle.PULSE_WAVE -> {
                val heights = floatArrayOf(0.38f, 0.72f, 0.48f, 1.0f, 0.56f, 0.85f, 0.42f, 0.68f, 0.35f)
                val bGap = 3f * density
                val bW = ((contentRight - contentLeft) - bGap * (heights.size - 1)) / heights.size
                val maxBarH = barH * 1.15f
                heights.forEachIndexed { i, hFrac ->
                    val x = contentLeft + i * (bW + bGap)
                    val h = (maxBarH * hFrac).coerceAtLeast(3f * density)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (tile.hasData) Color.argb((120 + (hFrac * 135)).toInt().coerceAtMost(255), Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent)) else trackColor
                    }
                    canvas.drawRoundRect(RectF(x, contentBottom - h, x + bW, contentBottom), bW / 2f, bW / 2f, p)
                }
            }
            else -> Unit
        }
    }

    private fun drawValueAndSubtitle(
        canvas: Canvas,
        left: Float,
        bottom: Float,
        maxW: Float,
        tile: WidgetMetricTile,
        inkPrimary: Int,
        accentColor: Int,
        compact: Boolean,
        density: Float,
    ) {
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (tile.hasData) accentColor else Color.argb(140, Color.red(inkPrimary), Color.green(inkPrimary), Color.blue(inkPrimary))
            textSize = if (compact) 8.5f * density else 10f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subText = ellipsize(tile.subtitleText, subPaint, maxW)
        val subY = bottom - 1.5f * density
        canvas.drawText(subText, left, subY, subPaint)

        val valueText = tile.valueText
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = when {
                compact && valueText.length > 7 -> 13.5f * density
                compact -> 16f * density
                valueText.length > 7 -> 16.5f * density
                else -> 20f * density
            }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valueY = subY - subPaint.textSize - 3.5f * density
        canvas.drawText(ellipsize(valueText, valuePaint, maxW), left, valueY, valuePaint)

        if (!tile.unitSuffix.isNullOrBlank()) {
            val valW = valuePaint.measureText(valueText)
            val remaining = maxW - valW - 4f * density
            if (remaining >= 18f * density) {
                val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(175, Color.red(inkPrimary), Color.green(inkPrimary), Color.blue(inkPrimary))
                    textSize = if (compact) 8.5f * density else 10.5f * density
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(ellipsize(tile.unitSuffix, unitPaint, remaining), left + valW + 3f * density, valueY, unitPaint)
            }
        }
    }

    private fun drawGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        family: WidgetAccentFamily,
        color: Int,
        density: Float,
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 1.6f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val r = size * 0.42f
        when (family) {
            WidgetAccentFamily.TEAL -> {
                p.style = Paint.Style.FILL
                canvas.drawOval(RectF(cx - r * 0.8f, cy - r, cx - r * 0.05f, cy + r * 0.35f), p)
                canvas.drawOval(RectF(cx + r * 0.05f, cy - r * 0.3f, cx + r * 0.85f, cy + r), p)
            }
            WidgetAccentFamily.AMBER -> {
                p.style = Paint.Style.FILL
                val bolt = Path().apply {
                    moveTo(cx + r * 0.15f, cy - r)
                    lineTo(cx - r * 0.5f, cy + r * 0.08f)
                    lineTo(cx + r * 0.05f, cy + r * 0.08f)
                    lineTo(cx - r * 0.2f, cy + r)
                    lineTo(cx + r * 0.55f, cy - r * 0.12f)
                    lineTo(cx - r * 0.05f, cy - r * 0.12f)
                    close()
                }
                canvas.drawPath(bolt, p)
            }
            WidgetAccentFamily.PURPLE -> {
                p.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, r * 0.85f, p)
                val cut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.argb(180, 32, 26, 54)
                }
                canvas.drawCircle(cx + r * 0.38f, cy - r * 0.25f, r * 0.72f, cut)
            }
            WidgetAccentFamily.ROSE -> {
                p.style = Paint.Style.STROKE
                val wave = Path().apply {
                    moveTo(cx - r, cy)
                    lineTo(cx - r * 0.42f, cy)
                    lineTo(cx - r * 0.15f, cy - r * 0.75f)
                    lineTo(cx + r * 0.2f, cy + r * 0.75f)
                    lineTo(cx + r * 0.48f, cy)
                    lineTo(cx + r, cy)
                }
                canvas.drawPath(wave, p)
            }
            WidgetAccentFamily.BLUE -> {
                p.style = Paint.Style.STROKE
                canvas.drawCircle(cx, cy, r * 0.8f, p)
                p.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, r * 0.28f, p)
            }
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
