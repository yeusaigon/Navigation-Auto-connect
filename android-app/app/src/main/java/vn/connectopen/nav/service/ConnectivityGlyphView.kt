package vn.connectopen.nav.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/**
 * High-contrast, slightly oversized vector Wi-Fi and Bluetooth shortcut glyph
 * with crisp movie-subtitle black outline matching the Nav Connect cockpit bar.
 */
class ConnectivityGlyphView(context: Context) : View(context) {

    enum class Kind { WIFI, BLUETOOTH }

    var kind: Kind = Kind.WIFI
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var isActive: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                updateColors()
                invalidate()
            }
        }

    var isWarning: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                updateColors()
                invalidate()
            }
        }

    var glyphSizePx: Float = 24f * resources.displayMetrics.density
        set(value) {
            if (field != value) {
                field = value
                updatePaints()
                invalidate()
            }
        }

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val outlineFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val fgStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fgFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val slashOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val slashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val arcRect = RectF()
    private val btPath = Path()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        updatePaints()
    }

    private fun updateColors() {
        val density = resources.displayMetrics.density
        val activeColor = when {
            kind == Kind.WIFI && isActive && !isWarning -> 0xFF34D399.toInt() // Vibrant Emerald Wi-Fi
            kind == Kind.WIFI && isWarning -> 0xFFFBBF24.toInt()              // Amber Wi-Fi (no internet)
            kind == Kind.BLUETOOTH && isActive -> 0xFF38BDF8.toInt()          // Electric Blue Bluetooth
            else -> 0xFFCBD5E1.toInt()                                        // Crisp muted slate (OFF)
        }
        fgStrokePaint.color = activeColor
        fgFillPaint.color = activeColor

        badgeBgPaint.color = when {
            kind == Kind.WIFI && isActive && !isWarning -> 0x66064E3B
            kind == Kind.WIFI && isWarning -> 0x6678350F
            kind == Kind.BLUETOOTH && isActive -> 0x660C4A6E
            else -> 0x551E293B
        }

        slashPaint.color = 0xFFF87171.toInt()
        slashOutlinePaint.color = 0xEB000000.toInt()
        slashOutlinePaint.strokeWidth = 3.8f * density
        slashPaint.strokeWidth = 1.9f * density
    }

    private fun updatePaints() {
        val density = resources.displayMetrics.density
        val stroke = (glyphSizePx * 0.115f).coerceAtLeast(2.1f * density)

        fgStrokePaint.strokeWidth = stroke
        outlinePaint.color = 0xEB000000.toInt()
        outlinePaint.strokeWidth = stroke + 2.4f * density
        outlineFillPaint.color = 0xEB000000.toInt()

        outlinePaint.setShadowLayer(2.2f * density, 0f, 1.1f * density, 0xE6000000.toInt())
        outlineFillPaint.setShadowLayer(2.2f * density, 0f, 1.1f * density, 0xE6000000.toInt())
        updateColors()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = (minOf(width, height) / 2f) - resources.displayMetrics.density * 1.2f
        if (radius > 4f) {
            // Soft tinted pill circle makes touch target unmistakable & pops over maps
            canvas.drawCircle(cx, cy, radius, badgeBgPaint)
        }
        val s = glyphSizePx.coerceAtMost(minOf(width, height) * 0.86f)
        if (kind == Kind.WIFI) {
            drawWifi(canvas, cx, cy, s, outlinePaint, outlineFillPaint, isBackdrop = true)
            drawWifi(canvas, cx, cy, s, fgStrokePaint, fgFillPaint, isBackdrop = false)
            if (!isActive && !isWarning) {
                val d = s * 0.34f
                canvas.drawLine(cx - d, cy + d, cx + d, cy - d, slashOutlinePaint)
                canvas.drawLine(cx - d, cy + d, cx + d, cy - d, slashPaint)
            }
        } else {
            drawBluetooth(canvas, cx, cy, s, outlinePaint, isBackdrop = true)
            drawBluetooth(canvas, cx, cy, s, fgStrokePaint, isBackdrop = false)
            if (!isActive) {
                val d = s * 0.34f
                canvas.drawLine(cx - d, cy + d, cx + d, cy - d, slashOutlinePaint)
                canvas.drawLine(cx - d, cy + d, cx + d, cy - d, slashPaint)
            }
        }
    }

    private fun drawWifi(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        strokeP: Paint,
        fillP: Paint,
        isBackdrop: Boolean
    ) {
        val baseY = cy + s * 0.28f
        val radii = floatArrayOf(s * 0.22f, s * 0.42f, s * 0.62f)
        for (r in radii) {
            arcRect.set(cx - r, baseY - r, cx + r, baseY + r)
            canvas.drawArc(arcRect, -135f, 90f, false, strokeP)
        }
        val dotR = if (isBackdrop) s * 0.135f else s * 0.088f
        canvas.drawCircle(cx, baseY - s * 0.02f, dotR, fillP)
    }

    private fun drawBluetooth(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        paint: Paint,
        @Suppress("UNUSED_PARAMETER") isBackdrop: Boolean
    ) {
        val hh = s * 0.42f
        val hw = s * 0.26f
        btPath.reset()
        // Left-to-right upper & lower diagonals + crisp vertical spine rune
        btPath.moveTo(cx - hw * 0.85f, cy - hh * 0.46f)
        btPath.lineTo(cx + hw, cy + hh * 0.44f)
        btPath.lineTo(cx, cy + hh)
        btPath.lineTo(cx, cy - hh)
        btPath.lineTo(cx + hw, cy - hh * 0.44f)
        btPath.lineTo(cx - hw * 0.85f, cy + hh * 0.46f)
        canvas.drawPath(btPath, paint)
    }
}
