package cu.axel.smartdock.glass

import android.content.Context
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.preference.PreferenceManager
import java.util.function.Consumer
import kotlin.math.min

/**
 * Detects and applies the platform cross-window blur.
 *
 * Three distinct cases are kept apart on purpose:
 *  - **Own hierarchy blur** (BlurView/Haze style): only works on views that
 *    share a hierarchy with the content they blur. A floating dock window has
 *    no access to the application drawn below it.
 *  - **Cross-window blur behind a window** (`FLAG_BLUR_BEHIND` +
 *    `blurBehindRadius`): decided by the system (`isCrossWindowBlurEnabled`).
 *    For an application overlay the blur region is the window rectangle, so
 *    it is opt-in (`liquid_glass_cross_window_blur`, default off).
 *  - **Dialog background blur** (`Window.setBackgroundBlurRadius`): the
 *    standard, panel-sized path, used whenever the system supports it.
 *
 * If the system has blur disabled (battery saver, low-end device, developer
 * setting) every method quietly does nothing and the static glass material
 * remains fully visible.
 */
class GlassWindowBlurController(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
    private val windowManager =
        appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var listener: Consumer<Boolean>? = null

    var crossWindowBlurEnabled: Boolean = false
        private set

    /** Notified when the system enables/disables cross-window blur. */
    var onCrossWindowBlurChanged: ((Boolean) -> Unit)? = null

    val isSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun start() {
        if (!isSupported) return
        try {
            crossWindowBlurEnabled = windowManager.isCrossWindowBlurEnabled
            val blurListener = Consumer<Boolean> { enabled ->
                crossWindowBlurEnabled = enabled
                onCrossWindowBlurChanged?.invoke(enabled)
            }
            listener = blurListener
            windowManager.addCrossWindowBlurEnabledListener(blurListener)
        } catch (_: Throwable) {
            crossWindowBlurEnabled = false
        }
    }

    fun stop() {
        if (!isSupported) return
        listener?.let {
            try {
                windowManager.removeCrossWindowBlurEnabledListener(it)
            } catch (_: Throwable) {
            }
        }
        listener = null
        onCrossWindowBlurChanged = null
    }

    companion object {
        /**
         * Adds or removes the blur flags of an overlay window. Safe to call on
         * every API level and on every window parameter update.
         */
        @JvmStatic
        fun applyOverlayBlur(
            context: Context,
            params: WindowManager.LayoutParams,
            allowed: Boolean = true
        ) {
            if (!allowed) return
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            if (!GlassPreferences.isEnabled(prefs)) return
            if (!GlassPreferences.crossWindowBlurEnabled(prefs)) return
            val radiusDp = GlassPreferences.blurRadiusDp(prefs)
            if (radiusDp <= 0) return
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                if (!wm.isCrossWindowBlurEnabled) return
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                params.blurBehindRadius =
                    (radiusDp * context.resources.displayMetrics.density + 0.5f).toInt()
            } catch (_: Throwable) {
            }
        }

        /**
         * Removes a previously applied overlay blur (used when the opt-in is
         * switched off while the dock is visible).
         */
        @JvmStatic
        fun clearOverlayBlur(params: WindowManager.LayoutParams) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            try {
                params.blurBehindRadius = 0
            } catch (_: Throwable) {
            }
        }

        /**
         * Applies the standard background blur to a dialog window. On API 31+
         * this is the safe, panel-sized way to get real backdrop blur.
         */
        @JvmStatic
        fun applyDialogBlur(context: Context, window: Window?) {
            if (window == null) return
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            if (!GlassPreferences.isEnabled(prefs)) return
            val radiusDp = GlassPreferences.blurRadiusDp(prefs)
            if (radiusDp <= 0) return
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                if (!wm.isCrossWindowBlurEnabled) return
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.setBackgroundBlurRadius(
                    (min(radiusDp, 24) * context.resources.displayMetrics.density + 0.5f).toInt()
                )
            } catch (_: Throwable) {
            }
        }
    }
}
