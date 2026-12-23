package pl.oemunlock.assistant.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import pl.oemunlock.assistant.R

/** Neonowy, obracający się skaner. */
class ScannerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bounds = RectF()
    private var angle = 0f

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 1400
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            angle = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = minOf(width, height) / 2f - 12 * density
        ring(canvas, radius, angle, 250f, context.getColor(R.color.neon_red))
        ring(canvas, radius * 0.72f, -angle * 1.5f, 160f, context.getColor(R.color.neon_pink))
        ring(canvas, radius * 0.44f, angle * 2f, 90f, context.getColor(R.color.neon_cyan))
    }

    private fun ring(canvas: Canvas, radius: Float, start: Float, sweep: Float, color: Int) {
        val cx = width / 2f
        val cy = height / 2f
        bounds.set(cx - radius, cy - radius, cx + radius, cy + radius)
        paint.color = color
        // Poświata: szeroka półprzezroczysta linia pod cienką.
        paint.alpha = 60
        paint.strokeWidth = 12 * density
        canvas.drawArc(bounds, start, sweep, false, paint)
        paint.alpha = 255
        paint.strokeWidth = 3 * density
        canvas.drawArc(bounds, start, sweep, false, paint)
    }
}
