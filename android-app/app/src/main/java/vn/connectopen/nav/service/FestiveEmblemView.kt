package vn.connectopen.nav.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import vn.connectopen.nav.data.HolidayEmblem
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom crisp vector emblem renderer for Vietnamese & World holidays (Hoa Mai, Hoa Dao,
 * VN Flag, Mid-Autumn Moon, Pine Tree, Snowflake, Rose, New Year Spark) and live GPS dot.
 */
class FestiveEmblemView(context: Context) : View(context) {

    var emblem: HolidayEmblem = HolidayEmblem.NONE
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var showGpsDot: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xEB000000.toInt()
    }
    private val path = Path()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        val d = resources.displayMetrics.density
        outlinePaint.setShadowLayer(1.8f * d, 0f, 1.0f * d, 0xE6000000.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val d = resources.displayMetrics.density

        if (showGpsDot) {
            val r = 2.8f * d
            canvas.drawCircle(cx, cy, r + 1.0f * d, outlinePaint)
            fillPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(cx, cy, r, fillPaint)
            return
        }

        val r = minOf(width, height) * 0.44f
        when (emblem) {
            HolidayEmblem.NONE -> Unit
            HolidayEmblem.MAI_BLOSSOM -> drawBlossom(canvas, cx, cy, r, 0xFFFACC15.toInt(), 0xFFDC2626.toInt(), 0xFFFEF08A.toInt())
            HolidayEmblem.DAO_BLOSSOM -> drawBlossom(canvas, cx, cy, r, 0xFFF9A8D4.toInt(), 0xFFBE185D.toInt(), 0xFFFDE047.toInt())
            HolidayEmblem.VN_FLAG -> drawVnFlag(canvas, cx, cy, r)
            HolidayEmblem.MID_AUTUMN_MOON -> drawMoon(canvas, cx, cy, r)
            HolidayEmblem.PINE_TREE -> drawPine(canvas, cx, cy, r, d)
            HolidayEmblem.SNOWFLAKE -> drawSnowflake(canvas, cx, cy, r, d)
            HolidayEmblem.ROSE_BLOSSOM -> drawRose(canvas, cx, cy, r, d)
            HolidayEmblem.NEW_YEAR_SPARK -> drawSpark(canvas, cx, cy, r)
        }
    }

    private fun drawBlossom(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        petalColor: Int,
        centerColor: Int,
        stamenColor: Int
    ) {
        val orbit = r * 0.54f
        val petalR = r * 0.36f
        for (pass in 0..1) {
            val paint = if (pass == 0) outlinePaint else fillPaint.apply { color = petalColor }
            val extra = if (pass == 0) r * 0.10f else 0f
            for (i in 0 until 5) {
                val angle = Math.toRadians(-90.0 + i * 72.0)
                val px = cx + (orbit * cos(angle)).toFloat()
                val py = cy + (orbit * sin(angle)).toFloat()
                canvas.drawCircle(px, py, petalR + extra, paint)
            }
        }
        fillPaint.color = centerColor
        canvas.drawCircle(cx, cy, r * 0.25f, fillPaint)
        fillPaint.color = stamenColor
        canvas.drawCircle(cx, cy, r * 0.11f, fillPaint)
    }

    private fun drawVnFlag(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val halfW = r * 1.15f
        val halfH = r * 0.78f
        val cr = r * 0.18f
        canvas.drawRoundRect(cx - halfW - r * 0.08f, cy - halfH - r * 0.08f, cx + halfW + r * 0.08f, cy + halfH + r * 0.08f, cr, cr, outlinePaint)
        fillPaint.color = 0xFFDA251D.toInt()
        canvas.drawRoundRect(cx - halfW, cy - halfH, cx + halfW, cy + halfH, cr, cr, fillPaint)
        drawStarPath(cx, cy, r * 0.50f, r * 0.20f)
        fillPaint.color = 0xFFFFFF00.toInt()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawMoon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.drawCircle(cx, cy, r * 0.88f, outlinePaint)
        fillPaint.color = 0xFFFDE047.toInt()
        canvas.drawCircle(cx, cy, r * 0.78f, fillPaint)
        fillPaint.color = 0xFFF59E0B.toInt()
        canvas.drawCircle(cx - r * 0.25f, cy - r * 0.18f, r * 0.14f, fillPaint)
        canvas.drawCircle(cx + r * 0.22f, cy + r * 0.22f, r * 0.18f, fillPaint)
    }

    private fun drawPine(canvas: Canvas, cx: Float, cy: Float, r: Float, d: Float) {
        path.reset()
        path.moveTo(cx, cy - r * 0.86f)
        path.lineTo(cx - r * 0.74f, cy - r * 0.04f)
        path.lineTo(cx - r * 0.34f, cy - r * 0.04f)
        path.lineTo(cx - r * 0.88f, cy + r * 0.58f)
        path.lineTo(cx + r * 0.88f, cy + r * 0.58f)
        path.lineTo(cx + r * 0.34f, cy - r * 0.04f)
        path.lineTo(cx + r * 0.74f, cy - r * 0.04f)
        path.close()
        strokePaint.color = 0xEB000000.toInt()
        strokePaint.strokeWidth = 2.0f * d
        canvas.drawPath(path, strokePaint)
        fillPaint.color = 0xFF22C55E.toInt()
        canvas.drawPath(path, fillPaint)
        fillPaint.color = 0xFF92400E.toInt()
        canvas.drawRect(cx - r * 0.14f, cy + r * 0.58f, cx + r * 0.14f, cy + r * 0.90f, fillPaint)
        fillPaint.color = 0xFFFACC15.toInt()
        canvas.drawCircle(cx, cy - r * 0.86f, r * 0.18f, fillPaint)
    }

    private fun drawSnowflake(canvas: Canvas, cx: Float, cy: Float, r: Float, d: Float) {
        for (pass in 0..1) {
            strokePaint.color = if (pass == 0) 0xEB000000.toInt() else 0xFF7DD3FC.toInt()
            strokePaint.strokeWidth = if (pass == 0) 2.6f * d else 1.5f * d
            for (i in 0 until 3) {
                val angle = Math.toRadians(i * 60.0)
                val dx = (r * 0.82f * cos(angle)).toFloat()
                val dy = (r * 0.82f * sin(angle)).toFloat()
                canvas.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, strokePaint)
            }
        }
    }

    private fun drawRose(canvas: Canvas, cx: Float, cy: Float, r: Float, d: Float) {
        strokePaint.color = 0xEB000000.toInt()
        strokePaint.strokeWidth = 2.8f * d
        canvas.drawLine(cx, cy + r * 0.25f, cx, cy + r * 0.88f, strokePaint)
        strokePaint.color = 0xFF4ADE80.toInt()
        strokePaint.strokeWidth = 1.6f * d
        canvas.drawLine(cx, cy + r * 0.25f, cx, cy + r * 0.88f, strokePaint)

        canvas.drawCircle(cx, cy - r * 0.16f, r * 0.56f, outlinePaint)
        fillPaint.color = 0xFFFB7185.toInt()
        canvas.drawCircle(cx, cy - r * 0.16f, r * 0.46f, fillPaint)
        fillPaint.color = 0xFFFFE4E6.toInt()
        canvas.drawCircle(cx, cy - r * 0.20f, r * 0.16f, fillPaint)
    }

    private fun drawSpark(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        drawStarPath(cx, cy, r * 0.90f, r * 0.30f, points = 4)
        canvas.drawPath(path, outlinePaint)
        drawStarPath(cx, cy, r * 0.82f, r * 0.24f, points = 4)
        fillPaint.color = 0xFFFDE047.toInt()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int = 5) {
        path.reset()
        val total = points * 2
        for (i in 0 until total) {
            val radius = if (i % 2 == 0) outerR else innerR
            val angle = Math.toRadians(-90.0 + i * (360.0 / total))
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }
}
