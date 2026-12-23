import type { AndroidSourceFile } from '../types/nexus';

const RAW_ANDROID_FILES = import.meta.glob<string>(
  [
    '/android/.gitignore',
    '/android/README.md',
    '/android/COLOROS_17_AUDIT.md',
    '/android/DESIGN_FIDELITY_AUDIT.md',
    '/android/PERFORMANCE_AUDIT_PHASE7.md',
    '/android/settings.gradle.kts',
    '/android/build.gradle.kts',
    '/android/gradle.properties',
    '/android/gradle/libs.versions.toml',
    '/android/app/build.gradle.kts',
    '/android/app/proguard-rules.pro',
    '/android/app/src/main/**/*',
  ],
  { query: '?raw', import: 'default', eager: true }
);

const SUMMARY_BY_PATH: Record<string, string> = {
  '.gitignore': 'Excludes Gradle caches, build outputs, local.properties, keystores, and secrets',
  'README.md': 'v1.0.0 QA audit, JDK/SDK requirements, wrapper setup, signing guide & ColorOS 17 checklist',
  'COLOROS_17_AUDIT.md': 'ColorOS 17 compatibility matrix, OEM intent fallbacks, battery guide & device checklist',
  'DESIGN_FIDELITY_AUDIT.md': 'Before/after comparison matrix, root causes, centralized tokens & ColorOS 17 fidelity report',
  'PERFORMANCE_AUDIT_PHASE7.md': 'Phase 7 120Hz performance audit, bottlenecks, GPU/memory fixes, Hyprland visual plan & device profiling commands',
  'settings.gradle.kts': 'Gradle project settings and repository resolution',
  'build.gradle.kts': 'Root Gradle Kotlin DSL plugin declarations',
  'gradle.properties': 'JVM args, AndroidX flags, Kotlin style, and AGP/API 36 compatibility note',
  'gradle/libs.versions.toml': 'Verified version catalog for AGP 8.8.0, Kotlin 2.1.0, Compose BOM 2025.01.01, and DataStore',
  'app/build.gradle.kts': 'v1.0.0 (code 6), API 36, minSdk 29, ARM64, R8 minify, Kotlin 2.1 DSL, optional env/properties signing',
  'app/proguard-rules.pro': 'Hardened R8/ProGuard keep rules for entry points, BroadcastReceiver, enums, and DataStore',
  'app/src/main/AndroidManifest.xml': 'HOME/LAUNCHER filters, adaptive icons, WRITE_SETTINGS + least-privilege permissions, and NotificationListenerService',
  'app/src/main/res/drawable/ic_launcher_background.xml': 'AMOLED adaptive launcher icon background vector',
  'app/src/main/res/drawable/ic_launcher_foreground.xml': 'Geometric NEXUS monogram foreground vector (with safe inset)',
  'app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml': 'Adaptive launcher icon definition (supports Android 13+ themed monochrome)',
  'app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml': 'Round adaptive launcher icon definition',
  'app/src/main/res/values/strings.xml': 'Launcher, Desktop Experience, and Phase 5–6 display strings',
  'app/src/main/res/values/themes.xml': 'Wallpaper-showing transparent theme with API 29–34 edge-to-edge fallback',
  'app/src/main/res/xml/backup_rules.xml': 'DataStore backup rule configuration',
  'app/src/main/res/xml/data_extraction_rules.xml': 'Android 12+ cloud backup and transfer rules',
  'app/src/main/kotlin/com/nexus/launcher/NexusApplication.kt': 'Application singletons with tiered onTrimMemory() LRU cache eviction',
  'app/src/main/kotlin/com/nexus/launcher/MainActivity.kt': 'Edge-to-edge host wiring ThemeEngine, memoized HomeScreenActions (incl. cached icons), WRITE_SETTINGS launcher, and overlays',
  'app/src/main/kotlin/com/nexus/launcher/core/common/DefaultLauncherHelper.kt': 'Detects default HOME role and launches system chooser via RoleManager',
  'app/src/main/kotlin/com/nexus/launcher/core/common/OemCompatibilityHelper.kt': 'OEM-safe intent fallbacks (including ColorOS WRITE_SETTINGS chain) and read-only device detection',
  'app/src/main/kotlin/com/nexus/launcher/core/common/SearchMatcher.kt': 'Vietnamese diacritic-insensitive search normalization, ranked matching, and suggestions',
  'app/src/main/kotlin/com/nexus/launcher/core/permissions/WriteSettingsPermissionManager.kt': 'Lifecycle-aware WRITE_SETTINGS manager (5 states, dynamic packageName, debounced launch, ColorOS fallback)',
  'app/src/main/kotlin/com/nexus/launcher/core/theme/ThemeEngine.kt': 'Centralized ThemeEngine with 6 modes, 9 gallery presets (incl. Hyprland/end4-pC & Cyber Charcoal), and HEX/RGB/HSV codecs',
  'app/src/main/kotlin/com/nexus/launcher/core/motion/AnimationEngine.kt': 'Centralized 120Hz AnimationEngine with HyprlandEasing, tileScaleSpec, switchSpec, and reduced-motion support',
  'app/src/main/kotlin/com/nexus/launcher/core/design/Tokens.kt': 'Centralized tokens plus GPU-friendly frosted glass gradient & luminous border brush helpers',
  'app/src/main/kotlin/com/nexus/launcher/core/design/Type.kt': 'Demo-aligned tabular sans-serif typography scale with 62sp hero clock & NexusMonoStyle',
  'app/src/main/kotlin/com/nexus/launcher/core/design/Theme.kt': 'Material 3 theme provider exposing LocalNexusThemeSpec, LocalNexusAppearance, and LocalNexusMotion',
  'app/src/main/kotlin/com/nexus/launcher/core/design/NexusPrimitives.kt': 'Shared Compose primitives with GPU-only graphicsLayer NexusSwitch, NexusSlider, luminous buttons & close control',
  'app/src/main/kotlin/com/nexus/launcher/core/data/NexusPreferences.kt': 'DataStore persistence (nexus_phase1_prefs) for dock, favorites, hidden apps, search history, and folders',
  'app/src/main/kotlin/com/nexus/launcher/core/data/Phase3Models.kt': 'Immutable models for Quick Settings tiles, widgets, wallpaper presets, extracted palettes, and weather config',
  'app/src/main/kotlin/com/nexus/launcher/core/data/Phase3Preferences.kt': 'DataStore (nexus_phase3_prefs) persisting Control Center layout, widgets, wallpaper history, and palette',
  'app/src/main/kotlin/com/nexus/launcher/core/data/Phase4Models.kt': 'Versioned schema v4 models for HomeLayout, Dock presets, Gestures, and Phase4Settings',
  'app/src/main/kotlin/com/nexus/launcher/core/data/Phase4Preferences.kt': 'DataStore (nexus_phase4_prefs) persisting theme, appearance, layout, dock presets, motion, and gestures',
  'app/src/main/kotlin/com/nexus/launcher/core/data/Phase5Models.kt': 'Versioned schema v5 models for monitoring, notifications, desktop mode, smart search, automation, utilities, and privacy',
  'app/src/main/kotlin/com/nexus/launcher/core/data/Phase5Preferences.kt': 'DataStore (nexus_phase5_prefs) persisting Phase 5 config (never writes notification bodies to disk)',
  'app/src/main/kotlin/com/nexus/launcher/core/data/ConfigBackupRepository.kt': 'SAF JSON backup/restore with schema validation, version warnings, preview, and theme import/export',
  'app/src/main/kotlin/com/nexus/launcher/core/data/AppRepository.kt': 'PackageManager discovery, category mapping, LRU ImageBitmap icon cache, app info intent, and ordered dock',
  'app/src/main/kotlin/com/nexus/launcher/core/data/PackageChangeReceiver.kt': 'BroadcastReceiver refreshing apps and evicting stale icons on install/remove/update',
  'app/src/main/kotlin/com/nexus/launcher/core/data/SystemStatusRepository.kt': 'Real BatteryManager telemetry, RAM/storage, AudioManager, and permission-guarded Settings.System brightness control',
  'app/src/main/kotlin/com/nexus/launcher/core/data/DeviceDiagnostics.kt': 'Runtime OS/SDK/ColorOS & optional integration/permission diagnostics collector (no private IDs)',
  'app/src/main/kotlin/com/nexus/launcher/core/data/SystemMonitorHistory.kt': 'Bounded in-memory historical RAM sampler ring buffer (zero disk writes)',
  'app/src/main/kotlin/com/nexus/launcher/core/data/DynamicColorExtractor.kt': 'Modular pure-Kotlin palette extractor (dominant, accent, secondary, background, surface)',
  'app/src/main/kotlin/com/nexus/launcher/core/data/WallpaperRepository.kt': 'Photo Picker imports, cropping, AMOLED preset rendering, LRU thumbnail cache, and WallpaperManager apply',
  'app/src/main/kotlin/com/nexus/launcher/core/data/WeatherRepository.kt': 'Opt-in Open-Meteo HTTPS weather provider with explicit unconfigured, loading, ready, and error states',
  'app/src/main/kotlin/com/nexus/launcher/core/data/CalendarRepository.kt': 'Upcoming CalendarContract events queried only after runtime READ_CALENDAR grant',
  'app/src/main/kotlin/com/nexus/launcher/core/data/NexusMediaListenerService.kt': 'Optional NotificationListenerService powering MediaSessionManager and local-only Notification Center',
  'app/src/main/kotlin/com/nexus/launcher/core/data/NotificationCenterRepository.kt': 'Volatile in-memory notification feed with redaction, grouping, dismiss, clear, and content intent actions',
  'app/src/main/kotlin/com/nexus/launcher/core/data/MediaControllerRepository.kt': 'Active MediaController metadata, progress/seek, transport capabilities, and bounded LRU album art cache',
  'app/src/main/kotlin/com/nexus/launcher/core/data/SmartSearchRepository.kt': 'Modular local search uniting apps, settings, shortcuts, recent queries, and permission-gated contacts',
  'app/src/main/kotlin/com/nexus/launcher/core/desktop/DesktopModeManager.kt': 'External display detector (DisplayManager.DisplayListener) and Presentation lifecycle manager',
  'app/src/main/kotlin/com/nexus/launcher/core/desktop/NexusDesktopPresentation.kt': 'Secondary-display desktop shell with keyboard (Arrow/Enter/Esc) and mouse navigation',
  'app/src/main/kotlin/com/nexus/launcher/core/plugins/NexusPlugin.kt': 'Modular extension interface with metadata, config validation, and lifecycle states',
  'app/src/main/kotlin/com/nexus/launcher/core/plugins/NexusPluginManager.kt': 'Safe lifecycle manager for trusted built-in modules only (blocks arbitrary dynamic code)',
  'app/src/main/kotlin/com/nexus/launcher/core/automation/AutomationEngine.kt': 'Deterministic rule evaluator with time/battery triggers, dry-run preview, and priority conflict resolution',
  'app/src/main/kotlin/com/nexus/launcher/core/widgets/AppWidgetHostManager.kt': 'Native Android AppWidgetHost & AppWidgetManager wrapper for picking, binding, resizing, and deleting widgets',
  'app/src/main/kotlin/com/nexus/launcher/feature/home/HomeViewModel.kt': 'Unified @Immutable Phase 1–7 StateFlow manager with IO-offloaded polling and background Job cancellation',
  'app/src/main/kotlin/com/nexus/launcher/feature/home/HomeScreenActions.kt': '@Immutable action group contracts decomposing HomeScreen callbacks (incl. synchronous icon cache lookup)',
  'app/src/main/kotlin/com/nexus/launcher/feature/home/HomeScreen.kt': 'Modular 3-page HorizontalPager shell with hoisted formatters, memoized glass brushes, and cached icons',
  'app/src/main/kotlin/com/nexus/launcher/feature/home/components/FloatingStatusBar.kt': 'Floating Hyprland-style glass top islands with luminous hairline borders for notifications and status',
  'app/src/main/kotlin/com/nexus/launcher/feature/home/components/DefaultLauncherCard.kt': 'Conditional prompt to set NEXUS as default Android Home app',
  'app/src/main/kotlin/com/nexus/launcher/feature/home/components/FloatingDock.kt': 'Keyed glass dock with GPU-only graphicsLayer drag/press scaling, conditional shadows, and luminous border',
  'app/src/main/kotlin/com/nexus/launcher/feature/home/components/HomeEditSheet.kt': 'Live dock geometry and drawer grid customization sheet',
  'app/src/main/kotlin/com/nexus/launcher/feature/appdrawer/AppDrawerOverlay.kt': 'Full-screen App Drawer with narrowed remember keys, Lazy contentTypes, synchronous icon cache & glass search',
  'app/src/main/kotlin/com/nexus/launcher/feature/controlcenter/ControlCenterSheet.kt': 'Floating end4-pC Control Center with frosted glass brushes, luminous borders, and GPU press tiles',
  'app/src/main/kotlin/com/nexus/launcher/feature/monitor/SystemMonitorOverlay.kt': 'Dedicated System Monitor with ACTUAL/ESTIMATE/UNAVAILABLE badges, RAM history chart, storage bar, and CPU/battery info',
  'app/src/main/kotlin/com/nexus/launcher/feature/notifications/NotificationCenterOverlay.kt': 'Privacy-first glass Notification Center with hoisted DateTimeFormatter, consent, redaction, and grouping',
  'app/src/main/kotlin/com/nexus/launcher/feature/media/MediaCenterOverlay.kt': 'Desktop-inspired Media Center with memoized album art ImageBitmap, glowing active border, and seek controls',
  'app/src/main/kotlin/com/nexus/launcher/feature/media/FloatingMiniPlayer.kt': 'Compact Home Screen floating mini-player component',
  'app/src/main/kotlin/com/nexus/launcher/feature/desktop/DesktopModeOverlay.kt': 'External display status dashboard, Presentation launch controls, input guide, and compatibility notes',
  'app/src/main/kotlin/com/nexus/launcher/feature/utilities/FloatingUtilitiesLayer.kt': 'In-launcher floating glass utility chips with active accent highlights (avoids SYSTEM_ALERT_WINDOW)',
  'app/src/main/kotlin/com/nexus/launcher/feature/widgets/BuiltInWidgets.kt': 'Built-in widgets with hoisted DateTimeFormatters, precomputed analog trig tables, and memoized album art',
  'app/src/main/kotlin/com/nexus/launcher/feature/widgets/WidgetBoard.kt': '2-column widget board with GPU-only drag scale/elevation feedback and Hyprland frosted glass cards',
  'app/src/main/kotlin/com/nexus/launcher/feature/wallpaper/WallpaperEngineSheet.kt': 'Wallpaper Engine browser with AMOLED/Hyprland presets, Photo Picker, crop modes, and palette preview',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/SettingsCenterOverlay.kt': 'Desktop-inspired Settings Center with SettingsCenterData/Actions holders, search, and Phase 4–6 navigation',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/SettingsComponents.kt': 'Reusable theme-aware glass cards, sliders, GPU switches, and luminous option chips',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/ThemeGallerySection.kt': 'Theme Gallery with 6 modes, 9 presets, manual override lock, HEX/RGB/hue editor, and JSON import/export',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/AppearanceEditorSection.kt': 'Live glass preview with opacity, blur, dimming, shapes, shadow, elevation, and typography controls',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/LayoutAndDockEditors.kt': 'Home Grid editor with live preview + 5 editable Dock presets and geometry controls',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/MotionGestureBackupSections.kt': 'Animation presets, Gesture action/app mapper, SAF Backup/Restore preview dialog, and Reset',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/Phase5SettingsSections.kt': 'Built-in Plugins, Automation Rules + preview/conflicts, Floating Utilities, and Privacy & Permissions',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/ModifySystemSettingsCard.kt': 'React-matched WRITE_SETTINGS permission card with 5 lifecycle states & ColorOS manual navigation guide',
  'app/src/main/kotlin/com/nexus/launcher/feature/settings/DiagnosticsSettingsSection.kt': 'Device Info, Diagnostics status list & user-controlled ColorOS battery/auto-start troubleshooting guide',
};

function detectLanguage(path: string): AndroidSourceFile['language'] {
  if (path.endsWith('.kt')) return 'kotlin';
  if (path.endsWith('.xml')) return 'xml';
  if (path.endsWith('.kts')) return 'gradle';
  if (path.endsWith('.toml')) return 'toml';
  return 'markdown';
}

const ORDERED_PATHS = Object.keys(SUMMARY_BY_PATH);

export const ANDROID_PHASE1_FILES: AndroidSourceFile[] = Object.entries(RAW_ANDROID_FILES)
  .map(([fullPath, content]) => {
    const relPath = fullPath.replace(/^\/android\//, '');
    return {
      path: relPath,
      phase: 'Phase 6' as const,
      language: detectLanguage(relPath),
      summary: SUMMARY_BY_PATH[relPath] ?? 'NEXUS Launcher Android project file',
      content,
    };
  })
  .sort((a, b) => {
    const idxA = ORDERED_PATHS.indexOf(a.path);
    const idxB = ORDERED_PATHS.indexOf(b.path);
    if (idxA === -1 && idxB === -1) return a.path.localeCompare(b.path);
    if (idxA === -1) return 1;
    if (idxB === -1) return -1;
    return idxA - idxB;
  });
