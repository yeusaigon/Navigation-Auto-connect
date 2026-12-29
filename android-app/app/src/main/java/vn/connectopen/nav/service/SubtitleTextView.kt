package vn.connectopen.nav.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import androidx.appcompat.widget.AppCompatTextView

/**
 * Movie-subtitle style TextView rendering a crisp black outline and drop shadow
 * around any foreground text color so time, weekday/date, road, and holiday text
 * remain razor-sharp over both bright daylight Maps and dark night cockpit screens.
 */
class SubtitleTextView(context: Context) : AppCompatTextView(context) {

    private val outlineColor = 0xEB000000.toInt()
    private val shadowColor = 0xD9000000.toInt()
    private var outlineStrokePx = 2.6f * resources.displayMetrics.density
    private var drawingOutline = false

    init {
        val d = resources.displayMetrics.density
        setShadowLayer(2.0f * d, 0f, 1.2f * d, shadowColor)
    }

    fun setOutlineWidthDp(dp: Float) {
        outlineStrokePx = dp * resources.displayMetrics.density
        invalidate()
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
