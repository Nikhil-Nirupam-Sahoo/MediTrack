package com.meditrack.app.ui.history

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.meditrack.app.R
import kotlin.math.min

class WeeklyChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class DayBar(val label: String, val taken: Int, val total: Int)

    private var bars: List<DayBar> = emptyList()
    private var progress = 1f

    private val density = resources.displayMetrics.density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_track)
        style = Paint.Style.FILL
    }
    private val takenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_bar)
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.on_surface_variant)
        textAlign = Paint.Align.CENTER
        textSize = sp(10f)
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.on_surface)
        textAlign = Paint.Align.CENTER
        textSize = sp(9f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun setBars(newBars: List<DayBar>) {
        bars = newBars
        progress = 0f
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 450
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
        }.start()
        invalidate()
    }

    private fun sp(value: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics
    )

    private fun dp(value: Float): Float = value * density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return

        val bottomPad = dp(28f)
        val topPad = dp(20f)
        val chartBottom = height - bottomPad
        val chartTop = topPad
        val chartHeight = (chartBottom - chartTop).coerceAtLeast(dp(24f))
        val slot = width.toFloat() / bars.size
        val barWidth = min(dp(28f), slot * 0.46f)
        val maxTotal = bars.maxOf { it.total }.coerceAtLeast(1)
        val radius = barWidth / 2f

        bars.forEachIndexed { index, bar ->
            val centerX = slot * index + slot / 2f
            val totalHeight = if (bar.total == 0) dp(5f) else chartHeight * bar.total / maxTotal
            val takenHeight = if (bar.taken == 0 || bar.total == 0) 0f
            else chartHeight * bar.taken / maxTotal

            val trackRect = RectF(
                centerX - barWidth / 2f,
                chartBottom - totalHeight * progress,
                centerX + barWidth / 2f,
                chartBottom
            )
            canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

            if (takenHeight > 0f) {
                val takenRect = RectF(
                    centerX - barWidth / 2f,
                    chartBottom - takenHeight * progress,
                    centerX + barWidth / 2f,
                    chartBottom
                )
                canvas.drawRoundRect(takenRect, radius, radius, takenPaint)
            }

            if (bar.total > 0) {
                val value = "${bar.taken}/${bar.total}"
                canvas.drawText(
                    value,
                    centerX,
                    chartBottom - totalHeight - dp(5f),
                    valuePaint
                )
            }

            canvas.drawText(
                bar.label,
                centerX,
                chartBottom + dp(16f),
                labelPaint
            )
        }
    }
}
