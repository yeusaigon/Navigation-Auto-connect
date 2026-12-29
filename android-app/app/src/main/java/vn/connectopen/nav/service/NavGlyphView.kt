package vn.connectopen.nav.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import vn.connectopen.nav.data.NavAction
import vn.connectopen.nav.data.NavIconPack
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom vector navigation glyph view supporting 4 automotive-grade icon packs
 * (Automotive Pro, Apple Filled, Cyber HUD, Steering Keycaps) with vibrant key colors
 * and crisp movie-subtitle black outlines matching the Time/Date cluster.
 */
class NavGlyphView(context: Context) : View(context) {

    enum class Glyph {
        ALL_APPS_GRID,
        BACK_TRIANGLE,
        HOME_CIRCLE,
        RECENTS_SQUARE,
        SPLIT_SCREEN,
        COLLAPSE,
        EXPAND,
        SLIM_BAR_HORIZONTAL,
        SLIM_BAR_VERTICAL
    }

    var glyph: Glyph = Glyph.BACK_TRIANGLE
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var iconPack: NavIconPack = NavIconPack.AUTOMOTIVE_PRO
        set(value) {
            if (field != value) {
                field = value
                updatePaints()
                invalidate()
            }
        }

    var iconColor: Int = 0xFFF8FAFC.toInt()
        set(value) {
            if (field != value) {
                field = value
                updatePaints()
                invalidate()
            }
        }

    var enableDropShadow: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                updatePaints()
                invalidate()
            }
        }

    var glyphSizePx: Float = 20f * resources.displayMetrics.density
        set(value) {
            if (field != value) {
                field = value
                updatePaints()
                invalidate()
            }
        }

    private val subtitleOutlineStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val subtitleOutlineFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val keycapFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val keycapBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val path = Path()
    private val rect = RectF()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        updatePaints()
    }

    private fun updatePaints() {
        val density = resources.displayMetrics.density
        val effectiveSize = if (iconPack == NavIconPack.STEERING_KEYCAPS && isPrimaryNavGlyph()) {
            glyphSizePx * 0.68f
        } else {
            glyphSizePx
        }
        val baseStroke = (effectiveSize * 0.125f).coerceAtLeast(2.0f * density)

        strokePaint.color = iconColor
        strokePaint.strokeWidth = baseStroke
        strokePaint.clearShadowLayer()
        fillPaint.color = iconColor
        fillPaint.clearShadowLayer()

        subtitleOutlineStrokePaint.color = 0xEB000000.toInt()
        subtitleOutlineStrokePaint.strokeWidth = baseStroke + 2.3f * density
        subtitleOutlineFillPaint.color = 0xEB000000.toInt()

        keycapFillPaint.color = 0xD40C0F16.toInt()
        keycapBorderPaint.color = iconColor
        keycapBorderPaint.strokeWidth = 1.4f * density

        if (enableDropShadow) {
            subtitleOutlineStrokePaint.setShadowLayer(2.2f * density, 0f, 1.2f * density, 0xE6000000.toInt())
            subtitleOutlineFillPaint.setShadowLayer(2.2f * density, 0f, 1.2f * density, 0xE6000000.toInt())
            keycapFillPaint.setShadowLayer(2.5f * density, 0f, 1.2f * density, 0xE6000000.toInt())
        } else {
            subtitleOutlineStrokePaint.clearShadowLayer()
            subtitleOutlineFillPaint.clearShadowLayer()
            keycapFillPaint.clearShadowLayer()
        }
    }

    private fun isPrimaryNavGlyph(): Boolean = glyph in setOf(
        Glyph.ALL_APPS_GRID,
        Glyph.BACK_TRIANGLE,
        Glyph.HOME_CIRCLE,
        Glyph.SPLIT_SCREEN,
        Glyph.RECENTS_SQUARE
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val density = resources.displayMetrics.density

        if (!isPrimaryNavGlyph()) {
            val s = glyphSizePx.coerceAtMost(minOf(width, height) * 0.80f)
            val half = s / 2f
            if (enableDropShadow) {
                drawUtilityGlyph(canvas, cx, cy, s, half, subtitleOutlineStrokePaint, subtitleOutlineFillPaint, isBackdrop = true)
            }
            drawUtilityGlyph(canvas, cx, cy, s, half, strokePaint, fillPaint, isBackdrop = false)
            return
        }

        if (iconPack == NavIconPack.STEERING_KEYCAPS) {
            val capW = (width * 0.86f).coerceAtMost(glyphSizePx * 1.55f)
            val capH = (height * 0.84f).coerceAtMost(glyphSizePx * 1.32f)
            val corner = 8.5f * density
            rect.set(cx - capW / 2f, cy - capH / 2f, cx + capW / 2f, cy + capH / 2f)
            canvas.drawRoundRect(rect, corner, corner, keycapFillPaint)
            canvas.drawRoundRect(rect, corner, corner, keycapBorderPaint)

            val innerS = minOf(capW, capH) * 0.64f
            drawAutomotivePro(canvas, cx, cy, innerS, innerS / 2f, strokePaint, fillPaint, isBackdrop = false)
            return
        }

        val s = glyphSizePx.coerceAtMost(minOf(width, height) * 0.82f)
        val half = s / 2f
        if (enableDropShadow) {
            drawPackGlyph(canvas, cx, cy, s, half, subtitleOutlineStrokePaint, subtitleOutlineFillPaint, isBackdrop = true)
        }
        drawPackGlyph(canvas, cx, cy, s, half, strokePaint, fillPaint, isBackdrop = false)
    }

    private fun drawPackGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        half: Float,
        sPaint: Paint,
        fPaint: Paint,
        isBackdrop: Boolean
    ) {
        when (iconPack) {
            NavIconPack.AUTOMOTIVE_PRO, NavIconPack.STEERING_KEYCAPS ->
                drawAutomotivePro(canvas, cx, cy, s, half, sPaint, fPaint, isBackdrop)
            NavIconPack.APPLE_FILLED ->
                drawAppleFilled(canvas, cx, cy, s, half, fPaint, isBackdrop)
            NavIconPack.CYBER_HUD ->
                drawCyberHud(canvas, cx, cy, s, half, sPaint, fPaint, isBackdrop)
        }
    }

    private fun drawAutomotivePro(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        half: Float,
        sPaint: Paint,
        fPaint: Paint,
        isBackdrop: Boolean
    ) {
        val d = resources.displayMetrics.density
        val pad = if (isBackdrop) 0.9f * d else 0f
        when (glyph) {
            Glyph.ALL_APPS_GRID -> {
                val cell = s * 0.36f
                val gap = s * 0.12f
                val step = (cell + gap) / 2f
                val cr = cell * 0.30f
                val halfCell = cell / 2f + pad
                canvas.drawRoundRect(cx - step - halfCell, cy - step - halfCell, cx - step + halfCell, cy - step + halfCell, cr, cr, fPaint)
                canvas.drawRoundRect(cx + step - halfCell, cy - step - halfCell, cx + step + halfCell, cy - step + halfCell, cr, cr, fPaint)
                canvas.drawRoundRect(cx - step - halfCell, cy + step - halfCell, cx - step + halfCell, cy + step + halfCell, cr, cr, fPaint)
                canvas.save()
                canvas.rotate(45f, cx + step, cy + step)
                val diamondHalf = cell * 0.42f + pad
                canvas.drawRoundRect(cx + step - diamondHalf, cy + step - diamondHalf, cx + step + diamondHalf, cy + step + diamondHalf, cr, cr, fPaint)
                canvas.restore()
            }
            Glyph.BACK_TRIANGLE -> {
                val left = cx - half * 0.68f
                val mid = cx + half * 0.10f
                path.reset()
                path.moveTo(mid, cy - half * 0.72f)
                path.lineTo(left, cy)
                path.lineTo(mid, cy + half * 0.72f)
                canvas.drawPath(path, sPaint)

                path.reset()
                path.moveTo(cx + half * 0.74f, cy - half * 0.48f)
                path.lineTo(cx + half * 0.22f, cy)
                path.lineTo(cx + half * 0.74f, cy + half * 0.48f)
                val prevAlpha = sPaint.alpha
                if (!isBackdrop) sPaint.alpha = (prevAlpha * 0.78f).toInt()
                canvas.drawPath(path, sPaint)
                sPaint.alpha = prevAlpha
            }
            Glyph.HOME_CIRCLE -> {
                val r = half * 0.82f
                canvas.drawCircle(cx, cy, r, sPaint)
                val hubR = r * 0.26f + pad
                canvas.drawCircle(cx, cy, hubR, fPaint)
                canvas.drawLine(cx - r * 0.92f, cy - r * 0.15f, cx - hubR * 0.8f, cy, sPaint)
                canvas.drawLine(cx + r * 0.92f, cy - r * 0.15f, cx + hubR * 0.8f, cy, sPaint)
                canvas.drawLine(cx, cy + hubR * 0.8f, cx, cy + r * 0.92f, sPaint)
            }
            Glyph.SPLIT_SCREEN -> {
                val w = s * 0.36f
                val h = s * 0.76f
                val gap = s * 0.08f
                val cr = s * 0.14f
                val lRect = RectF(cx - gap / 2f - w, cy - h / 2f, cx - gap / 2f, cy + h / 2f)
                val rRect = RectF(cx + gap / 2f, cy - h / 2f, cx + gap / 2f + w, cy + h / 2f)
                if (!isBackdrop) {
                    val tintFill = Paint(fPaint).apply { alpha = 72 }
                    canvas.drawRoundRect(rRect, cr, cr, tintFill)
                }
                canvas.drawRoundRect(lRect, cr, cr, sPaint)
                canvas.drawRoundRect(rRect, cr, cr, sPaint)
            }
            Glyph.RECENTS_SQUARE -> {
                val cardS = s * 0.60f
                val offset = s * 0.14f
                val cr = s * 0.16f
                // Back card peeking top-right
                path.reset()
                path.moveTo(cx - cardS * 0.22f, cy - cardS / 2f - offset)
                path.lineTo(cx + cardS / 2f + offset - cr, cy - cardS / 2f - offset)
                path.quadTo(cx + cardS / 2f + offset, cy - cardS / 2f - offset, cx + cardS / 2f + offset, cy - cardS / 2f - offset + cr)
                path.lineTo(cx + cardS / 2f + offset, cy + cardS * 0.22f)
                val prevAlpha = sPaint.alpha
                if (!isBackdrop) sPaint.alpha = (prevAlpha * 0.75f).toInt()
                canvas.drawPath(path, sPaint)
                sPaint.alpha = prevAlpha

                val front = RectF(cx - cardS / 2f - offset * 0.5f, cy - cardS / 2f + offset * 0.5f, cx + cardS / 2f - offset * 0.5f, cy + cardS / 2f + offset * 0.5f)
                if (!isBackdrop) {
                    val tintFill = Paint(fPaint).apply { alpha = 64 }
                    canvas.drawRoundRect(front, cr, cr, tintFill)
                }
                canvas.drawRoundRect(front, cr, cr, sPaint)
            }
            else -> Unit
        }
    }

    private fun drawAppleFilled(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        half: Float,
        fPaint: Paint,
        isBackdrop: Boolean
    ) {
        val d = resources.displayMetrics.density
        val pad = if (isBackdrop) 1.1f * d else 0f
        when (glyph) {
            Glyph.ALL_APPS_GRID -> {
                val cell = s * 0.36f
                val gap = s * 0.12f
                val step = (cell + gap) / 2f
                val halfC = cell / 2f + pad
                val cr = cell * 0.34f
                for (ry in listOf(-1f, 1f)) {
                    for (rx in listOf(-1f, 1f)) {
                        val bx = cx + rx * step
                        val by = cy + ry * step
                        canvas.drawRoundRect(bx - halfC, by - halfC, bx + halfC, by + halfC, cr, cr, fPaint)
                    }
                }
            }
            Glyph.BACK_TRIANGLE -> {
                val r = half * 0.88f + pad
                path.reset()
                path.moveTo(cx - r * 0.84f, cy)
                path.lineTo(cx + r * 0.66f, cy - r * 0.88f)
                path.lineTo(cx + r * 0.66f, cy + r * 0.88f)
                path.close()
                val eff = android.graphics.CornerPathEffect(s * 0.16f)
                val old = fPaint.pathEffect
                fPaint.pathEffect = eff
                canvas.drawPath(path, fPaint)
                fPaint.pathEffect = old
            }
            Glyph.HOME_CIRCLE -> {
                val w = s * 0.78f + pad * 2f
                val h = s * 0.78f + pad * 2f
                val roofY = cy - h * 0.50f
                val eaveY = cy - h * 0.06f
                val baseY = cy + h * 0.50f
                path.reset()
                path.moveTo(cx, roofY)
                path.lineTo(cx - w * 0.52f, eaveY)
                path.lineTo(cx - w * 0.38f, eaveY)
                path.lineTo(cx - w * 0.38f, baseY)
                path.lineTo(cx + w * 0.38f, baseY)
                path.lineTo(cx + w * 0.38f, eaveY)
                path.lineTo(cx + w * 0.52f, eaveY)
                path.close()
                val old = fPaint.pathEffect
                fPaint.pathEffect = android.graphics.CornerPathEffect(s * 0.08f)
                canvas.drawPath(path, fPaint)
                fPaint.pathEffect = old
                if (!isBackdrop) {
                    val doorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = 0xEB090D16.toInt()
                    }
                    val dw = w * 0.22f
                    canvas.drawRoundRect(cx - dw / 2f, cy + h * 0.08f, cx + dw / 2f, baseY, dw * 0.45f, dw * 0.45f, doorPaint)
                }
            }
            Glyph.SPLIT_SCREEN -> {
                val w = s * 0.36f + pad
                val h = s * 0.78f + pad * 2f
                val gap = s * 0.10f
                val cr = s * 0.15f
                canvas.drawRoundRect(cx - gap / 2f - w, cy - h / 2f, cx - gap / 2f, cy + h / 2f, cr, cr, fPaint)
                canvas.drawRoundRect(cx + gap / 2f, cy - h / 2f, cx + gap / 2f + w, cy + h / 2f, cr, cr, fPaint)
            }
            Glyph.RECENTS_SQUARE -> {
                val box = s * 0.58f + pad
                val off = s * 0.13f
                val cr = s * 0.16f
                val prevAlpha = fPaint.alpha
                if (!isBackdrop) fPaint.alpha = (prevAlpha * 0.52f).toInt()
                canvas.drawRoundRect(cx - box / 2f + off, cy - box / 2f - off, cx + box / 2f + off, cy + box / 2f - off, cr, cr, fPaint)
                fPaint.alpha = prevAlpha
                canvas.drawRoundRect(cx - box / 2f - off, cy - box / 2f + off, cx + box / 2f - off, cy + box / 2f + off, cr, cr, fPaint)
            }
            else -> Unit
        }
    }

    private fun drawCyberHud(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        half: Float,
        sPaint: Paint,
        fPaint: Paint,
        isBackdrop: Boolean
    ) {
        val d = resources.displayMetrics.density
        val pad = if (isBackdrop) 0.9f * d else 0f
        when (glyph) {
            Glyph.ALL_APPS_GRID -> {
                val r = half * 0.86f
                path.reset()
                for (i in 0 until 6) {
                    val ang = Math.toRadians(-90.0 + i * 60.0)
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, sPaint)
                canvas.drawCircle(cx, cy, r * 0.28f + pad, fPaint)
            }
            Glyph.BACK_TRIANGLE -> {
                val tipX = cx - half * 0.72f
                path.reset()
                path.moveTo(cx + half * 0.08f, cy - half * 0.68f)
                path.lineTo(tipX, cy)
                path.lineTo(cx + half * 0.08f, cy + half * 0.68f)
                canvas.drawPath(path, sPaint)
                canvas.drawLine(tipX + half * 0.14f, cy, cx + half * 0.82f, cy, sPaint)
            }
            Glyph.HOME_CIRCLE -> {
                val r = half * 0.82f
                path.reset()
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r * 0.94f, cy - r * 0.20f)
                path.lineTo(cx + r * 0.94f, cy + r * 0.86f)
                path.lineTo(cx - r * 0.94f, cy + r * 0.86f)
                path.lineTo(cx - r * 0.94f, cy - r * 0.20f)
                path.close()
                canvas.drawPath(path, sPaint)
                canvas.drawCircle(cx, cy + r * 0.24f, r * 0.25f + pad, fPaint)
            }
            Glyph.SPLIT_SCREEN -> {
                val w = s * 0.32f
                val h = s * 0.72f
                val gap = s * 0.16f
                canvas.drawRect(cx - gap / 2f - w, cy - h / 2f, cx - gap / 2f, cy + h / 2f, sPaint)
                canvas.drawRect(cx + gap / 2f, cy - h / 2f, cx + gap / 2f + w, cy + h / 2f, sPaint)
                canvas.drawLine(cx, cy - half * 0.92f, cx, cy + half * 0.92f, sPaint)
            }
            Glyph.RECENTS_SQUARE -> {
                val box = s * 0.56f
                val off = s * 0.15f
                path.reset()
                path.moveTo(cx - box / 2f - off, cy - box / 2f + off)
                path.lineTo(cx + box / 2f - off * 0.2f, cy - box / 2f + off)
                path.lineTo(cx + box / 2f - off * 0.2f, cy + box / 2f + off)
                path.lineTo(cx - box / 2f - off, cy + box / 2f + off)
                path.close()
                canvas.drawPath(path, sPaint)

                path.reset()
                path.moveTo(cx - box * 0.18f, cy - box / 2f - off)
                path.lineTo(cx + box / 2f + off, cy - box / 2f - off)
                path.lineTo(cx + box / 2f + off, cy + box * 0.18f)
                canvas.drawPath(path, sPaint)
            }
            else -> Unit
        }
    }

    private fun drawUtilityGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        half: Float,
        sPaint: Paint,
        fPaint: Paint,
        isBackdrop: Boolean
    ) {
        when (glyph) {
            Glyph.COLLAPSE -> {
                val r = half * 0.56f
                path.reset()
                path.moveTo(cx - r, cy - r * 0.35f)
                path.lineTo(cx, cy + r * 0.50f)
                path.lineTo(cx + r, cy - r * 0.35f)
                canvas.drawPath(path, sPaint)
            }
            Glyph.EXPAND -> {
                val extra = if (isBackdrop) 0.9f * resources.displayMetrics.density else 0f
                val dotR = (s * 0.11f).coerceAtLeast(2.0f * resources.displayMetrics.density) + extra
                val gap = s * 0.38f
                canvas.drawCircle(cx - gap, cy, dotR, fPaint)
                canvas.drawCircle(cx, cy, dotR, fPaint)
                canvas.drawCircle(cx + gap, cy, dotR, fPaint)
            }
            Glyph.SLIM_BAR_HORIZONTAL -> {
                val barW = width * 0.56f
                val barH = (4f * resources.displayMetrics.density).coerceAtMost(height * 0.35f)
                canvas.drawRoundRect(
                    cx - barW / 2f,
                    cy - barH / 2f,
                    cx + barW / 2f,
                    cy + barH / 2f,
                    barH / 2f,
                    barH / 2f,
                    fPaint
                )
            }
            Glyph.SLIM_BAR_VERTICAL -> {
                val barH = height * 0.56f
                val barW = (4f * resources.displayMetrics.density).coerceAtMost(width * 0.35f)
                canvas.drawRoundRect(
                    cx - barW / 2f,
                    cy - barH / 2f,
                    cx + barW / 2f,
                    cy + barH / 2f,
                    barW / 2f,
                    barW / 2f,
                    fPaint
                )
            }
            else -> Unit
        }
    }

    companion object {
        fun glyphFor(action: NavAction): Glyph = when (action) {
            NavAction.ALL_APPS -> Glyph.ALL_APPS_GRID
            NavAction.BACK -> Glyph.BACK_TRIANGLE
            NavAction.HOME -> Glyph.HOME_CIRCLE
            NavAction.SPLIT_SCREEN -> Glyph.SPLIT_SCREEN
            NavAction.RECENTS -> Glyph.RECENTS_SQUARE
        }
    }
}
