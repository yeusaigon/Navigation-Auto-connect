package vn.connectopen.nav.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import androidx.appcompat.widget.AppCompatTextView
import kotlin.math.ceil

/**
 * Movie-subtitle style TextView rendering a crisp black outline and drop shadow
 * around any foreground text color. Automatically reserves internal padding matching
 * the stroke width + shadow offset so digits, edges, and Vietnamese diacritics never clip.
 */
class SubtitleTextView(context: Context) : AppCompatTextView(context) {

    private val outlineColor = 0xEB000000.toInt()
    private val shadowColor = 0xD9000000.toInt()
    private var outlineStrokePx = 2.6f * resources.displayMetrics.density
    private var drawingOutline = false

    init {
        val d = resources.displayMetrics.density
        setShadowLayer(2.0f * d, 0f, 1.2f * d, shadowColor)
        applyOutlinePadding()
    }

    fun setOutlineWidthDp(dp: Float) {
        outlineStrokePx = dp * resources.displayMetrics.density
        applyOutlinePadding()
        requestLayout()
        invalidate()
    }

    private fun applyOutlinePadding() {
        val d = resources.displayMetrics.density
        // Half stroke extends outward on every side, plus shadow blur/offset safety margin
        val padH = ceil(outlineStrokePx * 0.65f + 2.0f * d).toInt()
        val padTop = ceil(outlineStrokePx * 0.55f + 1.5f * d).toInt()
        val padBottom = ceil(outlineStrokePx * 0.65f + 2.5f * d).toInt()
        setPadding(padH, padTop, padH, padBottom)
    }

    override fun invalidate() {
        if (!drawingOutline) super.invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (drawingOutline) {
            super.onDraw(canvas)
            return
        }
        val fillColor = currentTextColor
        val oldStyle = paint.style
        val oldWidth = paint.strokeWidth
        val oldJoin = paint.strokeJoin

        drawingOutline = true
        try {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = outlineStrokePx
            paint.strokeJoin = Paint.Join.ROUND
            setTextColor(outlineColor)
            super.onDraw(canvas)

            paint.style = Paint.Style.FILL
            paint.strokeWidth = oldWidth
            paint.strokeJoin = oldJoin
            setTextColor(fillColor)
            super.onDraw(canvas)
        } finally {
            paint.style = oldStyle
            paint.strokeWidth = oldWidth
            paint.strokeJoin = oldJoin
            drawingOutline = false
        }
    }
}
