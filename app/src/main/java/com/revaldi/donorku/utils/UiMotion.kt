package com.revaldi.donorku.utils

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.AccelerateDecelerateInterpolator
import com.revaldi.donorku.R

object UiMotion {
    fun installPressScale(view: View) {
        if (view.getTag(R.id.motion_press_listener) == true) return
        view.setTag(R.id.motion_press_listener, true)
        view.setOnTouchListener { target, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    target.animate()
                        .scaleX(0.96f)
                        .scaleY(0.96f)
                        .setDuration(90)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                    true
                }
                MotionEvent.ACTION_UP -> {
                    target.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(170)
                        .setInterpolator(OvershootInterpolator(1.15f))
                        .start()
                    target.performClick()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    target.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
                    true
                }
                else -> false
            }
        }
    }

    fun animateSelection(view: View) {
        view.animate().cancel()
        view.scaleX = 1f
        view.scaleY = 1f
        view.animate()
            .scaleX(0.94f)
            .scaleY(0.94f)
            .setDuration(80)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(210)
                    .setInterpolator(OvershootInterpolator(1.25f))
                    .start()
            }
            .start()
    }

    fun animateListEntry(view: View, position: Int) {
        val distance = 12f * view.resources.displayMetrics.density
        view.alpha = 0f
        view.translationY = distance
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay((position.coerceAtMost(5) * 35L))
            .setDuration(220)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { view.animate().setStartDelay(0L) }
            .start()
    }

    fun shake(view: View) {
        val distance = 7f * view.resources.displayMetrics.density
        ObjectAnimator.ofFloat(
            view,
            View.TRANSLATION_X,
            0f, -distance, distance, -distance * 0.65f, distance * 0.65f, 0f
        ).apply {
            duration = 300L
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    fun animatePhoto(view: View) {
        view.animate().cancel()
        view.alpha = 0f
        view.scaleX = 0.86f
        view.scaleY = 0.86f
        view.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(240)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    fun setPulse(view: View, enabled: Boolean) {
        val current = view.getTag(R.id.motion_pulse_animator) as? ObjectAnimator
        if (!enabled) {
            current?.cancel()
            view.setTag(R.id.motion_pulse_animator, null)
            view.scaleX = 1f
            view.scaleY = 1f
            return
        }
        if (current?.isRunning == true) return
        val pulse = ObjectAnimator.ofPropertyValuesHolder(
            view,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.045f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.045f, 1f)
        ).apply {
            duration = 1_300L
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        view.setTag(R.id.motion_pulse_animator, pulse)
        pulse.start()
    }
}
