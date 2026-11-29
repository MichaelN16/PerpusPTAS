package com.perkantas.perpusptas_new.view

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.perkantas.perpusptas_new.R

/**
 * Custom animated pill switch for toggling between Light (Sun) and Dark (Moon) mode.
 */
class DarkModeSwitchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var isChecked: Boolean = false
        private set

    var onToggleListener: ((Boolean) -> Unit)? = null

    private var progress: Float = 0f // 0f = light, 1f = dark
    private var iconRotation: Float = 0f
    private var isAnimating: Boolean = false
    private var animator: ValueAnimator? = null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
    }
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(170, 255, 255, 255)
    }

    private val trackRect = RectF()
    private val argbEvaluator = ArgbEvaluator()

    private val sunDrawable: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_sun)
    private val moonDrawable: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_moon)

    // Colors
    private val trackLightColor = Color.parseColor("#40FFFFFF")
    private val trackDarkColor = Color.parseColor("#CC0F172A")
    private val strokeLightColor = Color.parseColor("#66FFFFFF")
    private val strokeDarkColor = Color.parseColor("#6694A3B8")
    private val thumbLightColor = Color.parseColor("#FFFFFFFF")
    private val thumbDarkColor = Color.parseColor("#FF1E293B")

    init {
        isClickable = true
        isFocusable = true
        updateContentDescription()

        setOnClickListener {
            if (!isAnimating) {
                toggle(animate = true)
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = dp(64f).toInt()
        val desiredHeight = dp(34f).toInt()
        setMeasuredDimension(
            resolveSize(desiredWidth, widthMeasureSpec),
            resolveSize(desiredHeight, heightMeasureSpec)
        )
    }

    fun setChecked(checked: Boolean, animate: Boolean = false) {
        if (isChecked == checked && !animate) {
            progress = if (checked) 1f else 0f
            invalidate()
            return
        }
        isChecked = checked
        updateContentDescription()

        animator?.cancel()
        if (!animate) {
            progress = if (checked) 1f else 0f
            iconRotation = 0f
            isAnimating = false
            invalidate()
            return
        }

        val start = progress
        val end = if (checked) 1f else 0f
        isAnimating = true
        animator = ValueAnimator.ofFloat(start, end).apply {
            duration = 180L
            interpolator = FastOutSlowInInterpolator()
            addUpdateListener { anim ->
                val value = (anim.animatedValue as Float).coerceIn(0f, 1f)
                progress = value
                iconRotation = if (checked) value * 360f else (1f - value) * 360f
                invalidate()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    progress = end
                    iconRotation = 0f
                    isAnimating = false
                    invalidate()
                }

                override fun onAnimationCancel(animation: android.animation.Animator) {
                    isAnimating = false
                }
            })
            start()
        }
    }

    private fun toggle(animate: Boolean) {
        setChecked(!isChecked, animate)
        onToggleListener?.invoke(isChecked)
    }

    private fun updateContentDescription() {
        contentDescription = if (isChecked) {
            "Aktifkan mode terang"
        } else {
            "Aktifkan mode gelap"
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        val strokeWidth = dp(1.2f)
        val clampedProgress = progress.coerceIn(0f, 1f)

        // Track
        trackRect.set(strokeWidth, strokeWidth, w - strokeWidth, h - strokeWidth)
        val cornerRadius = trackRect.height() / 2f

        trackPaint.color = argbEvaluator.evaluate(clampedProgress, trackLightColor, trackDarkColor) as Int
        canvas.drawRoundRect(trackRect, cornerRadius, cornerRadius, trackPaint)

        strokePaint.strokeWidth = strokeWidth
        strokePaint.color = argbEvaluator.evaluate(clampedProgress, strokeLightColor, strokeDarkColor) as Int
        canvas.drawRoundRect(trackRect, cornerRadius, cornerRadius, strokePaint)

        // Subtle decorative dots (clouds in light mode on right, stars in dark mode on left)
        if (clampedProgress < 0.85f) {
            val alpha = ((1f - clampedProgress) * 160).toInt().coerceIn(0, 160)
            cloudPaint.alpha = alpha
            canvas.drawCircle(w * 0.72f, h * 0.44f, dp(3.2f), cloudPaint)
            canvas.drawCircle(w * 0.79f, h * 0.52f, dp(2.4f), cloudPaint)
        }
        if (clampedProgress > 0.15f) {
            val alpha = (clampedProgress * 220).toInt().coerceIn(0, 220)
            starPaint.alpha = alpha
            canvas.drawCircle(w * 0.23f, h * 0.34f, dp(1.6f), starPaint)
            canvas.drawCircle(w * 0.35f, h * 0.65f, dp(1.2f), starPaint)
            canvas.drawCircle(w * 0.18f, h * 0.62f, dp(1.0f), starPaint)
        }

        // Thumb
        val padding = dp(3.5f)
        val thumbRadius = (h - padding * 2f) / 2f
        val minCx = padding + thumbRadius
        val maxCx = w - padding - thumbRadius
        val thumbCx = minCx + (maxCx - minCx) * progress
        val thumbCy = h / 2f

        thumbPaint.color = argbEvaluator.evaluate(clampedProgress, thumbLightColor, thumbDarkColor) as Int
        canvas.drawCircle(thumbCx, thumbCy, thumbRadius, thumbPaint)

        // Icon inside thumb with rotation & crossfade
        val iconSize = (thumbRadius * 1.25f).toInt()
        val left = (thumbCx - iconSize / 2f).toInt()
        val top = (thumbCy - iconSize / 2f).toInt()
        val right = left + iconSize
        val bottom = top + iconSize

        canvas.save()
        canvas.rotate(iconRotation, thumbCx, thumbCy)

        if (clampedProgress < 1f) {
            sunDrawable?.let {
                it.alpha = ((1f - clampedProgress) * 255).toInt().coerceIn(0, 255)
                it.setBounds(left, top, right, bottom)
                it.draw(canvas)
            }
        }
        if (clampedProgress > 0f) {
            moonDrawable?.let {
                it.alpha = (clampedProgress * 255).toInt().coerceIn(0, 255)
                it.setBounds(left, top, right, bottom)
                it.draw(canvas)
            }
        }
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
