package com.revaldi.donorku.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import com.revaldi.donorku.R

class ShimmerListPlaceholderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val baseColor = ContextCompat.getColor(context, R.color.divider_color)
    private val highlightColor = ContextCompat.getColor(context, R.color.card_background)
    private var shimmerOffset = 0f
    private var animator: ValueAnimator? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cardGap = 12f * density
        val cardHeight = 118f * density
        val cardWidth = width.toFloat() - 8f * density
        val sweep = width.toFloat() * 0.7f
        for (index in 0..2) {
            val top = index * (cardHeight + cardGap) + 4f * density
            if (top >= height) break
            val bottom = minOf(top + cardHeight, height.toFloat())
            paint.shader = LinearGradient(
                shimmerOffset - sweep,
                0f,
                shimmerOffset,
                0f,
                intArrayOf(baseColor, highlightColor, baseColor),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(4f * density, top, cardWidth, bottom), 18f * density, 18f * density, paint)
            paint.shader = null
            paint.color = baseColor
            val inset = 18f * density
            canvas.drawRoundRect(inset, top + 22f * density, inset + 54f * density, top + 76f * density, 14f * density, 14f * density, paint)
            canvas.drawRoundRect(inset + 68f * density, top + 24f * density, cardWidth - 86f * density, top + 38f * density, 7f * density, 7f * density, paint)
            canvas.drawRoundRect(inset + 68f * density, top + 48f * density, cardWidth - 36f * density, top + 59f * density, 6f * density, 6f * density, paint)
            canvas.drawRoundRect(inset + 68f * density, top + 68f * density, cardWidth - 118f * density, top + 79f * density, 6f * density, 6f * density, paint)
            paint.color = android.graphics.Color.WHITE
        }
        paint.shader = null
        paint.color = android.graphics.Color.WHITE
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (visibility == VISIBLE) startShimmer()
    }

    override fun onDetachedFromWindow() {
        stopShimmer()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE && isAttachedToWindow) startShimmer() else stopShimmer()
    }

    private fun startShimmer() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(-width.toFloat(), width * 1.6f).apply {
            duration = 1_150L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                shimmerOffset = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopShimmer() {
        animator?.cancel()
        animator = null
    }
}
