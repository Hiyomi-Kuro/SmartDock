package cu.axel.smartdock.glass

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import kotlin.math.min

/**
 * Single source of truth for the Liquid Glass preferences and for the
 * compatibility rules with the legacy theme/opacity settings.
 *
 * Alpha priority (documented so it can be tested):
 *  1. Dock + `override_dock_background_alpha=true`  -> `dock_background_alpha`
 *     controls the final dock opacity exactly, as before.
 *  2. Custom theme                                 -> the smaller of the glass
 *     tint alpha and the legacy `theme_main_alpha`, so an old explicit value
 *     can still reduce opacity but the new material cannot ignore it.
 *  3. Everything else                              -> `liquid_glass_tint_alpha`.
 */
object GlassPreferences {
    const val KEY_ENABLED = "liquid_glass_enabled"
    const val KEY_BLUR_RADIUS = "liquid_glass_blur_radius_dp"
    const val KEY_TINT_ALPHA = "liquid_glass_tint_alpha"
    const val KEY_CROSS_WINDOW_BLUR = "liquid_glass_cross_window_blur"

    const val DEFAULT_ENABLED = true
    const val DEFAULT_BLUR_RADIUS = 20
    const val DEFAULT_TINT_ALPHA = 160

    const val MIN_BLUR_RADIUS = 0
    const val MAX_BLUR_RADIUS = 40
    const val MIN_TINT_ALPHA = 80
    const val MAX_TINT_ALPHA = 230

    fun isEnabled(sp: SharedPreferences): Boolean =
        sp.getBoolean(KEY_ENABLED, DEFAULT_ENABLED)

    fun blurRadiusDp(sp: SharedPreferences): Int =
        sp.getInt(KEY_BLUR_RADIUS, DEFAULT_BLUR_RADIUS).coerceIn(MIN_BLUR_RADIUS, MAX_BLUR_RADIUS)

    fun tintAlpha(sp: SharedPreferences): Int =
        sp.getInt(KEY_TINT_ALPHA, DEFAULT_TINT_ALPHA).coerceIn(MIN_TINT_ALPHA, MAX_TINT_ALPHA)

    /**
     * Opt-in for blurring behind overlay windows. It is off by default because
     * the blur region of an application overlay is the window rectangle (the
     * rounded corners of the glass are not respected by the platform) and the
     * behaviour differs between OEM builds. Dialogs use the platform blur
     * independently when it is available.
     */
    fun crossWindowBlurEnabled(sp: SharedPreferences): Boolean =
        sp.getBoolean(KEY_CROSS_WINDOW_BLUR, false)

    fun resolveAlpha(sp: SharedPreferences, role: GlassRole): Int {
        if (role == GlassRole.DOCK && sp.getBoolean("override_dock_background_alpha", false)) {
            return sp.getInt("dock_background_alpha", 255).coerceIn(0, 255)
        }
        var alpha = tintAlpha(sp)
        if (sp.getString("theme", "dark") == "custom") {
            val themeAlpha = sp.getInt("theme_main_alpha", 255).coerceIn(0, 255)
            alpha = min(alpha, themeAlpha)
        }
        return alpha
    }

    fun read(context: Context, cornerRadiusPx: Float): GlassStyleConfig {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        val radius = blurRadiusDp(sp)
        return GlassStyleConfig(
            enabled = isEnabled(sp),
            blurRadiusDp = radius,
            tintAlpha = tintAlpha(sp),
            cornerRadiusPx = cornerRadiusPx,
            edgeHighlight = 1f,
            innerHighlight = 1f,
            saturationBoost = 1.08f,
            refractionStrength = (radius / MAX_BLUR_RADIUS.toFloat()).coerceIn(0f, 1f),
            allowDynamicLight = false
        )
    }
}
