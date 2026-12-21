# NEXUS Launcher — ColorOS 17 Compatibility Audit & OPPO Device Optimization

**Target Device:** OPPO Reno 15 F 5G (ARM64, 8 GB RAM)  
**Target OS:** Standard Android APIs (Android 14–16 where supported by configured SDK) + **OPPO ColorOS 17**  
**App Version:** `v1.0.0` (`versionCode = 6`)

> **Important Runtime Principle:** NEXUS Launcher never assumes that a marketing OS name (such as **ColorOS 17**) corresponds to a fixed Android API level. All runtime behavior checks `Build.VERSION.SDK_INT`, `Build.VERSION.RELEASE`, `Build.DISPLAY`, and documented Android feature/permission APIs directly. If a ColorOS version string cannot be reliably detected from read-only firmware properties, it is reported as **`Unknown`**.

---

## 1. Environment & Detection Architecture
- **New module:** `core/common/OemCompatibilityHelper.kt`
  - Read-only `detectColorOsVersion()` inspects `ro.build.version.oplusrom.display`, `ro.build.version.oplusrom`, `ro.build.version.opporom` inside `runCatching`, then falls back to an explicit `ColorOS` regex against `Build.DISPLAY`, returning `null` (rendered as `"Unknown"`) when unavailable.
  - Read-only `detectNavigationModeLabel(context)` inspects `Settings.Secure` `"navigation_mode"` (`0` = 3-Button, `1` = 2-Button, `2` = Gesture, else `"Unknown"`).
  - Read-only `isIgnoringBatteryOptimizations(context)` queries `PowerManager` without ever requesting an exemption.
- **New module:** `core/data/DeviceDiagnostics.kt`
  - Collects Manufacturer, Device Model, Android Release, SDK Version, OS Build ID (`Build.DISPLAY`), Security Patch, ColorOS Version (`Unknown` when undetectable), App Version, Display density/font scale/orientation, Navigation Mode, WallpaperManager support/policy flags, External Display counts, Runtime Blur capability, and permission/integration states.
  - **Privacy guarantee:** Never reads IMEI, Android ID, serial number, MAC address, or phone number.

---

## 2. ColorOS 17 Compatibility Audit Matrix

| Area | Potential ColorOS Behavior | Mitigation Implemented |
| --- | --- | --- |
| **Default Launcher Selection** | ColorOS may show a Home role sheet or restrict alternate chooser intents; third-party launchers can show a 1–2 s home-gesture transition delay because the stock launcher owns system animation hooks. | Uses `RoleManager.ROLE_HOME` → `ACTION_HOME_SETTINGS` → `ACTION_MANAGE_DEFAULT_APPS_SETTINGS` → `ACTION_SETTINGS`. Never disables or replaces the stock OPPO launcher. |
| **Home Press Lifecycle** | Because `MainActivity` is `singleTask`, pressing Home while an overlay is open invokes `onNewIntent()` rather than `onCreate()`. | Added `onNewIntent(Intent)` in `MainActivity.kt` calling `viewModel.returnToHomeScreen()` to cleanly close open overlays and return to the primary Home screen. |
| **Package Visibility** | Android 11+ / ColorOS enforces `<queries>` filtering for installed app discovery. | Manifest declares standard `MAIN` + `LAUNCHER` `<queries>` intent filter only (no `QUERY_ALL_PACKAGES`). |
| **App Install / Update Broadcasts** | Android 13–16+ drops dynamic receivers registered with `RECEIVER_NOT_EXPORTED` for system/external package events. | `PackageChangeReceiver.kt` registers with `Context.RECEIVER_EXPORTED` on API 33+ and evicts stale icons immediately. |
| **Battery / Background / Auto-Start** | Aggressive OEM background killing can pause widgets or drop the optional notification listener after screen-off, force-stop, or reboot. | Zero wake locks, zero `AlarmManager`/`WorkManager` daemons, zero foreground services, zero `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Foreground polling pauses on `ON_STOP` (`setForeground(false)`). Diagnostics screen provides a user-controlled ColorOS troubleshooting guide. |
| **Notification Access** | ColorOS may disconnect or revoke `NotificationListenerService` after aggressive battery optimization or reboot. | Both `NotificationCenterOverlay` and `MediaCenterOverlay` explain local-only behavior and how to re-enable access after reboot/kill. Diagnostics shows live `Granted` vs `Granted, disconnected` (`Unknown`) vs `Not granted`. Notification text is never saved to disk or transmitted externally. |
| **Display Overlay & Accessibility** | ColorOS restricts `SYSTEM_ALERT_WINDOW` and flags unnecessary Accessibility services. | Not requested. In-launcher `FloatingUtilitiesLayer` avoids overlay permissions entirely. |
| **Widget Hosting** | Some OEMs omit or restrict `ACTION_APPWIDGET_PICK` / configuration activities. | `MainActivity.kt` wraps `widgetPickLauncher.launch(...)`, cleans up allocated widget IDs on failure, and displays `"Widget picker unavailable on this device."`. Diagnostics reports `PackageManager.FEATURE_APP_WIDGETS`. |
| **Wallpaper APIs** | Enterprise/device policy or OEM restrictions can disallow setting wallpaper or report wallpaper unsupported. | `WallpaperRepository.kt` checks `isWallpaperSupported` and `isSetWallpaperAllowed` before allocating/applying bitmaps and surfaces a clear error message if restricted. |
| **Media Session** | Depends on active `NotificationListenerService` binding via `MediaSessionManager`. | Gracefully degrades when permission is missing or listener is paused by ColorOS, with direct shortcut to Notification Access settings. |
| **External Display Desktop Mode** | Not all ColorOS phones support wired DisplayPort alt-mode. | Uses public `DisplayManager` + `Presentation`, guards finishing/destroyed `Activity` contexts, and clearly reports when zero Presentation-capable displays are connected. |
| **System Intents & OEM Shortcuts** | OEMs occasionally rename, omit, or restrict standard Settings/Panel intents (`ACTION_INTERNET_CONNECTIVITY`, `ACTION_POWER_USAGE_SUMMARY`, etc.). | Every Settings/Panel/Role/Notification/Write-Settings launch now routes through `OemCompatibilityHelper.launchIntentWithFallback(...)`, catching `ActivityNotFoundException` and `SecurityException`, falling back safely, and showing user-visible feedback via `viewModel.showMessage(...)`. |
| **Edge-to-Edge, Cutouts & Landscape** | Punch-hole cameras overlap side content in landscape when only vertical bar insets are applied. | Added `.displayCutoutPadding()` alongside `.statusBarsPadding().navigationBarsPadding()` across `HomeScreen`, `AppDrawerOverlay` (also keeps `.imePadding()`), `SettingsCenterOverlay`, `ControlCenterSheet`, `WallpaperEngineSheet`, `SystemMonitorOverlay`, `NotificationCenterOverlay`, `MediaCenterOverlay`, and `DesktopModeOverlay`. |
| **Config Changes & Process Recreation** | Rotation, split-screen, density, and font-scale changes must not lose launcher state. | Added `smallestScreenSize` to `MainActivity` `android:configChanges`. All preferences live in 4 IOException-hardened Jetpack DataStores so process recreation restores state cleanly; `density` and `fontScale` recreate Compose cleanly for crisp typography. |
| **System Monitor Honesty** | Android restricts CPU freq, GPU freq/util/temp, and battery wattage without root. | `SystemMonitorOverlay` marks unavailable hardware readings as `UNAVAILABLE` and never fabricates numbers. |

---

## 3. Device Information & Diagnostics Screen
Open **Settings Center → Diagnostics** (also searchable in Smart Search as `"Device Diagnostics"` or `"ColorOS"`):
- **Device & OS Identity:** Manufacturer, Device Model, Android Release, SDK Version, OS Build ID, Security Patch, ColorOS Version (`Unknown` if undetectable), App Version, Display orientation/density/font scale, Navigation Mode.
- **Integrations & Permissions:** Default Home, Notification Access (distinguishing active vs disconnected), Media Session Control, Modify System Settings, Calendar Read Access, Contacts Read Access, AppWidget Hosting, Wallpaper Manager support/policy, External Display Shell, Runtime Blur, Background Battery Policy (read-only), and Overlay & Accessibility (`Not requested`).
- **Quick Shortcuts (all fallback-protected):** Refresh Diagnostics, Default Home, App & Battery, Notification Access, App Info, Open System Settings.

---

## 4. User-Controlled ColorOS Troubleshooting Guide
NEXUS never attempts to bypass ColorOS battery management or disable the stock OPPO launcher. If a user experiences paused updates or a disconnected listener, they can optionally adjust:
1. **Default Home & Switching Back:** Settings → Apps → Default apps → Home app (switch between NEXUS and the stock OPPO launcher anytime).
2. **Battery & Background Activity:** App Info → Battery usage → allow background activity (user-controlled).
3. **Auto-Launch (ColorOS):** Settings → Apps → Auto launch → enable NEXUS only if you want the optional notification listener to recover smoothly after reboot.
4. **Notification Access:** If Media Center or Notification Center stops after force-stop or system update, toggle NEXUS off and back on in **Notification Access**.
5. **Recent Apps Lock:** Optional — lock NEXUS in Recents if aggressive RAM cleanup closes it.
6. **Home Gesture Delay:** Keep System Animations enabled and do not force-stop the stock OPPO launcher; some ColorOS builds introduce a brief animation delay on third-party home apps.

---

## 5. Verification Status
### Completed (Static Source Checks in Web Container)
- Confirmed zero `WAKE_LOCK`, `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `QUERY_ALL_PACKAGES`, undocumented OPPO APIs, or hardcoded secrets across `android/`.
- Verified `.displayCutoutPadding()` across all 9 screen/overlay files.
- Verified XML validity, Kotlin structural/import/null-safety checks, and 4-DataStore `IOException` handling.
- Verified companion web app unit tests, TypeScript lint, production build, and browser inspection.

### Pending On-Device Tests (Requires Android Studio + Physical OPPO Reno 15 F 5G Running ColorOS 17)
> This web container has no JDK, Gradle, Kotlin compiler, Android SDK, or `adb`. APK compilation and ColorOS 17 runtime verification **have not been run here** and must be executed on the device:
- [ ] Gradle Sync, `assembleDebug`, and `assembleRelease` (R8 enabled) succeed cleanly.
- [ ] Diagnostics screen displays accurate Manufacturer, Model, Android release, SDK version, Build ID, and either detected ColorOS version or `Unknown`.
- [ ] Default Home selection works via `RoleManager`/Home settings and switching back to OPPO launcher is seamless.
- [ ] Pressing Home from any open overlay returns cleanly to the Home screen (`onNewIntent`).
- [ ] Punch-hole cutout insets behave cleanly in both portrait and landscape (both rotations) across Home, App Drawer, Settings, Control Center, Monitor, Notifications, Media, Wallpapers, and Desktop Mode.
- [ ] Gesture navigation & 3-button navigation show no conflicts with swipe-up/down launcher gestures (`48dp` edge guard).
- [ ] Font scale (e.g., 1.3x) and display density changes re-render cleanly without clipped text.
- [ ] Notification Access revoke/re-grant, reboot, and battery-restricted kill/recreate flows recover cleanly without crashes.
- [ ] Wallpaper apply handles both allowed and policy-restricted scenarios cleanly.
- [ ] All Control Center / Settings / Diagnostics quick-action buttons launch expected screens or show graceful fallback messages without crashing.
