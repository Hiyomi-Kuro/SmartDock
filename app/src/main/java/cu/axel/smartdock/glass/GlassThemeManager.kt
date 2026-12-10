package cu.axel.smartdock.glass

import android.content.Context
import android.content.SharedPreferences
import android.view.View
import cu.axel.smartdock.utils.ColorUtils
import java.util.WeakHashMap

/**
 * Central material manager. Every window asks this object for its glass
 * background, and the legacy [ColorUtils] helpers delegate here when the view
 * already carries a [GlassSurfaceDrawable]. That keeps the existing call
 * sites (`applyMainColor`, `applySecondaryColor`, `background.alpha = ...`)
 * working unchanged while making them glass aware.
 *
 * Live views are tracked weakly so that a preference change can update every
 * visible surface immediately without leaking recycled RecyclerView rows.
 */
object GlassThemeManager {
    private val registry = WeakHashMap<View, GlassRole>()

    fun isEnabled(sp: SharedPreferences): Boolean = GlassPreferences.isEnabled(sp)

    fun isEnabled(context: Context): Boolean =
        GlassPreferences.isEnabled(
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
        )

    /**
     * Installs a glass material on [view]. Returns false when glass is
     * disabled, in which case the caller keeps its legacy drawable.
     */
    fun applyToView(
        context: Context,
        sp: SharedPreferences,
        view: View,
        style: GlassStyle,
        cornerRadiusDp: Float,
        role: GlassRole = GlassRole.SURFACE
    ): Boolean {
        if (!isEnabled(sp)) return false
        val radiusPx = dp(context, cornerRadiusDp)
        val existing = view.background as? GlassSurfaceDrawable
        if (existing != null && existing.style == style && existing.role == role &&
            kotlin.math.abs(existing.cornerRadiusPx - radiusPx) < 0.5f
        ) {
            existing.updateFromPreferences(sp)
            return true
        }
        val drawable = GlassSurfaceDrawable(context, style, radiusPx, role)
        drawable.updateFromPreferences(sp)
        view.background = drawable
        registry[view] = role
        // Give the material a sane tint immediately; callers may re-tint later.
        val colors = ColorUtils.getMainColors(sp, context)
        drawable.setTintColor(if (style == GlassStyle.SECONDARY) colors[2] else colors[0])
        return true
    }

    /**
     * Tints a glass surface with the main theme colour. Returns false when the
     * view is not a glass surface so the caller can run the legacy path.
     */
    fun applyMainColor(context: Context, sp: SharedPreferences, view: View): Boolean {
        val glass = view.background as? GlassSurfaceDrawable ?: return false
        if (!isEnabled(sp)) return false
        glass.updateFromPreferences(sp)
        val colors = ColorUtils.getMainColors(sp, context)
        glass.setTintColor(colors[0])
        return true
    }

    fun applySecondaryColor(context: Context, sp: SharedPreferences, view: View): Boolean {
        val glass = view.background as? GlassSurfaceDrawable ?: return false
        if (!isEnabled(sp)) return false
        glass.updateFromPreferences(sp)
        val colors = ColorUtils.getMainColors(sp, context)
        glass.setTintColor(colors[2])
        return true
    }

    /**
     * Re-applies tint and opacity to every registered, still-living glass
     * view. Called by the dock service when a Liquid Glass preference
     * changes, so open windows update without a restart.
     */
    fun refresh(context: Context, sp: SharedPreferences) {
        if (!isEnabled(sp)) return
        val colors = ColorUtils.getMainColors(sp, context)
        val iterator = registry.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val view = entry.key
            val glass = view.background as? GlassSurfaceDrawable
            if (glass == null) {
                iterator.remove()
                continue
            }
            glass.updateFromPreferences(sp)
            glass.setTintColor(
                if (glass.style == GlassStyle.SECONDARY) colors[2] else colors[0]
            )
        }
    }

    fun release(view: View) {
        registry.remove(view)
    }

    fun dp(context: Context, dp: Float): Float = dp * context.resources.displayMetrics.density
}
