package com.example.cs_360assignmen_inv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

/**
 * Minimal horizontal bar chart (category -> total value). Hand-drawn with
 * Canvas rather than pulling in a charting library for a single chart; every
 * color routes through the app's existing md_theme_* resources so it follows
 * light/dark theming automatically, same as the rest of the app.
 */
class CategoryValueChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Bar(val label: String, val value: Double)

    private var bars: List<Bar> = emptyList()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.md_theme_primary)
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.md_theme_outline_variant)
    }
    private val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.md_theme_on_surface)
        textSize = 32f
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.md_theme_outline)
        textSize = 30f
        textAlign = Paint.Align.RIGHT
    }

    private val barHeightPx = 32f
    private val rowHeightPx = 52f
    private val labelWidthPx = 260f
    private val valueWidthPx = 110f

    fun setData(data: List<Bar>) {
        bars = data.sortedByDescending { it.value }
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (bars.size * rowHeightPx + 16f).toInt().coerceAtLeast(1)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return

        val maxValue = bars.maxOf { it.value }.coerceAtLeast(0.01)
        val chartLeft = labelWidthPx
        val chartRight = (width - valueWidthPx).coerceAtLeast(chartLeft + 1f)
        val chartWidth = chartRight - chartLeft
        val maxLabelWidth = labelWidthPx - 16f

        bars.forEachIndexed { index, bar ->
            val top = index * rowHeightPx + 8f
            val bottom = top + barHeightPx
            val textY = top + barHeightPx * 0.75f

            canvas.drawRoundRect(RectF(chartLeft, top, chartRight, bottom), 8f, 8f, trackPaint)

            val fillWidth = (chartWidth * (bar.value / maxValue)).toFloat().coerceAtLeast(0f)
            if (fillWidth > 0f) {
                canvas.drawRoundRect(RectF(chartLeft, top, chartLeft + fillWidth, bottom), 8f, 8f, barPaint)
            }

            val label = TextUtils.ellipsize(bar.label, labelPaint, maxLabelWidth, TextUtils.TruncateAt.END).toString()
            canvas.drawText(label, 0f, textY, labelPaint)
            canvas.drawText(String.format("$%,.0f", bar.value), width.toFloat(), textY, valuePaint)
        }
    }
}
