package vn.connectopen.nav.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import vn.connectopen.nav.data.NavAction

/**
 * Crisp geometric vector view drawing navigation bar glyphs with vibrant colors
 * framed by a clean movie-subtitle black outline and drop shadow matching the Time/Date cluster.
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

    private val path = Path()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        updatePaints()
    }

    private fun updatePaints() {
        val density = resources.displayMetrics.density
        val baseStroke = (glyphSizePx * 0.125f).coerceAtLeast(2.3f * density)

        strokePaint.color = iconColor
        strokePaint.strokeWidth = baseStroke
        strokePaint.clearShadowLayer()
        fillPaint.color = iconColor
        fillPaint.clearShadowLayer()

        // Movie-subtitle crisp black outline + subtle drop shadow (no blurry neon fog)
        subtitleOutlineStrokePaint.color = 0xEB000000.toInt()
        subtitleOutlineStrokePaint.strokeWidth = baseStroke + 2.3f * density
        subtitleOutlineFillPaint.color = 0xEB000000.toInt()

        if (enableDropShadow) {
            subtitleOutlineStrokePaint.setShadowLayer(2.2f * density, 0f, 1.2f * density, 0xE6000000.toInt())
            subtitleOutlineFillPaint.setShadowLayer(2.2f * density, 0f, 1.2f * density, 0xE6000000.toInt())
        } else {
            subtitleOutlineStrokePaint.clearShadowLayer()
            subtitleOutlineFillPaint.clearShadowLayer()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val s = glyphSizePx.coerceAtMost(minOf(width, height) * 0.80f)
        val half = s / 2f

        if (enableDropShadow) {
            drawGlyphPass(canvas, cx, cy, s, half, subtitleOutlineStrokePaint, subtitleOutlineFillPaint, isBackdrop = true)
        }
        drawGlyphPass(canvas, cx, cy, s, half, strokePaint, fillPaint, isBackdrop = false)
    }

    private fun drawGlyphPass(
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
            Glyph.ALL_APPS_GRID -> {
                val step = s * 0.34f
                val extra = if (isBackdrop) 1.0f * resources.displayMetrics.density else 0f
                val r = (s * 0.105f).coerceAtLeast(1.9f * resources.displayMetrics.density) + extra
                for (row in -1..1) {
                    for (col in -1..1) {
                        val x = cx + col * step
                        val y = cy + row * step
                        canvas.drawRoundRect(x - r, y - r, x + r, y + r, r * 0.45f, r * 0.45f, fPaint)
                    }
                }
            }

            Glyph.BACK_TRIANGLE -> {
                val r = half * 0.86f
                path.reset()
                path.moveTo(cx - r * 0.90f, cy)
                path.lineTo(cx + r * 0.72f, cy - r * 0.92f)
                path.lineTo(cx + r * 0.72f, cy + r * 0.92f)
                path.close()
                sPaint.pathEffect = CornerPathEffect(s * 0.10f)
                canvas.drawPath(path, sPaint)
                sPaint.pathEffect = null
            }

            Glyph.HOME_CIRCLE -> {
                val radius = half * 0.82f
                canvas.drawCircle(cx, cy, radius, sPaint)
            }

            Glyph.RECENTS_SQUARE -> {
                val r = half * 0.76f
                val corner = s * 0.16f
                canvas.drawRoundRect(cx - r, cy - r, cx + r, cy + r, corner, corner, sPaint)
            }

            Glyph.SPLIT_SCREEN -> {
                val r = half * 0.80f
                val corner = s * 0.14f
                canvas.drawRoundRect(cx - r, cy - r, cx + r, cy + r, corner, corner, sPaint)
                canvas.drawLine(cx, cy - r, cx, cy + r, sPaint)
            }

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
