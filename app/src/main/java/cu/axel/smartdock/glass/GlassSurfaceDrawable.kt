package cu.axel.smartdock.glass

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.PowerManager
import androidx.preference.PreferenceManager
import kotlin.math.max
import kotlin.math.min

/**
 * Layered Liquid Glass material for plain Android Views.
 *
 * The drawable is intentionally self contained and cheap:
 *  - every [Paint] is reused and no path or bitmap is allocated per frame;
 *  - gradients are rebuilt only when the size or corner radius changes;
 *  - the AGSL rim optic is optional, hardware-only and silently skipped on
 *    failure or below API 33;
 *  - no bitmap is ever allocated, so it is safe inside RecyclerView rows.
 *
 * It honours the legacy colour pipeline: [setColorFilter] and [setAlpha] keep
 * working, which means the existing `ColorUtils.apply*Color` helpers can tint
 * a glass surface exactly like they tinted a shape drawable.
 */
class GlassSurfaceDrawable(
    context: Context,
    val style: GlassStyle = GlassStyle.REGULAR,
    cornerRadiusPx: Float = 0f,
    val role: GlassRole = GlassRole.SURFACE
) : Drawable() {
    private val appContext = context.applicationContext
    private val density = context.resources.displayMetrics.density
    private val powerSaveMode =
        (context.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode

    private val path = Path()
    private val localRect = RectF()
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val specularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        isDither = true
    }
    private val pressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    private val lensShader: GlassLensShader? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) GlassLensShader() else null

    private var config: GlassStyleConfig = GlassPreferences.read(appContext, cornerRadiusPx)
    private var tintFilter: ColorFilter? = null
    private var tintColor: Int = Color.TRANSPARENT
    private var drawableAlpha: Int = 255
    private var pressed = false

    private var sheenShader: Shader? = null
    private var specularShader: Shader? = null
    private var bottomShadeShader: Shader? = null
    private var rimShader: Shader? = null
    private var shaderWidth = -1f
    private var shaderHeight = -1f
    private var shaderRadius = -1f

    var cornerRadiusPx: Float = cornerRadiusPx
        set(value) {
            if (field == value) return
            field = value
            shaderRadius = -1f
            invalidateSelf()
        }

    var shaderEnabled: Boolean = style.lensShaderEnabled
        set(value) {
            field = value
            invalidateSelf()
        }

    fun setTintColor(color: Int) {
        tintColor = color
        tintFilter = PorterDuffColorFilter(
            boostSaturation(color, config.saturationBoost),
            PorterDuff.Mode.SRC_ATOP
        )
        invalidateSelf()
    }

    fun getTintColor(): Int = tintColor

    /**
     * Re-reads the material configuration and the resolved opacity. Called
     * when the user changes an appearance setting while a window is visible.
     */
    fun updateFromPreferences(
        sp: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(appContext)
    ) {
        config = GlassPreferences.read(appContext, cornerRadiusPx)
        drawableAlpha = GlassPreferences.resolveAlpha(sp, role)
        if (tintColor != Color.TRANSPARENT) setTintColor(tintColor)
        invalidateSelf()
    }

    fun getConfig(): GlassStyleConfig = config

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val width = b.width().toFloat()
        val height = b.height().toFloat()
        if (width <= 0f || height <= 0f) return
        val radius = min(cornerRadiusPx, min(width, height) / 2f)
        ensureShaders(width, height, radius)

        canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        localRect.set(0f, 0f, width, height)
        path.reset()
        path.addRoundRect(localRect, radius, radius, Path.Direction.CW)
        canvas.clipPath(path)

        // 1. Translucent body tint.
        if (tintFilter != null) {
            basePaint.color = Color.WHITE
            basePaint.colorFilter = tintFilter
            basePaint.alpha = (drawableAlpha * style.baseAlphaFactor).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(localRect, radius, radius, basePaint)
        }

        // 2. Soft vertical sheen (light falling from above).
        sheenPaint.shader = sheenShader
        sheenPaint.alpha = drawableAlpha
        canvas.drawRect(localRect, sheenPaint)

        // 3. Specular pool near the light source.
        specularPaint.shader = specularShader
        specularPaint.alpha = (drawableAlpha * style.specularStrength).toInt().coerceIn(0, 255)
        canvas.drawRect(localRect, specularPaint)

        // 4. Weighted bottom edge.
        shadePaint.shader = bottomShadeShader
        shadePaint.alpha = drawableAlpha
        canvas.drawRect(localRect, shadePaint)

        // 5. AGSL rim optic (API 33+, hardware only, optional).
        if (shaderEnabled && !powerSaveMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lensShader?.draw(
                canvas, width, height, radius,
                config.refractionStrength * 0.42f * style.rimStrength
            )
        }

        // 6. Pressed state feedback.
        if (pressed) {
            pressPaint.alpha = (drawableAlpha * 0.10f).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(localRect, radius, radius, pressPaint)
        }
        canvas.restore()

        // 7. Crisp directional edge, drawn outside the clip.
        canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        val stroke = max(1f, density)
        val half = stroke / 2f
        rimPaint.shader = rimShader
        rimPaint.strokeWidth = stroke
        rimPaint.alpha = drawableAlpha
        val strokeRadius = (radius - half).coerceAtLeast(0f)
        canvas.drawRoundRect(
            half, half, width - half, height - half,
            strokeRadius, strokeRadius, rimPaint
        )
        canvas.restore()
    }

    private fun ensureShaders(width: Float, height: Float, radius: Float) {
        if (width == shaderWidth && height == shaderHeight && radius == shaderRadius) return
        shaderWidth = width
        shaderHeight = height
        shaderRadius = radius

        sheenShader = LinearGradient(
            0f, 0f, 0f, height * 0.55f,
            intArrayOf(0x30FFFFFF, 0x0CFFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        specularShader = RadialGradient(
            width * 0.28f, height * 0.05f, max(width, height) * 0.60f,
            intArrayOf(0x26FFFFFF, 0x08FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        bottomShadeShader = LinearGradient(
            0f, height * 0.72f, 0f, height,
            intArrayOf(0x00000000, 0x24000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        rimShader = LinearGradient(
            0f, 0f, width, height,
            intArrayOf(0x66FFFFFF, 0x1FFFFFFF, 0x2E000000),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    private fun boostSaturation(color: Int, factor: Float): Int {
        if (factor == 1f) return color
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[1] = (hsv[1] * factor).coerceAtMost(1f)
        return Color.HSVToColor(Color.alpha(color), hsv)
    }

    override fun setAlpha(alpha: Int) {
        val clamped = alpha.coerceIn(0, 255)
        if (drawableAlpha == clamped) return
        drawableAlpha = clamped
        invalidateSelf()
    }

    override fun getAlpha(): Int = drawableAlpha

    override fun setColorFilter(colorFilter: ColorFilter?) {
        tintFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Drawable, kept for the legacy ColorUtils path")
    override fun setColorFilter(color: Int, mode: PorterDuff.Mode) {
        tintColor = color
        tintFilter = PorterDuffColorFilter(boostSaturation(color, config.saturationBoost), mode)
        invalidateSelf()
    }

    @Deprecated("Deprecated in Drawable")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun isStateful(): Boolean = true

    override fun onStateChange(state: IntArray): Boolean {
        val pressedNow = state.contains(android.R.attr.state_pressed)
        if (pressedNow == pressed) return false
        pressed = pressedNow
        invalidateSelf()
        return true
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        shaderWidth = -1f
        shaderHeight = -1f
        shaderRadius = -1f
    }

    override fun getOutline(outline: Outline) {
        val b = bounds
        if (b.isEmpty) {
            outline.setEmpty()
            return
        }
        val radius = min(cornerRadiusPx, min(b.width(), b.height()) / 2f)
        outline.setRoundRect(b, radius)
    }
}
