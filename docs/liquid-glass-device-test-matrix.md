# Liquid Glass device test matrix

Status: **NOT EXECUTED**. No device or emulator was installed, launched or
modified during this task. Nothing below may be marked as passed until it has
actually been run on hardware.

## Devices

| ID | Android version | API | Form factor | Blur support | Result |
|---|---|---|---|---|---|
| D30 | Android 11 | 30 | x86 desktop / tablet | n/a (no window blur API) | not run |
| D31 | Android 12 | 31 | tablet | system cross-window blur on | not run |
| D31b | Android 12 | 31 | tablet | system blur forced off (battery saver / dev option) | not run |
| D33 | Android 13 | 33 | tablet / desktop | AGSL + blur on | not run |
| D36 | Android 16 | 36 | tablet / desktop | AGSL + blur on | not run |
| DSEC | any | 30-36 | secondary display | as primary | not run |

## Visual checks

- [ ] Dark wallpaper, light wallpaper, busy photo wallpaper.
- [ ] Each theme: dark, black, transparent, material_u, custom (with alpha).
- [ ] Dock rounded (`round_dock` on) and square (`round_dock` off).
- [ ] Text and icons remain readable on every glass surface.
- [ ] No rainbow / neon edge; highlights are subtle and directional.
- [ ] No visible halo or black hole when blur is unavailable.
- [ ] Landscape and portrait dock.
- [ ] App menu windowed and fullscreen (different corner radius).
- [ ] Notification panel with 0 / 5 / 20 notifications.
- [ ] Quick settings tab, Wi-Fi and Bluetooth tiles, sliders.
- [ ] Notification pop-up with a media notification (large icon intact).
- [ ] Power menu, app context menu, dock-app context menu, toast, dialog.
- [ ] Desktop launcher notes remain editable and readable.
- [ ] Settings appearance page, including the new Liquid Glass category.

## Behaviour / regression checks

- [ ] Dock show / hide animation, pin / unpin, swipe up/down, hover.
- [ ] App launch, app search, favorites, app shortcuts.
- [ ] Running tasks list, multi-window actions, freeform controls.
- [ ] Notification click / clear / long press, notification count.
- [ ] Wi-Fi, Bluetooth, volume, brightness.
- [ ] Keyboard shortcuts (Alt+..., Meta/Home, F10, F12).
- [ ] Secondary display launch and dock on secondary display.
- [ ] Desktop apps, wallpaper change, notes save/load.

## Blur matrix

| Condition | Expected |
|---|---|
| API 30 | No system blur; material fully visible |
| API 31+, system blur on, overlay blur pref off | Dialogs blur; overlays do not |
| API 31+, system blur on, overlay blur pref on | Overlays + dialogs blur; hidden dock leaves no blurred strip |
| API 31+, system blur off | No blur anywhere; material fully visible |
| Blur enabled while dock hidden | No blurred strip until the dock is shown |
| Dock hide / show | Blur is removed on hide and re-applied on show |

## Alpha priority checks

1. `override_dock_background_alpha=true`, `dock_background_alpha=120` -> dock
   opacity is exactly 120 regardless of `liquid_glass_tint_alpha`.
2. Custom theme, `theme_main_alpha=100`, glass tint 160 -> effective 100.
3. Custom theme, `theme_main_alpha=255`, glass tint 160 -> effective 160.
4. Default theme -> glass tint only.
5. Turning Liquid Glass off restores the legacy drawable and legacy alpha.

## Performance checks

- [ ] RecyclerView scroll in the app menu and notification panel stays smooth.
- [ ] No continuous redraw when the dock is idle (check GPU rendering bars).
- [ ] CPU/memory stable over a long session with many notifications.
- [ ] No blurred region after hiding the dock or closing a panel.
