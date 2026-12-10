package cu.axel.smartdock.glass

/**
 * Material variants of the Liquid Glass surface. The values are deliberately
 * subtle: the goal is a readable, layered optical material, not a neon skin.
 *
 *  - [REGULAR] is the default material for the dock and large panels.
 *  - [CLEAR] keeps more of the backdrop visible and is meant for media-rich
 *    areas (notes, wallpaper-heavy launcher surfaces).
 *  - [SECONDARY] is a lighter material for cards nested inside a regular
 *    surface (search field, quick settings tiles, notification rows).
 *  - [POPUP] is used by transient floating panels (notification popup,
 *    dialogs, context menus).
 */
enum class GlassStyle(
    val baseAlphaFactor: Float,
    val sheenStrength: Float,
    val rimStrength: Float,
    val specularStrength: Float,
    val lensShaderEnabled: Boolean
) {
    REGULAR(1.00f, 1.00f, 1.00f, 1.00f, true),
    CLEAR(0.62f, 0.85f, 1.25f, 1.15f, true),
    SECONDARY(0.82f, 0.75f, 0.75f, 0.55f, false),
    POPUP(1.00f, 1.00f, 1.05f, 0.90f, true)
}

/**
 * Where a glass surface lives. The dock is special because it has legacy
 * opacity overrides that must keep working exactly as before.
 */
enum class GlassRole { DOCK, SURFACE }

/**
 * Immutable snapshot of the material parameters. It is stored per surface so
 * that a live window can be re-configured without re-inflating its layout.
 */
data class GlassStyleConfig(
    val enabled: Boolean,
    val blurRadiusDp: Int,
    val tintAlpha: Int,
    val cornerRadiusPx: Float,
    val edgeHighlight: Float,
    val innerHighlight: Float,
    val saturationBoost: Float,
    val refractionStrength: Float,
    val allowDynamicLight: Boolean
)
