# Liquid Glass reference analysis

Research date: 2026-12-10. Sources were the upstream READMEs and license files
(fetched during the task; the local SmartDock source was the only basis for the
implementation).

## Comparison

| 项目 | UI 架构 | 借鉴内容 | 是否直接集成 |
|---|---|---|---|
| [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) | Compose Multiplatform | SDF lens concept, edge/specular layering, material variants, restrained optical accents | 原则上否（Apache-2.0, but Compose-only and it samples content inside the composition) |
| [Dimezis/BlurView](https://github.com/Dimezis/BlurView) | Android View | `BlurTarget`/`BlurView` separation, snapshot-driven redraw, rounded-corner clipping via outline, API split (RenderEffect on 31+), never self-invalidating | 评估后否（Apache-2.0; it can only blur a target in the same view hierarchy) |
| [skydoves/Cloudy](https://github.com/skydoves/Cloudy) | Compose (KMP) | Layered effects: backdrop blur (`Sky` snapshot) separate from the liquid-glass lens; AGSL on 33+, approximation below | 原则上否（Apache-2.0, Compose-only) |
| [chrisbanes/haze](https://github.com/chrisbanes/haze) | Compose Multiplatform | `hazeSource`/effect split, reusable style objects, regular/clear presets, performance modes and sampling policy | 原则上否（Apache-2.0, Compose-only) |
| [Clash-Projects/LastWave-Native](https://github.com/Clash-Projects/LastWave-Native) | Android app (Material 3 Expressive + Liquid Glass) | Visual language only: layered panels, restrained highlights, clear hierarchy, light/dark balance | 视觉参考（no code copied) |
| [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android) | Android View (`LiquidGlassView : FrameLayout`) | Material taxonomy, SDF rim, dispersion and accessibility fallbacks as concepts | 重点评估后否（MIT; see below) |

## QWEA0/Liquid-Glass-Android evaluation

Published artifact: `com.github.QWEA0:liquidglass:v2.0.11` on JitPack,
MIT license, `:liquidglass` module AAR.

What it does well:

- Plain `View`/XML integration, `FrameLayout`-based, no Compose.
- API 33+: single-pass AGSL lens pipeline (SDF refraction, per-channel
  dispersion, two-lobe rim light), adaptive tint and liquid press.
- API 24-32: classic blur + chromatic aberration pipeline accelerated by
  native C++/NEON.
- Accessibility fallbacks (high contrast, reduce motion, battery saver).

Why it is not integrated into SmartDock:

1. **Backdrop source**: it samples the glass view's direct parent (or a
   `backdropSource` view in the same app). SmartDock's glass lives in
   `TYPE_APPLICATION_OVERLAY` windows owned by an accessibility service. The
   pixels behind those windows belong to other applications/processes; a View
   snapshot cannot see them. Inside our overlay the parent is our own
   transparent root, so the lens would refract nothing.
2. **ABI**: the AAR ships prebuilt `.so` only for `arm64-v8a` and
   `armeabi-v7a`. SmartDock explicitly targets Android x86 desktops, plus
   x86_64 emulators. There is no x86/x86_64 native code, so the classic
   pipeline cannot be relied on there.
3. **Toolchain risk**: the library is built with JDK 17 against SDK 37.2. This
   project is pinned to AGP 8.11.2 / Gradle 8.13 / Kotlin 1.9.20 / compileSdk
   36; adding a JitPack AAR that may require newer tooling violates the
   "do not upgrade the toolchain" constraint.
4. **APK size**: prebuilt native libraries add several MB for two ABIs.
5. **Window animation / dynamic background**: the README itself documents
   frozen backdrops during window animations and the need to invalidate on
   every backdrop change; that is a poor fit for a long-running dock that
   slides in and out and sits over arbitrary apps.
6. **RecyclerView cost**: dynamic backdrop capture per row is exactly the
   expensive pattern this project must avoid.

Conclusion: valuable design reference, not a safe dependency here. The
concepts retained are the material taxonomy (regular/clear/secondary), a thin
SDF-like rim with very restrained dispersion, and graceful accessibility /
power-saver degradation.

## BlurView / Haze / Cloudy

All three are excellent at blurring content that lives in the **same**
hierarchy or composition as the effect. BlurView wraps its target in a
`BlurTarget`; Haze and Cloudy capture a source subtree through a shared state
object. None can capture another application's window behind a floating
overlay. They also add a dependency for a capability the platform already
exposes for our windows (`FLAG_BLUR_BEHIND` / `setBackgroundBlurRadius`).

The parts worth learning from are architectural and were applied:

- separate the *source* of the backdrop from the *effect*;
- never invalidate continuously when the scene is static;
- expose material presets instead of ad-hoc colors;
- keep corner clipping and outline handling in one place;
- degrade on old APIs instead of making the shader mandatory.

## Platform reality

- Android 12+ can blur **behind a window** (cross-window blur), controlled by
  `WindowManager.isCrossWindowBlurEnabled()` and
  `addCrossWindowBlurEnabledListener()`. This is the only supported way for an
  overlay to get a real blurred backdrop without screen capture.
- Android does not expose a per-window "sample these pixels and refract them"
  API to ordinary apps. Real refraction of other apps' content would require
  a continuous screen capture (MediaProjection), which this task explicitly
  forbids.
- Therefore true SDF refraction of the underlying app is not implementable in
  SmartDock without MediaProjection. The implementation keeps the optical
  *look* (rim, specular, dispersion hint, layered tint) and uses the system
  blur where available.

## Licenses

- AndroidLiquidGlass: Apache-2.0.
- BlurView: Apache-2.0.
- Cloudy: Apache-2.0.
- Haze: Apache-2.0.
- QWEA0/Liquid-Glass-Android: MIT.
- LastWave-Native: upstream project license; used only as visual reference,
  no code copied.

No third-party code was copied into SmartDock.

## Sources

- https://github.com/Kyant0/AndroidLiquidGlass
- https://github.com/Dimezis/BlurView
- https://github.com/skydoves/Cloudy
- https://github.com/chrisbanes/haze
- https://github.com/Clash-Projects/LastWave-Native
- https://github.com/QWEA0/Liquid-Glass-Android
- https://developer.android.com/develop/ui/views/animations/blur (platform blur)
