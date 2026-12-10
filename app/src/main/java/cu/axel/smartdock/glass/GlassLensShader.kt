package cu.axel.smartdock.glass

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * AGSL rim optic used by [GlassSurfaceDrawable] on API 33+.
 *
 * It is a *simulation* of the optical edge of a lens, not true background
 * refraction: without sampling the pixels behind the window there is nothing
 * to bend. The shader computes the rounded-rect SDF, concentrates light in a
 * thin band inside the rim, shades it with a directional light and adds a very
 * small warm/cool split. That gives the characteristic "wet edge" of iOS 26
 * glass while staying cheap enough to run on every redraw of a floating panel.
 *
 * Every failure path (unsupported device, shader compilation error, software
 * canvas) silently falls back to the gradient layers of the drawable.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class GlassLensShader {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private var shader: RuntimeShader? = null
    private var failed = false

    fun draw(canvas: Canvas, width: Float, height: Float, radius: Float, intensity: Float) {
        if (failed || intensity <= 0f || width <= 0f || height <= 0f) return
        if (!canvas.isHardwareAccelerated) return
        try {
            val runtimeShader = shader ?: RuntimeShader(AGSL_RIM).also { shader = it }
            runtimeShader.setFloatUniform("uSize", width, height)
            runtimeShader.setFloatUniform("uRadius", radius)
            runtimeShader.setFloatUniform("uIntensity", intensity)
            paint.shader = runtimeShader
            canvas.drawRect(0f, 0f, width, height, paint)
        } catch (_: Throwable) {
            failed = true
            paint.shader = null
        }
    }

    private companion object {
        const val AGSL_RIM = """
            uniform float2 uSize;
            uniform float uRadius;
            uniform float uIntensity;

            half4 main(float2 p) {
                float2 hs = uSize * 0.5;
                float2 q = abs(p - hs) - (hs - uRadius);
                float d = length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - uRadius;

                // Thin light band hugging the inside of the rim.
                float band = 1.0 - smoothstep(0.0, 9.0, abs(d + 3.0));

                // Directional light: strongest on the top-left edge.
                float2 dir = normalize((p - hs) + float2(0.0001, 0.0001));
                float light = clamp(dot(dir, normalize(float2(-0.55, -1.0))) * 0.5 + 0.5, 0.0, 1.0);

                // Very restrained spectral split: warm where lit, cool elsewhere.
                float edge = 1.0 - smoothstep(0.0, 2.2, abs(d + 1.1));;
                float rim = band * (0.30 + 0.70 * light);
                float a = (rim + edge * 0.12 * light) * uIntensity;
                float3 c = mix(float3(0.66, 0.80, 1.0), float3(1.0, 0.93, 0.82), light);
                return half4(c.r * a, c.g * a, c.b * a, a);
            }
        """
    }
}
