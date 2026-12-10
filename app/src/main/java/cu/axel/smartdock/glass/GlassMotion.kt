package cu.axel.smartdock.glass

import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import cu.axel.smartdock.R

/**
 * Small, dependency-free liquid feedback. The animation is skipped when the
 * system reports that animators are disabled (Reduce Motion / animation scale
 * 0), and no sensor is ever registered: the highlight stays static.
 */
object GlassMotion {
    fun animationsEnabled(context: Context): Boolean {
        if (!ValueAnimator.areAnimatorsEnabled()) return false
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        return scale > 0f
    }

    /**
     * Adds a subtle elastic press to a view that does not already need its own
     * touch listener. Existing click/long-click listeners keep working because
     * the listener returns false.
     */
    fun attachPressFeedback(context: Context, view: View) {
        if (!animationsEnabled(context)) return
        if (view.getTag(R.id.glass_press_tag) == true) return
        view.setTag(R.id.glass_press_tag, true)
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN ->
                    v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start()

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(180)
                        .setInterpolator(OvershootInterpolator(1.6f)).start()
            }
            false
        }
    }
}
