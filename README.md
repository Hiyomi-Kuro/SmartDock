<div align="center">

# Smart Dock

**A desktop-mode launcher for Android.**

Turn a tablet, TV box or Android-x86 machine into a productive desktop with a
floating dock, an app drawer, notifications, quick settings and real
multi-window controls.

[![Platform](https://img.shields.io/badge/Android-11%2B-3DDC84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-GPLv3-blue.svg)](#license)

</div>

Smart Dock is a floating launcher built for Android's desktop and tablet
modes. Instead of replacing the whole home screen, it stays available on top
of your apps as an overlay: a dock at the bottom of the screen, an app drawer,
a notification panel and quick settings, plus shortcuts for moving and
resizing windows. It is designed for large screens, mice and keyboards, but
works with touch alone.

**中文简介：** Smart Dock 是面向 Android 桌面模式 / 平板模式的悬浮启动器。
它把 Dock 栏、应用抽屉、通知与快捷设置、多窗口控制集中在同一个可定制的
桌面体验里。核心功能无需 Root；多窗口等高级能力可通过 Shizuku 或系统应用
权限获得更完整体验。本分支还加入了 Liquid Glass 玻璃材质界面。

## Highlights

- **Desktop first** - built for Android desktop mode, tablets and Android-x86,
  with mouse, keyboard and touch support.
- **Root is optional** - the dock and menus work as a normal app. Advanced
  window management is enhanced by Shizuku or by installing Smart Dock as a
  system app.
- **Highly customisable** - themes, colours, opacity, icon shapes, icon packs,
  dock size and layout, sounds and more.
- **Liquid Glass UI** - layered translucent glass with edge highlights,
  optional AGSL rim optics on Android 13+ and platform blur detection on
  Android 12+.
- **All in one overlay** - dock, app menu, notifications, quick settings,
  power menu and window controls without leaving the current app.

## Features

### The dock

A floating, pinnable dock with the elements you choose to show:

- Apps button, Back, Home, Recents and Assistant
- Running / recent app shortcuts with task counters
- Notifications button with unread count
- Wi-Fi, Bluetooth, volume and battery indicators
- Clock / date, pin button and running-app list

The dock can be pinned, unpinned, hidden by swipe or handle, activated by
hovering or swiping from the screen edge, and placed on a secondary display.
Its opacity, height, corner radius and background have dedicated settings.

### App menu

- User avatar and name at the top
- Search field that filters the app grid (also evaluates simple math
  expressions and offers a Google search for the query)
- Favourites row
- Configurable app grid, column count and window / full-screen layout
- Power menu with lock, restart, soft restart and power off
- Long-press context menus: pin to dock / favourites / desktop, move,
  shortcuts, open as standard / maximised / portrait / full screen, launch on
  another display, app info, hide, uninstall and freeze

### Notifications and quick settings

- Notification pop-ups with actions, media controls and large icons
- Notification panel with per-app silencing and clear-all
- Quick settings tab with volume and brightness sliders
- Wi-Fi and Bluetooth tiles
- Toggle notifications, rotation lock, layout dialog, screenshot,
  screen recording and settings

### Desktop and window management

- Built-in desktop launcher with wallpaper, pinned desktop apps and a notes
  widget
- Multi-window actions: standard, maximised, portrait, full screen, docked,
  tiled and snapped layouts
- Free-form window controls for supported systems
- Task list / recent apps with close, resize and move-to-display actions
- Secondary display support (launch apps and show the dock there)

### Personalisation

- Themes: dark, black, transparent, Material You and custom colour
- Custom main colour with adjustable alpha
- Dock background opacity override, rounded / square dock
- Icon shapes (circle, squircle, system), icon pack support
- Handle position and opacity, dock activation area
- Hot corners with configurable actions
- Custom toast messages
- Startup / USB / notification / charging sounds
- Display-size tuning, backup and restore of preferences
- Keyboard shortcut master switches

### Liquid Glass

The appearance settings include a **Liquid Glass** category:

- Glass material on/off
- Background blur strength (0-40 dp)
- Glass tint opacity (80-230)
- Optional real cross-window blur behind overlays (Android 12+, off by
  default because OEM support varies; dialogs use the platform blur
  automatically when available)

Older devices fall back to a fully rendered static glass material, so no
shader is ever required for the UI to display.

## Requirements

- Android 11 or newer (API 30+); target SDK 36
- The **Display over other apps** permission
- The Smart Dock **Accessibility service** (required to run the dock)
- Optional: notification access, usage access, storage access, write
  settings, Shizuku, root / system app installation for advanced actions

## Install

1. Download or build `app-debug.apk` / `app-release.apk`.
2. Install it with your package manager or `adb install -r app-debug.apk`.
3. Grant **Display over other apps** and enable the **Smart Dock**
   accessibility service.
4. Grant notification access if you want the notification panel.
5. Optionally grant usage access for recent apps, and set Smart Dock as the
   home app.

For the best experience on desktop devices, install Smart Dock as a system
app. Some window-management and system-toggle features require Shizuku, root
or a system installation.

To hide the stock Android navigation bar, see [HideNav.md](HideNav.md).

## Permissions

| Permission | Used for |
|---|---|
| Draw over other apps | Showing the dock and all floating panels |
| Accessibility service | Running the dock, key shortcuts and global actions |
| Notification access | Notification panel, pop-ups and media controls |
| Usage access | Recent apps / task list |
| Storage (Android 12 and below) | Custom menu icon and event sounds |
| Write settings / secure settings | Brightness and other system toggles (optional) |
| Shizuku | Restricted task and connectivity operations (optional) |

## Build from source

Requirements: **JDK 17**, Android SDK 36, Gradle 8.13 (wrapper included).

```bash
# Linux / macOS
./gradlew :app:assembleDebug

# Windows
gradlew.bat :app:assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Debug builds are signed with the repository-tracked `keystore/debug.keystore` using the standard Android debug credentials, so local and CI builds share the same debug signature. This key is for debug builds only and is not a production signing key.

`local.properties` must point to your Android SDK (`sdk.dir=...`).

## Keyboard shortcuts

Most shortcuts can be disabled in **Settings → Keyboard**.

| Shortcut | Action |
|---|---|
| Home / Meta | Open the app menu |
| Alt + L | Lock the desktop |
| Alt + P | Open Android settings |
| Alt + T | Open the terminal app |
| Alt + Q | Open quick settings |
| Alt + W | Pin / unpin the dock |
| Alt + M | Open the music app |
| Alt + B | Open the browser |
| Alt + A | Launch the assistant |
| Alt + R | Launch the screen recorder |
| Alt + D | Go to the home screen |
| Alt + O | Toggle the software keyboard |
| Alt + F12 | Soft reboot |
| Alt + F3 | Resize the current task to portrait |
| Alt + Arrow keys | Resize the current task (maximised / tiled / standard) |
| Alt + Shift + Arrow keys | Launch the current app in that window mode |
| Alt + Shift + 1..4 | Launch on another display |
| Alt + Shift + N | Launch a new instance |
| Ctrl + Right | Back |
| Menu | Recent apps |
| F10 | Toggle split screen |

## Project layout

```text
app/src/main/java/cu/axel/smartdock/
  activities/       Launcher, settings and helper activities
  adapters/         RecyclerView adapters (apps, tasks, notifications...)
  components/       Notification layout and shared UI components
  dialogs/          Dock dialogs
  fragments/        Settings screens
  glass/            Liquid Glass material system
  preferences/      Custom preference widgets
  services/         Dock (accessibility) and notification services
  utils/            App, device, colour and window helpers
  wrappers/         Shizuku-backed system service wrappers
  widgets/          Custom views
app/src/main/res/   Layouts, drawables, themes and preferences
docs/               Technical documentation
```

## Contributing

Issues and pull requests are welcome at
<https://github.com/Hiyomi-Kuro/SmartDock>. Please keep the existing
Kotlin + XML + Android View architecture, describe the device and Android
version you tested on, and avoid unrelated changes in a single pull request.

## Credits

- Original Smart Dock project by **Axel358** and its contributors
- [Shizuku](https://github.com/RikkaApps/Shizuku) by Rikka
- [RestrictionBypass](https://github.com/ChickenHook/RestrictionBypass) by
  ChickenHook
- Material Design components by Google
- Liquid Glass research references are documented in
  [docs/liquid-glass-reference-analysis.md](docs/liquid-glass-reference-analysis.md)

This fork is maintained at
<https://github.com/Hiyomi-Kuro/SmartDock>.

## License

Smart Dock is distributed under the **GNU General Public License v3.0**,
inherited from the upstream project. See the upstream repository for the full
license text.
