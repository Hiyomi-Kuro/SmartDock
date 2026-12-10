# Liquid Glass implementation report

Task: global Liquid Glass UI for SmartDock (Android View/XML, Kotlin).
Date: 2026-12-10. Workspace: `D:\Download\AndroidStudioProjects\SmartDock`.

## 1. Architecture audit (executed before changes)

- **Dock window**: `DockService` (AccessibilityService) inflates `dock.xml`
  (`HoverInterceptorLayout` > `RelativeLayout@id/dock_layout`) and adds it
  through `WindowManager` with `TYPE_APPLICATION_OVERLAY`,
  `PixelFormat.TRANSLUCENT`, `FLAG_NOT_FOCUSABLE` (`Utils.makeWindowParams`).
- **App menu / quick settings / power menu / context menus / toast /
  notification pop-up**: separate `TYPE_APPLICATION_OVERLAY` windows added at
  runtime by `DockService`, each with its own `WindowManager.LayoutParams`.
  No call site uses `TYPE_ACCESSIBILITY_OVERLAY` (`accessibilityWindow=true`
  is never passed).
- **Dock handle and hot corners**: tiny separate overlay windows.
- **Notification listener**: `NotificationService` is bound with AIDL; the
  panel and pop-up are UI windows owned by `DockService`.
- **Colour pipeline**: `ColorUtils.applyMainColor/applySecondaryColor` do
  `view.background.setColorFilter(color, SRC_ATOP)` and then
  `view.background.alpha = ...`. `dock_background_alpha` is applied by
  `DockService.applyDockAlpha()` when `override_dock_background_alpha` is on.
- **Backgrounds**: shape drawables (`round_rect`, `rect`, `search_background`,
  `round_square`, `circle`, `running_indicator`) loaded from resources. Each
  `getDrawable` call returns its own instance; no Kotlin code intentionally
  shares one Drawable instance between two views.
- **Immediate refresh**: `DockService.onSharedPreferenceChanged` already
  refreshes the dock, app menu, nav buttons and status area for theme keys.
- **Orientation / fullscreen**: dock height and `maxApps` follow orientation;
  the fullscreen app menu uses `rect` (no radius) and extra padding, the
  windowed menu uses `round_rect`; `round_dock` switches the dock shape.
- **Secondary display**: UI contexts come from
  `DeviceUtils.getDisplayContext(...)`; all windows use the display-aware
  `WindowManager`.

## 2. Rendering approach

Three layers, each independent and degradable:

1. **Static layered material** (`GlassSurfaceDrawable`) - always available:
   translucent theme tint, vertical sheen, specular pool, bottom shade,
   directional 1 dp rim (bright top-left, dark bottom-right), pressed state.
   It is colour-filter aware, so the existing `ColorUtils`/alpha pipeline is
   preserved. No bitmap is allocated; paints, path and gradients are cached
   and rebuilt only on size/radius changes.
2. **AGSL rim optic** (`GlassLensShader`, API 33+, hardware canvas only) - a
   rounded-rect SDF band with directional lighting and a very restrained
   warm/cool split. It is a simulated optical edge, **not** true background
   refraction (there is no backdrop to sample). Shader creation and drawing
   are wrapped in `try/catch`; any failure silently falls back to layer 1.
   It is skipped in battery-saver mode.
3. **Platform window blur** (`GlassWindowBlurController`) - API 31+
   detection via `WindowManager.isCrossWindowBlurEnabled()` and
   `addCrossWindowBlurEnabledListener()`, applied through
   `FLAG_BLUR_BEHIND` + `blurBehindRadius` for overlays (opt-in) and
   `Window.setBackgroundBlurRadius()` for dialogs.

Materials: `GlassStyle.REGULAR`, `CLEAR`, `SECONDARY`, `POPUP`.

True backdrop sampling of other applications' windows is not possible for an
ordinary app without MediaProjection; the project correctly refuses screen
capture. Saturation enhancement of the real backdrop is likewise not exposed
by the platform blur API; the material boosts the tint's own saturation
slightly (HSV, 1.08x) instead.

## 3. New files

- `app/src/main/java/cu/axel/smartdock/glass/GlassStyleConfig.kt`
- `app/src/main/java/cu/axel/smartdock/glass/GlassPreferences.kt`
- `app/src/main/java/cu/axel/smartdock/glass/GlassSurfaceDrawable.kt`
- `app/src/main/java/cu/axel/smartdock/glass/GlassLensShader.kt`
- `app/src/main/java/cu/axel/smartdock/glass/GlassThemeManager.kt`
- `app/src/main/java/cu/axel/smartdock/glass/GlassWindowBlurController.kt`
- `app/src/main/java/cu/axel/smartdock/glass/GlassMotion.kt`
- `app/src/main/res/drawable/settings_background.xml`
- `app/src/main/res/drawable/notes_glass_background.xml`
- `app/src/main/res/values/ids.xml`
- `docs/liquid-glass-reference-analysis.md`
- `docs/liquid-glass-implementation.md` (this file)
- `docs/liquid-glass-device-test-matrix.md`

## 4. Modified files and per-UI changes

| File | Change |
|---|---|
| `services/DockService.kt` | Glass on dock base, app menu, search field, status area, quick settings panel + Wi-Fi/Bluetooth tiles, power menu, task list/app context menus, toast, freeform control overlay; blur controller lifecycle; live preference refresh; blur never left on a hidden dock; safer window teardown. |
| `utils/ColorUtils.kt` | `applyMainColor` / `applySecondaryColor` delegate to `GlassThemeManager` for glass surfaces, otherwise unchanged legacy path. |
| `utils/Utils.kt` | `makeWindowParams(..., blur: Boolean = true)` now optionally applies system blur; no change to type/format/flag defaults. |
| `components/NotificationLayout.kt` | Notification pop-up uses the POPUP glass material (fallback `round_square`). |
| `adapters/NotificationAdapter.kt` | Each notification row is a SECONDARY glass card with 2 dp vertical spacing. |
| `dialogs/DockDialog.kt` | Overlay dialogs get a POPUP glass window background; all dialogs request platform background blur on API 31+. |
| `activities/LauncherActivity.kt` | Desktop context menus are glass; notes use CLEAR glass with a warm paper tint. |
| `activities/MainActivity.kt` | Settings container uses the coordinated `settings_background` gradient. |
| `fragments/AppearancePreferences.kt` | Liquid Glass slider configuration (0-40 dp blur, 80-230 tint), API 31 guard for the blur switch. |
| `res/xml/preferences_appearance.xml` | New "Liquid Glass" category with the 4 preferences. |
| `res/values/strings.xml` | New UI strings. |
| `res/layout/activity_launcher.xml` | Notes background switched to the glass note drawable (static fallback). |
| `.gitignore` | Ignores `.tmp/`. |

Everything else (DockService navigation, gestures, pinning, launcher apps,
multi-window, notifications, Wi-Fi/Bluetooth/volume/brightness, keyboard,
secondary display, notes logic) is untouched.

## 5. Preferences

| Key | Type | Default | Range |
|---|---|---|---|
| `liquid_glass_enabled` | Boolean | `true` | - |
| `liquid_glass_blur_radius_dp` | Int | `20` | 0-40 |
| `liquid_glass_tint_alpha` | Int | `160` | 80-230 |
| `liquid_glass_cross_window_blur` | Boolean | `false` | API 31+ only |

Alpha priority:

1. Dock with `override_dock_background_alpha=true`:
   `dock_background_alpha` is the final dock opacity (exactly as before,
   enforced again by `applyDockAlpha`).
2. Custom theme: `min(liquid_glass_tint_alpha, theme_main_alpha)` so a legacy
   explicit alpha can still reduce opacity.
3. Otherwise: `liquid_glass_tint_alpha`.

`theme`, `theme_main_color`, `theme_main_alpha`, `dock_background_alpha`,
`override_dock_background_alpha` and `round_dock` are all still read by the
same code paths. Backups include the new keys automatically because they use
the standard SharedPreferences file.

## 6. API compatibility

| API | Material | Real background blur |
|---|---|---|
| 30 (Android 11) | Full static material (gradient rim, specular, sheen), no AGSL | Not available (`FLAG_BLUR_BEHIND` is API 31+) |
| 31-32 | Static material | Cross-window blur behind windows when the system enables it; dialogs via `setBackgroundBlurRadius`; overlay blur is opt-in |
| 33-35 | Static material + AGSL rim optic | Same platform blur path |
| 36 | Static material + AGSL rim optic | Same platform blur path |

No shader is required for the UI to display; the API 30 path is the baseline.

## 7. Scenarios without real backdrop blur

| Scenario | Why | Fallback |
|---|---|---|
| Overlay over other apps (dock, menus, panels) | Cross-window blur is device/OEM dependent and the blur region is the rectangular window; rounded corners are not respected | Layered static material; optional opt-in system blur |
| Any device with blur disabled (battery saver, low-end, developer setting) | `isCrossWindowBlurEnabled()` is false | Static material, no transparent hole |
| API 30 | No window blur API | Static material |
| Refraction / dispersion of underlying content | Requires screen sampling (MediaProjection), forbidden | SDF-style rim highlight and tiny warm/cool split on API 33+ |
| Backdrop saturation / adaptive tint | No sampling | Tint saturation boost, fixed light direction |

## 8. Performance notes

- No bitmap allocation in the glass drawable.
- Gradients are cached per size/radius; paints and path are reused.
- AGSL runs only on primary surfaces, only on hardware canvases, never in
  battery saver, and only when the surface redraws.
- No sensor is registered; no continuous invalidation; no per-frame work.
- RecyclerView rows use the SECONDARY material without the AGSL path.
- Blur is cleared whenever the dock hides, so no blurred strip is left behind.
- WeakHashMap registry avoids leaking recycled rows.

## 9. Tests actually executed

| Check | Result |
|---|---|
| `.\gradlew.bat :app:assembleDebug` (JDK 17, Gradle 8.13, AGP 8.11.2, Kotlin 1.9.20) | **PASS** (final log: `.tmp/liquid-glass/logs/build-10-width-align.log`) |
| Kotlin compile check | **PASS** (part of the build) |
| XML / drawable resource check | **PASS** (AAPT resource processing in the build) |
| SharedPreferences key consistency (XML vs Kotlin) | **PASS** by inspection (`liquid_glass_*` identical in both) |
| Git diff review | **PASS** (no unrelated changes) |
| Dependency/license check | **PASS** - no new dependency, no third-party code copied |
| Device tests (API 30/31/33/36, blur on/off, rotation, multi-display) | **NOT EXECUTED** - no device/emulator operation was allowed; see the matrix document |

## 10. Deliverable APK

- Path: `app/build/outputs/apk/debug/app-debug.apk`
- Size: **14,442,975 bytes** (13.77 MB)
- SHA-256: **F2F2B51A467D1B9F6ABDA8924C20AD666EF8C90425D5FC5CB4972DCDCA3F7B6A**

## 11. Follow-up fixes

### Panel / dock overlap

The panels anchored above the dock used `dockHeight + 2dp`, but the dock
window itself is offset 10 dp from the bottom (`dockLayoutParams.y`), so the
app menu, quick settings panel, notification pop-up, toast and dock context
menus overlapped the dock by 8 dp. All of them now use
`getDockTopOffset() = dockHeight + 10dp` plus their own 2-4 dp gap, and the
fullscreen app menu height was reduced accordingly so its top stays exactly
below the status bar. Verified against the live device window geometry
(`dumpsys window`): the app menu frame ended at y=1390 while the dock top was
y=1374 before the fix.

### App menu width alignment

The dock is `displayWidth - 16dp` wide (8 dp side margins), but the windowed
app menu was capped at `displayWidth - 4dp` and positioned at `x = 2dp`, so it
could be 12 dp wider than the dock. The app menu cap is now `getDockWidth()`
and its left edge uses the same 8 dp margin (or `x = 0` in centered mode), so
both surfaces share exactly the same horizontal bounds.

## 12. Known limitations

- Real SDF refraction of the underlying application is impossible without
  screen capture; the AGSL optic only shapes the glass rim.
- Overlay background blur is opt-in and unverified on physical devices. The
  rectangular blur region cannot follow the rounded glass corners.
- Overlay windows cannot cast platform shadows outside their surface; depth is
  rendered inside the surface (inner shade + rim contrast).
- AGSL is API 33+; API 30-32 get the gradient material only.
- Device-level visual acceptance (readability over different wallpapers,
  landscape, secondary display) still has to be performed by the user.
