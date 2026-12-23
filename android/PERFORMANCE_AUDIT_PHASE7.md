# NEXUS Launcher — Phase 7 Performance Audit & Hyprland/end4-pC Evolution

## 1. Environment & Target Scope

- **Application**: NEXUS Launcher (`com.nexus.launcher`, Kotlin + Jetpack Compose + Material 3)
- **Target Device**: OPPO Reno 15 F 5G · ColorOS 17 · ARM64 · 8 GB RAM · 120Hz Display (~8.33 ms/frame budget)
- **Constraint**: Preserve all Phases 1–6 features, all 6 `ThemeMode`s, existing DataStore schemas, existing permissions, ColorOS 17 OEM compatibility, and current Gradle/Kotlin/Compose toolchain versions (`AGP 8.8.0`, `Kotlin 2.1.0`, `Compose BOM 2025.01.01`).

> Note: Native JDK 17 / Android SDK / `adb` / Perfetto are unavailable inside this cloud editing environment, so this audit is based on full static source inspection. Device FPS, frame-timing histograms, and memory traces must be measured on the physical OPPO Reno 15 F 5G using the steps in Section 6.

---

## 2. Phase A — Identified Bottlenecks (Before Optimization)

| # | Area | Severity | File(s) | Root Cause Observed |
|---|------|----------|---------|---------------------|
| 1 | **Main-thread IPC & I/O** | High | `HomeViewModel.kt`, `SystemStatusRepository.kt`, `MediaControllerRepository.kt` | `startClockLoop()`, `refreshSystemStatus()`, `refreshMedia()`, and `setForeground(true)` called `registerReceiver`, `ConnectivityManager`, `ActivityManager.getMemoryInfo`, `StatFs`, `AudioManager`, `Settings.System`, and `MediaSessionManager.getActiveSessions` synchronously on `Dispatchers.Main`. |
| 2 | **Background polling wake-ups** | Medium | `HomeViewModel.kt` | `startClockLoop()` kept waking up every 30 s while backgrounded instead of cancelling the coroutine job on `ON_STOP` and restarting on `ON_START`. |
| 3 | **Repeated `DateTimeFormatter` allocation** | Medium | `HomeScreen.kt`, `BuiltInWidgets.kt`, `NotificationCenterOverlay.kt` | `DateTimeFormatter.ofPattern(...)` was constructed repeatedly inside Composables (4× in `HomeScreen`, 8× in `BuiltInWidgets`, including un-remembered allocations in `AnalogClockWidgetContent` and `CalendarWidgetContent`). |
| 4 | **Excessive Compose recomposition keys** | High | `AppDrawerOverlay.kt` | `visibleApps` used the entire `LauncherSettings` object as its `remember(...)` key, causing unrelated settings changes (e.g., clock format, dock opacity) to re-filter, re-sort, and re-run Vietnamese diacritic-insensitive search across all installed apps. |
| 5 | **Missing `Lazy*` `key` / `contentType` hints** | Medium | `AppDrawerOverlay.kt` | `LazyRow` for suggestions/categories lacked stable keys and `contentType`; `LazyVerticalGrid` lacked `contentType`, reducing slot-table reuse during 120Hz flings. |
| 6 | **Frame-1 icon decode flicker on cached apps** | Medium | `AppDrawerOverlay.kt`, `HomeScreen.kt`, `HomeScreenActions.kt` | `AppRepository.getCachedIcon(...)` already existed but wasn't exposed to `DrawerAppItem` or `FavoritesHomePage`, so every recycled tile initialized `icon = null` and waited for a `LaunchedEffect` coroutine dispatch even on warm cache hits. |
| 7 | **Layout-triggering animations** | Medium | `NexusPrimitives.kt`, `FloatingDock.kt` | `NexusSwitch` animated thumb offset via `animateDpAsState` + `Modifier.offset(x = ...)`, triggering layout passes every frame instead of GPU-only `graphicsLayer { translationX = ... }`. `FloatingDock` used `Modifier.scale(scale)` without stable `key(...)` wrappers around draggable items. |
| 8 | **Repeated `asImageBitmap()` wrapping** | Low–Med | `BuiltInWidgets.kt`, `MediaCenterOverlay.kt` | `art.asImageBitmap()` ran on every recomposition when album art was present instead of being cached with `remember(art)`. |
| 9 | **Per-frame trig & un-remembered brushes** | Low–Med | `BuiltInWidgets.kt`, `HomeScreen.kt` | `AnalogClockWidgetContent` recomputed 12 dial `cos`/`sin` coordinates inside `Canvas`; `HomeScreen` recreated `Brush.verticalGradient` on every recomposition and always painted a dim layer even when `backgroundDim == 0f`. |
| 10 | **Missing `@Immutable` stability annotations** | Medium | `Phase3Models.kt`, `AppRepository.kt`, `MediaControllerRepository.kt`, `SystemStatusRepository.kt`, `HomeViewModel.kt` | Read-only data classes holding `List`/`Set` fields lacked `@Immutable`, reducing Compose compiler smart-skipping across Home, Widgets, Drawer, and Control Center. |
| 11 | **Wallpaper thumbnail memory & cache trimming** | Medium | `WallpaperRepository.kt`, `NexusApplication.kt` | Opaque JPEG wallpaper previews decoded with `ARGB_8888` (2× memory of `RGB_565`). `onTrimMemory` only cleared caches at `TRIM_MEMORY_BACKGROUND`, missing `TRIM_MEMORY_RUNNING_LOW` / `TRIM_MEMORY_UI_HIDDEN`. |
| 12 | **Lack of widget drag visual feedback** | UX | `WidgetBoard.kt` | Long-press drag-to-reorder moved widgets silently without GPU-accelerated scale/elevation/translation feedback. |

---

## 3. Phase B–G Optimization & Visual Evolution Plan Implemented

1. **Background Dispatchers & Lifecycle-Aware Polling**:
   - Move `statusRepository.readCurrentStatus()`, `mediaRepository.readPlaybackState()`, and `DeviceDiagnosticsCollector.collect(...)` to `Dispatchers.IO` inside `HomeViewModel`.
   - Cancel the telemetry/clock polling `Job` immediately on `setForeground(false)` (`ON_STOP`) and restart cleanly on `setForeground(true)` (`ON_START`) — zero idle background polling.
   - Deduplicate `MediaControllerRepository` album art cache writes so unchanged bitmaps aren't re-inserted every poll cycle.
2. **Zero-Allocation Shared Formatters & Precomputed Geometry**:
   - Replace inline `DateTimeFormatter.ofPattern(...)` calls with shared thread-safe top-level formatters (`HomeScreen`, `BuiltInWidgets`, `NotificationCenterOverlay`).
   - Precompute the 12 analog clock dial tick unit vectors once in `BuiltInWidgets.kt`.
   - Memoize `art.asImageBitmap()` in `MusicWidgetContent` and `MediaCenterOverlay`.
3. **120Hz Compose Stability & GPU Layer Optimizations**:
   - Mark pure read-only state models `@Immutable` (`LaunchableApp`, `DeviceStatus`, `LauncherWidgetConfig`, `ExtractedPalette`, `WeatherLocationConfig`, `DesktopExperienceSettings`, `MediaPlaybackState`, `DockAppItem`, `HomeUiState`).
   - Narrow `remember(...)` keys in `AppDrawerOverlay` to only the fields affecting filtering/sorting.
   - Add stable `key` + `contentType` to `LazyRow` and `LazyVerticalGrid` items in `AppDrawerOverlay`.
   - Wire synchronous `onGetCachedIcon` through `HomeDrawerAndDockActions` -> `DrawerAppItem` & `FavoritesHomePage` for instant warm-cache rendering without `LaunchedEffect` overhead.
   - Convert `NexusSwitch` thumb translation and `FloatingDock` / `WidgetHostCard` scale/elevation/drag feedback to GPU-only `graphicsLayer` lambdas (avoiding per-frame relayout).
   - Skip full-screen `dimOverlay` draw when `backgroundDim <= 0.01f` on dark themes to eliminate redundant overdraw on AMOLED.
4. **Memory & Bitmap Efficiency**:
   - Decode opaque local wallpaper thumbnails (`loadPreviewBitmap`) using `Bitmap.Config.RGB_565` (halving RAM footprint for gallery previews while preserving `ARGB_8888` quality when applying wallpapers to `WallpaperManager`).
   - Update `NexusApplication.onTrimMemory` to release wallpaper thumbnails at `TRIM_MEMORY_RUNNING_LOW` / `TRIM_MEMORY_UI_HIDDEN` while retaining hot app icons until `TRIM_MEMORY_BACKGROUND`.
5. **Hyprland / end4-pC Visual Evolution & GPU-Safe Glassmorphism**:
   - Add **`HyprlandEnd4`** and **`CyberCharcoal`** theme presets (`ThemeEngine.kt`) featuring near-black AMOLED (`#040407`) & deep charcoal (`#0D0E16`), Electric Purple (`#9D7CF8`), Neon Lavender (`#C4A7FF`), Cyan (`#62D8F5`), Soft Blue (`#7AA2F7`), and subtle magenta highlights (`#BB9AF7`) — while keeping all 6 `ThemeMode`s and all 7 original presets intact.
   - Add **`HYPRLAND_NEON`** wallpaper preset (`Phase3Models.kt`).
   - Add lightweight diagonal frosted glass surface brushes and luminous low-alpha top-edge border brushes in `Tokens.kt` (`panelSurfaceGradient`, `glassBorderBrush`, `cardSurfaceBrush`, `dockSurfaceBrush`) — delivering crisp layered depth on every device with zero full-screen `RenderEffect` blur overhead.
   - Upgrade `AnimationEngine.kt` with `HyprlandEasing`, `tileScaleSpec`, `switchSpec`, and refined scale+fade+directional transitions with zero excessive overshoot and strict respect for system reduced motion (`ANIMATOR_DURATION_SCALE == 0f`).
6. **ColorOS 17 / Android 17 Compatibility**:
   - Preserves `enableEdgeToEdge()`, `windowLayoutInDisplayCutoutMode="shortEdges"`, system bar / cutout / IME insets, `singleTask` `onNewIntent` overlay dismissal, OEM-safe intent fallbacks, and dynamic platform refresh-rate pacing (never forces refresh rates or calls undocumented vendor APIs).

---

## 4. Physical Device Verification Checklist (OPPO Reno 15 F 5G · ColorOS 17)

1. Build & install:
   ```bash
   cd android
   ./gradlew clean :app:assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
2. Optional release validation:
   ```bash
   ./gradlew :app:assembleRelease
   ```
3. Reset GPU frame timing stats and exercise flows at 120Hz:
   ```bash
   adb shell dumpsys gfxinfo com.nexus.launcher.debug reset
   # Swipe between Home / Widgets / Favorites, open/scroll App Drawer, toggle Control Center, drag dock & widgets
   adb shell dumpsys gfxinfo com.nexus.launcher.debug framestats
   ```
4. Check for zero `VerifyError`, ANRs, or strict-mode stalls:
   ```bash
   adb logcat -s AndroidRuntime:E ActivityManager:W
   ```
5. Verify refresh-rate switching: leave ColorOS display refresh rate on **Auto select / High** and confirm animations remain smooth as the OS steps between 60Hz and 120Hz when idle vs scrolling.
6. Verify Settings → Themes → **Hyprland end4** & **Cyber Charcoal**, Control Center glass panels, Wallpapers → **Hyprland Neon**, and App Drawer scrolling smoothness with >80 installed apps.
