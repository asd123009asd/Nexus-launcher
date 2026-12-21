import { useRef, useState } from 'react';
import {
  Sliders,
  Palette,
  Home,
  LayoutPanelTop,
  LayoutGrid,
  Boxes,
  Image as ImageIcon,
  Sparkles,
  Hand,
  Bell,
  Gauge,
  ArchiveRestore,
  Info,
  Download,
  Upload,
  RotateCcw,
} from 'lucide-react';
import type {
  AnimationPreset,
  DoubleTapAction,
  IconShape,
  NexusConfig,
  SettingsCategoryId,
  ThemeMode,
} from '../types/nexus';
import { PRESET_ACCENTS } from '../data/catalog';
import { hexToRgba } from '../utils/nexusLogic';

const SETTINGS_CATEGORIES: Array<{
  id: SettingsCategoryId;
  label: string;
  icon: typeof Sliders;
}> = [
  { id: 'general', label: 'General', icon: Sliders },
  { id: 'appearance', label: 'Appearance', icon: Palette },
  { id: 'home', label: 'Home Screen', icon: Home },
  { id: 'dock', label: 'Dock', icon: LayoutPanelTop },
  { id: 'drawer', label: 'Application Drawer', icon: LayoutGrid },
  { id: 'widgets', label: 'Widgets', icon: Boxes },
  { id: 'wallpapers', label: 'Wallpapers', icon: ImageIcon },
  { id: 'animations', label: 'Animations', icon: Sparkles },
  { id: 'gestures', label: 'Gestures', icon: Hand },
  { id: 'notifications', label: 'Notifications', icon: Bell },
  { id: 'performance', label: 'Performance', icon: Gauge },
  { id: 'backup', label: 'Backup & Restore', icon: ArchiveRestore },
  { id: 'about', label: 'About NEXUS', icon: Info },
];

interface WorkspaceSettingsProps {
  config: NexusConfig;
  accent: string;
  canRestorePrevious: boolean;
  onUpdateSection: <K extends Exclude<keyof NexusConfig, 'schemaVersion'>>(
    section: K,
    patch: Partial<NexusConfig[K]>
  ) => void;
  onExportJson: () => void;
  onImportJson: (raw: string) => { ok: true } | { ok: false; error: string };
  onRestorePrevious: () => void;
  onResetDefaults: () => void;
  onOpenWallpapersTab: () => void;
  onOpenWidgetsTab: () => void;
}

export function WorkspaceSettings({
  config,
  accent,
  canRestorePrevious,
  onUpdateSection,
  onExportJson,
  onImportJson,
  onRestorePrevious,
  onResetDefaults,
  onOpenWallpapersTab,
  onOpenWidgetsTab,
}: WorkspaceSettingsProps) {
  const [activeCat, setActiveCat] = useState<SettingsCategoryId>('general');
  const [importMessage, setImportMessage] = useState<{ kind: 'ok' | 'error'; text: string } | null>(null);
  const [confirmReset, setConfirmReset] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);

  const isLight = config.appearance.themeMode === 'light';
  const muted = isLight ? 'text-[#5C6170]' : 'text-[#A3A5B3]';
  const border = isLight ? 'border-black/10' : 'border-white/10';
  const card = isLight ? 'bg-white' : 'bg-[#101116]';

  function handleFileImport(file: File) {
    const reader = new FileReader();
    reader.onload = () => {
      const result = onImportJson(String(reader.result ?? ''));
      if (result.ok) {
        setImportMessage({ kind: 'ok', text: 'Configuration imported and saved locally.' });
      } else {
        setImportMessage({ kind: 'error', text: result.error });
      }
    };
    reader.readAsText(file);
  }

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Settings</h1>
        <p className={`mt-1 text-sm ${muted}`}>
          All 13 categories update the live launcher immediately and persist in local storage.
        </p>
      </div>

      <div className="grid gap-6 lg:grid-cols-[240px_1fr]">
        <nav aria-label="Settings categories" className={`flex flex-row gap-1 overflow-x-auto rounded-2xl border p-2 lg:flex-col lg:self-start ${border} ${card}`}>
          {SETTINGS_CATEGORIES.map((cat) => {
            const Icon = cat.icon;
            const active = activeCat === cat.id;
            return (
              <button
                key={cat.id}
                type="button"
                onClick={() => setActiveCat(cat.id)}
                className="flex shrink-0 items-center gap-2.5 whitespace-nowrap rounded-xl px-3 py-2 text-left text-xs font-medium transition-colors"
                style={{
                  backgroundColor: active ? hexToRgba(accent, 0.16) : 'transparent',
                  color: active ? accent : undefined,
                }}
              >
                <Icon size={14} strokeWidth={1.8} />
                <span>{cat.label}</span>
              </button>
            );
          })}
        </nav>

        <section className={`flex flex-col gap-5 rounded-2xl border p-5 ${border} ${card}`}>
          {activeCat === 'general' && (
            <>
              <SectionHeading title="General" desc="Clock format, pages, and accessibility motion preferences." muted={muted} />
              <ToggleRow
                label="24-hour clock format"
                checked={config.general.clock24Hour}
                accent={accent}
                onChange={(v) => onUpdateSection('general', { clock24Hour: v })}
              />
              <ToggleRow
                label="Show seconds on clock"
                checked={config.general.showSeconds}
                accent={accent}
                onChange={(v) => onUpdateSection('general', { showSeconds: v })}
              />
              <ToggleRow
                label="Reduce motion"
                description="Overrides animation presets to instant transitions."
                checked={config.general.reduceMotion}
                accent={accent}
                onChange={(v) => onUpdateSection('general', { reduceMotion: v })}
              />
              <SliderRow
                label="Home pages"
                value={config.general.homePagesCount}
                min={2}
                max={4}
                display={`${config.general.homePagesCount} pages`}
                onChange={(v) => onUpdateSection('general', { homePagesCount: v })}
                muted={muted}
              />
              <label className="flex flex-col gap-1.5 text-xs">
                <span className="font-medium">Device profile label</span>
                <input
                  type="text"
                  value={config.general.deviceLabel}
                  onChange={(e) => onUpdateSection('general', { deviceLabel: e.target.value })}
                  className={`rounded-xl border bg-transparent px-3 py-2 outline-none ${border}`}
                />
              </label>
            </>
          )}

          {activeCat === 'appearance' && (
            <>
              <SectionHeading title="Appearance" desc="Theme modes, Material You dynamic accents, icon shape, and glass surfaces." muted={muted} />
              <div className="flex flex-col gap-2">
                <span className="text-xs font-medium">Theme mode</span>
                <div className="grid grid-cols-3 gap-2">
                  {(['amoled', 'dark', 'light'] as ThemeMode[]).map((mode) => {
                    const active = config.appearance.themeMode === mode;
                    return (
                      <button
                        key={mode}
                        type="button"
                        onClick={() => onUpdateSection('appearance', { themeMode: mode })}
                        className={`rounded-xl border py-2 text-xs font-medium capitalize ${border}`}
                        style={{
                          backgroundColor: active ? accent : 'transparent',
                          color: active ? '#050507' : undefined,
                          borderColor: active ? accent : undefined,
                        }}
                      >
                        {mode}
                      </button>
                    );
                  })}
                </div>
              </div>
              <ToggleRow
                label="Dynamic color from wallpaper"
                description="Extracts primary and secondary accents from the active wallpaper."
                checked={config.appearance.dynamicColorFromWallpaper}
                accent={accent}
                onChange={(v) => onUpdateSection('appearance', { dynamicColorFromWallpaper: v })}
              />
              <div className="flex flex-col gap-2">
                <span className="text-xs font-medium">Custom accent presets</span>
                <div className="flex flex-wrap gap-2">
                  {PRESET_ACCENTS.map((p) => (
                    <button
                      key={p.name}
                      type="button"
                      onClick={() =>
                        onUpdateSection('appearance', {
                          dynamicColorFromWallpaper: false,
                          primaryAccent: p.primary,
                          secondaryAccent: p.secondary,
                        })
                      }
                      className={`flex items-center gap-2 rounded-xl border px-3 py-1.5 text-xs ${border}`}
                    >
                      <span className="h-3 w-3 rounded-full" style={{ backgroundColor: p.primary }} />
                      {p.name}
                    </button>
                  ))}
                </div>
              </div>
              <div className="flex flex-col gap-2">
                <span className="text-xs font-medium">Icon shape</span>
                <div className="grid grid-cols-4 gap-2">
                  {(['squircle', 'rounded', 'circle', 'square'] as IconShape[]).map((shape) => {
                    const active = config.appearance.iconShape === shape;
                    return (
                      <button
                        key={shape}
                        type="button"
                        onClick={() => onUpdateSection('appearance', { iconShape: shape })}
                        className={`rounded-xl border py-2 text-xs font-medium capitalize ${border}`}
                        style={{
                          backgroundColor: active ? hexToRgba(accent, 0.18) : 'transparent',
                          color: active ? accent : undefined,
                        }}
                      >
                        {shape}
                      </button>
                    );
                  })}
                </div>
              </div>
              <SliderRow
                label="Blur intensity"
                value={config.appearance.blurIntensity}
                min={0}
                max={28}
                display={`${config.appearance.blurIntensity}px`}
                onChange={(v) => onUpdateSection('appearance', { blurIntensity: v })}
                muted={muted}
              />
              <SliderRow
                label="Surface opacity"
                value={Math.round(config.appearance.surfaceOpacity * 100)}
                min={40}
                max={96}
                display={`${Math.round(config.appearance.surfaceOpacity * 100)}%`}
                onChange={(v) => onUpdateSection('appearance', { surfaceOpacity: v / 100 })}
                muted={muted}
              />
              <SliderRow
                label="Corner radius"
                value={config.appearance.cornerRadius}
                min={8}
                max={32}
                display={`${config.appearance.cornerRadius}px`}
                onChange={(v) => onUpdateSection('appearance', { cornerRadius: v })}
                muted={muted}
              />
            </>
          )}

          {activeCat === 'home' && (
            <>
              <SectionHeading title="Home Screen" desc="Status island visibility, hero clock, grid density, and margins." muted={muted} />
              <ToggleRow label="Floating top status island" checked={config.home.showTopStatusIsland} accent={accent} onChange={(v) => onUpdateSection('home', { showTopStatusIsland: v })} />
              <ToggleRow label="Show system summary under top bar" checked={config.home.showSystemInfoInTopBar} accent={accent} onChange={(v) => onUpdateSection('home', { showSystemInfoInTopBar: v })} />
              <ToggleRow label="Show weather summary" checked={config.home.showWeatherSummary} accent={accent} onChange={(v) => onUpdateSection('home', { showWeatherSummary: v })} />
              <ToggleRow label="Show hero clock" checked={config.home.showHeroClock} accent={accent} onChange={(v) => onUpdateSection('home', { showHeroClock: v })} />
              <ToggleRow label="Show search bar" checked={config.home.showSearchBar} accent={accent} onChange={(v) => onUpdateSection('home', { showSearchBar: v })} />
              <ToggleRow label="Show page indicator" checked={config.home.showPageIndicator} accent={accent} onChange={(v) => onUpdateSection('home', { showPageIndicator: v })} />
              <ToggleRow label="Show app labels" checked={config.home.showAppLabels} accent={accent} onChange={(v) => onUpdateSection('home', { showAppLabels: v })} />
              <div className="flex items-center justify-between text-xs">
                <span className="font-medium">Grid columns</span>
                <div className="flex gap-1.5">
                  {([4, 5] as const).map((cols) => (
                    <button
                      key={cols}
                      type="button"
                      onClick={() => onUpdateSection('home', { gridColumns: cols })}
                      className={`rounded-lg border px-3 py-1.5 text-xs font-medium ${border}`}
                      style={{
                        backgroundColor: config.home.gridColumns === cols ? hexToRgba(accent, 0.18) : 'transparent',
                        color: config.home.gridColumns === cols ? accent : undefined,
                      }}
                    >
                      {cols} cols
                    </button>
                  ))}
                </div>
              </div>
              <SliderRow label="Home icon size" value={config.home.iconSize} min={40} max={62} display={`${config.home.iconSize}px`} onChange={(v) => onUpdateSection('home', { iconSize: v })} muted={muted} />
              <SliderRow label="Horizontal padding" value={config.home.homePadding} min={10} max={28} display={`${config.home.homePadding}px`} onChange={(v) => onUpdateSection('home', { homePadding: v })} muted={muted} />
            </>
          )}

          {activeCat === 'dock' && (
            <>
              <SectionHeading title="Dock" desc="Floating glass container geometry, capacity, and labels." muted={muted} />
              <ToggleRow label="Enable floating dock" checked={config.dock.enabled} accent={accent} onChange={(v) => onUpdateSection('dock', { enabled: v })} />
              <ToggleRow label="Show app drawer trigger" checked={config.dock.showDrawerTrigger} accent={accent} onChange={(v) => onUpdateSection('dock', { showDrawerTrigger: v })} />
              <ToggleRow label="Show dock icon labels" checked={config.dock.showLabels} accent={accent} onChange={(v) => onUpdateSection('dock', { showLabels: v })} />
              <SliderRow label="Maximum apps" value={config.dock.maxApps} min={4} max={6} display={`${config.dock.maxApps} apps`} onChange={(v) => onUpdateSection('dock', { maxApps: v as 4 | 5 | 6 })} muted={muted} />
              <SliderRow label="Icon size" value={config.dock.iconSize} min={38} max={56} display={`${config.dock.iconSize}px`} onChange={(v) => onUpdateSection('dock', { iconSize: v })} muted={muted} />
              <SliderRow label="Spacing" value={config.dock.spacing} min={4} max={20} display={`${config.dock.spacing}px`} onChange={(v) => onUpdateSection('dock', { spacing: v })} muted={muted} />
              <SliderRow label="Transparency" value={Math.round(config.dock.opacity * 100)} min={35} max={96} display={`${Math.round(config.dock.opacity * 100)}%`} onChange={(v) => onUpdateSection('dock', { opacity: v / 100 })} muted={muted} />
              <SliderRow label="Corner radius" value={config.dock.cornerRadius} min={10} max={36} display={`${config.dock.cornerRadius}px`} onChange={(v) => onUpdateSection('dock', { cornerRadius: v })} muted={muted} />
            </>
          )}

          {activeCat === 'drawer' && (
            <>
              <SectionHeading title="Application Drawer" desc="Choose fullscreen or floating desktop mode, columns, and sorting." muted={muted} />
              <div className="grid grid-cols-2 gap-2">
                {(['fullscreen', 'floating'] as const).map((mode) => (
                  <button
                    key={mode}
                    type="button"
                    onClick={() => onUpdateSection('drawer', { mode })}
                    className={`rounded-xl border py-2 text-xs font-medium capitalize ${border}`}
                    style={{
                      backgroundColor: config.drawer.mode === mode ? hexToRgba(accent, 0.18) : 'transparent',
                      color: config.drawer.mode === mode ? accent : undefined,
                    }}
                  >
                    {mode} drawer
                  </button>
                ))}
              </div>
              <div className="grid grid-cols-3 gap-2">
                {(['alpha', 'recent', 'category'] as const).map((order) => (
                  <button
                    key={order}
                    type="button"
                    onClick={() => onUpdateSection('drawer', { sortOrder: order })}
                    className={`rounded-xl border py-2 text-xs font-medium capitalize ${border}`}
                    style={{
                      backgroundColor: config.drawer.sortOrder === order ? hexToRgba(accent, 0.18) : 'transparent',
                      color: config.drawer.sortOrder === order ? accent : undefined,
                    }}
                  >
                    Sort: {order}
                  </button>
                ))}
              </div>
              <ToggleRow label="Show category tabs" checked={config.drawer.showCategories} accent={accent} onChange={(v) => onUpdateSection('drawer', { showCategories: v })} />
              <ToggleRow label="Show recent row" checked={config.drawer.showRecentRow} accent={accent} onChange={(v) => onUpdateSection('drawer', { showRecentRow: v })} />
              <ToggleRow label="Auto-focus search keyboard" checked={config.drawer.autoFocusSearch} accent={accent} onChange={(v) => onUpdateSection('drawer', { autoFocusSearch: v })} />
              <SliderRow label="Columns" value={config.drawer.columns} min={4} max={5} display={`${config.drawer.columns} cols`} onChange={(v) => onUpdateSection('drawer', { columns: v as 4 | 5 })} muted={muted} />
            </>
          )}

          {activeCat === 'widgets' && (
            <>
              <SectionHeading title="Widgets" desc="Global widget styling and quick access to the widget placement board." muted={muted} />
              <SliderRow label="Default widget opacity" value={Math.round(config.widgets.globalTransparency * 100)} min={35} max={96} display={`${Math.round(config.widgets.globalTransparency * 100)}%`} onChange={(v) => onUpdateSection('widgets', { globalTransparency: v / 100, items: config.widgets.items.map((w) => ({ ...w, opacity: v / 100 })) })} muted={muted} />
              <SliderRow label="Default widget radius" value={config.widgets.globalRadius} min={8} max={32} display={`${config.widgets.globalRadius}px`} onChange={(v) => onUpdateSection('widgets', { globalRadius: v, items: config.widgets.items.map((w) => ({ ...w, radius: v })) })} muted={muted} />
              <button
                type="button"
                onClick={onOpenWidgetsTab}
                className="w-fit rounded-xl px-4 py-2 text-xs font-semibold"
                style={{ backgroundColor: accent, color: '#050507' }}
              >
                Manage All 10 Widgets
              </button>
            </>
          )}

          {activeCat === 'wallpapers' && (
            <>
              <SectionHeading title="Wallpapers" desc="Scrim dimming and Wallpaper Engine navigation." muted={muted} />
              <SliderRow label="Wallpaper dim overlay" value={Math.round(config.wallpapers.dimAmount * 100)} min={0} max={60} display={`${Math.round(config.wallpapers.dimAmount * 100)}%`} onChange={(v) => onUpdateSection('wallpapers', { dimAmount: v / 100 })} muted={muted} />
              <button
                type="button"
                onClick={onOpenWallpapersTab}
                className="w-fit rounded-xl px-4 py-2 text-xs font-semibold"
                style={{ backgroundColor: accent, color: '#050507' }}
              >
                Open Wallpaper Engine
              </button>
            </>
          )}

          {activeCat === 'animations' && (
            <>
              <SectionHeading title="Animations" desc="Hyprland-inspired spring curves and transition speed." muted={muted} />
              <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
                {(['minimal', 'smooth', 'expressive', 'performance'] as AnimationPreset[]).map((preset) => (
                  <button
                    key={preset}
                    type="button"
                    onClick={() => onUpdateSection('animations', { preset })}
                    className={`rounded-xl border py-2 text-xs font-medium capitalize ${border}`}
                    style={{
                      backgroundColor: config.animations.preset === preset ? hexToRgba(accent, 0.18) : 'transparent',
                      color: config.animations.preset === preset ? accent : undefined,
                    }}
                  >
                    {preset}
                  </button>
                ))}
              </div>
              <SliderRow label="Animation speed" value={Math.round(config.animations.speed * 100)} min={50} max={200} display={`${config.animations.speed.toFixed(1)}x`} onChange={(v) => onUpdateSection('animations', { speed: v / 100 })} muted={muted} />
              <ToggleRow label="Dock spring lift" checked={config.animations.dockSpring} accent={accent} onChange={(v) => onUpdateSection('animations', { dockSpring: v })} />
              <ToggleRow label="Page transitions" checked={config.animations.pageTransitions} accent={accent} onChange={(v) => onUpdateSection('animations', { pageTransitions: v })} />
            </>
          )}

          {activeCat === 'gestures' && (
            <>
              <SectionHeading title="Gestures" desc="Touch gestures tuned to avoid Android system navigation conflicts." muted={muted} />
              <ToggleRow label="Swipe up to open app drawer" checked={config.gestures.swipeUpDrawer} accent={accent} onChange={(v) => onUpdateSection('gestures', { swipeUpDrawer: v })} />
              <ToggleRow label="Swipe down to open control center" checked={config.gestures.swipeDownControlCenter} accent={accent} onChange={(v) => onUpdateSection('gestures', { swipeDownControlCenter: v })} />
              <ToggleRow label="Horizontal swipe between pages" checked={config.gestures.horizontalSwipePages} accent={accent} onChange={(v) => onUpdateSection('gestures', { horizontalSwipePages: v })} />
              <ToggleRow label="Long press for Home customization" checked={config.gestures.longPressEdit} accent={accent} onChange={(v) => onUpdateSection('gestures', { longPressEdit: v })} />
              <label className="flex items-center justify-between gap-4 text-xs">
                <span className="font-medium">Double tap action</span>
                <select
                  value={config.gestures.doubleTapAction}
                  onChange={(e) => onUpdateSection('gestures', { doubleTapAction: e.target.value as DoubleTapAction })}
                  className={`rounded-xl border px-3 py-2 text-xs outline-none ${border} ${card}`}
                >
                  <option value="control_center">Open Control Center</option>
                  <option value="app_drawer">Open App Drawer</option>
                  <option value="notifications">Open Notifications</option>
                  <option value="lock_preview">Lock Screen Preview</option>
                  <option value="none">Disabled</option>
                </select>
              </label>
            </>
          )}

          {activeCat === 'notifications' && (
            <>
              <SectionHeading title="Notifications" desc="Privacy-first local listener settings. Requires explicit consent." muted={muted} />
              <ToggleRow label="Notification listener access" description="Mirrors Android's NotificationListenerService opt-in consent." checked={config.notifications.listenerConsentGranted} accent={accent} onChange={(v) => onUpdateSection('notifications', { listenerConsentGranted: v })} />
              <ToggleRow label="Group notifications by app" checked={config.notifications.groupByApp} accent={accent} onChange={(v) => onUpdateSection('notifications', { groupByApp: v })} />
              <ToggleRow label="Show message previews" checked={config.notifications.showPreviews} accent={accent} onChange={(v) => onUpdateSection('notifications', { showPreviews: v })} />
              <ToggleRow label="Show unread count in top bar" checked={config.notifications.showUnreadCount} accent={accent} onChange={(v) => onUpdateSection('notifications', { showUnreadCount: v })} />
            </>
          )}

          {activeCat === 'performance' && (
            <>
              <SectionHeading title="Performance" desc="Optimize glass blur rendering, memory usage, and fallback modes." muted={muted} />
              <ToggleRow label="Enable background blur" description="Uses RenderEffect on Android 12+ and CSS backdrop-filter in preview." checked={config.performance.enableBlur} accent={accent} onChange={(v) => onUpdateSection('performance', { enableBlur: v })} />
              <ToggleRow label="Cache application icons" checked={config.performance.cacheAppIcons} accent={accent} onChange={(v) => onUpdateSection('performance', { cacheAppIcons: v })} />
              <ToggleRow label="Low-memory blur fallback" description="Disables blur overlays for consistent 60 FPS on lower memory budgets." checked={config.performance.lowMemoryFallback} accent={accent} onChange={(v) => onUpdateSection('performance', { lowMemoryFallback: v })} />
              <ToggleRow label="Limit frame effects" checked={config.performance.limitFrameEffects} accent={accent} onChange={(v) => onUpdateSection('performance', { limitFrameEffects: v })} />
            </>
          )}

          {activeCat === 'backup' && (
            <>
              <SectionHeading title="Backup & Restore" desc="Export your NEXUS configuration to JSON, import a saved backup, or reset defaults." muted={muted} />
              <div className="flex flex-wrap gap-2.5">
                <button
                  type="button"
                  onClick={onExportJson}
                  className="flex items-center gap-2 rounded-xl px-4 py-2 text-xs font-semibold"
                  style={{ backgroundColor: accent, color: '#050507' }}
                >
                  <Download size={14} /> Export JSON
                </button>

                <input
                  ref={fileRef}
                  type="file"
                  accept="application/json,.json"
                  className="hidden"
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) handleFileImport(f);
                    e.target.value = '';
                  }}
                />
                <button
                  type="button"
                  onClick={() => fileRef.current?.click()}
                  className={`flex items-center gap-2 rounded-xl border px-4 py-2 text-xs font-medium ${border}`}
                >
                  <Upload size={14} /> Import JSON
                </button>

                <button
                  type="button"
                  disabled={!canRestorePrevious}
                  onClick={onRestorePrevious}
                  className={`flex items-center gap-2 rounded-xl border px-4 py-2 text-xs font-medium disabled:opacity-40 ${border}`}
                >
                  Restore Previous
                </button>
              </div>

              {importMessage && (
                <p className={`text-xs ${importMessage.kind === 'error' ? 'text-rose-400' : ''}`} style={importMessage.kind === 'ok' ? { color: accent } : undefined}>
                  {importMessage.text}
                </p>
              )}

              <div className={`border-t pt-4 ${border}`}>
                {!confirmReset ? (
                  <button
                    type="button"
                    onClick={() => setConfirmReset(true)}
                    className="flex items-center gap-2 rounded-xl border border-rose-500/30 px-4 py-2 text-xs font-medium text-rose-400 hover:bg-rose-500/10"
                  >
                    <RotateCcw size={13} /> Reset to default
                  </button>
                ) : (
                  <div className="flex flex-wrap items-center gap-3 text-xs">
                    <span>Reset all settings, dock apps, and widgets to default?</span>
                    <button
                      type="button"
                      onClick={() => {
                        onResetDefaults();
                        setConfirmReset(false);
                        setImportMessage({ kind: 'ok', text: 'Restored default configuration.' });
                      }}
                      className="rounded-lg bg-rose-500 px-3 py-1.5 font-semibold text-white"
                    >
                      Confirm reset
                    </button>
                    <button
                      type="button"
                      onClick={() => setConfirmReset(false)}
                      className={`rounded-lg border px-3 py-1.5 ${border}`}
                    >
                      Cancel
                    </button>
                  </div>
                )}
              </div>
            </>
          )}

          {activeCat === 'about' && (
            <>
              <SectionHeading title="About NEXUS" desc="Design language, target hardware specification, and Android export scope." muted={muted} />
              <div className={`divide-y text-xs ${isLight ? 'divide-black/8' : 'divide-white/8'}`}>
                {[
                  ['Product', 'NEXUS Launcher'],
                  ['Phase', 'v1.0.0 · Phase 6 + ColorOS 17 Compatibility (Android Studio export included)'],
                  ['Target Device', 'OPPO Reno 15 F 5G · ColorOS 17 · ARM64 · 8 GB RAM'],
                  ['Android Target', 'Standard Android APIs (compileSdk 36, minSdk 29) · runtime OS detection'],
                  ['Design Influences', 'Hyprland · end4-pC Quickshell · Material 3 Expressive'],
                  ['Persistence', 'Local browser storage here · Jetpack DataStore on Android'],
                  ['Privacy', 'No external telemetry, no cloud tracking, no root required'],
                ].map(([k, v]) => (
                  <div key={k} className="flex flex-wrap items-center justify-between gap-2 py-2.5">
                    <span className={muted}>{k}</span>
                    <span className="font-medium">{v}</span>
                  </div>
                ))}
              </div>
            </>
          )}
        </section>
      </div>
    </div>
  );
}

function SectionHeading({ title, desc, muted }: { title: string; desc: string; muted: string }) {
  return (
    <div className="border-b border-white/8 pb-3">
      <h2 className="text-base font-semibold">{title}</h2>
      <p className={`mt-0.5 text-xs ${muted}`}>{desc}</p>
    </div>
  );
}

function ToggleRow({
  label,
  description,
  checked,
  accent,
  onChange,
}: {
  label: string;
  description?: string;
  checked: boolean;
  accent: string;
  onChange: (value: boolean) => void;
}) {
  return (
    <label className="flex cursor-pointer items-center justify-between gap-4">
      <div className="min-w-0">
        <div className="text-xs font-medium">{label}</div>
        {description && <div className="mt-0.5 text-[11px] opacity-65">{description}</div>}
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        aria-label={label}
        onClick={() => onChange(!checked)}
        className="relative h-6 w-10 shrink-0 rounded-full transition-colors"
        style={{ backgroundColor: checked ? accent : 'rgba(163, 165, 179, 0.28)' }}
      >
        <span
          className="absolute top-1 h-4 w-4 rounded-full bg-white shadow transition-transform"
          style={{ left: checked ? '20px' : '4px' }}
        />
      </button>
    </label>
  );
}

function SliderRow({
  label,
  value,
  min,
  max,
  display,
  onChange,
  muted,
}: {
  label: string;
  value: number;
  min: number;
  max: number;
  display: string;
  onChange: (value: number) => void;
  muted: string;
}) {
  return (
    <label className="flex items-center justify-between gap-4 text-xs">
      <span className="font-medium">{label}</span>
      <div className="flex items-center gap-3">
        <input
          type="range"
          min={min}
          max={max}
          value={value}
          onChange={(e) => onChange(Number(e.target.value))}
          className="nexus-range w-32"
        />
        <span className={`nexus-tabular w-14 text-right font-mono text-[11px] ${muted}`}>{display}</span>
      </div>
    </label>
  );
}
