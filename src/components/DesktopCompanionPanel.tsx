import {
  Bell,
  LayoutGrid,
  Maximize2,
  SlidersHorizontal,
  PenLine,
  Lock,
} from 'lucide-react';
import type { NexusConfig, NexusWallpaper, ThemeMode } from '../types/nexus';
import { PRESET_ACCENTS } from '../data/catalog';
import { hexToRgba } from '../utils/nexusLogic';

interface DesktopCompanionProps {
  config: NexusConfig;
  wallpapers: NexusWallpaper[];
  accent: string;
  currentPage: number;
  onChangeTheme: (mode: ThemeMode) => void;
  onSelectWallpaper: (wp: NexusWallpaper) => void;
  onSelectAccent: (primary: string, secondary: string) => void;
  onUpdateDock: (patch: Partial<NexusConfig['dock']>) => void;
  onOpenDrawer: () => void;
  onOpenControlCenter: () => void;
  onOpenNotifications: () => void;
  onOpenEdit: () => void;
  onOpenLock: () => void;
  onToggleFullscreen: () => void;
  onChangePage: (page: number) => void;
}

export function DesktopCompanionPanel({
  config,
  wallpapers,
  accent,
  currentPage,
  onChangeTheme,
  onSelectWallpaper,
  onSelectAccent,
  onUpdateDock,
  onOpenDrawer,
  onOpenControlCenter,
  onOpenNotifications,
  onOpenEdit,
  onOpenLock,
  onToggleFullscreen,
  onChangePage,
}: DesktopCompanionProps) {
  const isLight = config.appearance.themeMode === 'light';
  const muted = isLight ? 'text-[#5C6170]' : 'text-[#A3A5B3]';
  const border = isLight ? 'border-black/10' : 'border-white/10';
  const card = isLight ? 'bg-white' : 'bg-[#101116]';

  return (
    <aside className="flex flex-col gap-4">
      <div className="flex flex-col gap-1.5">
        <div className={`text-xs font-medium ${muted}`}>
          OPPO Reno 15 F 5G · Android 16 · ARM64
        </div>
        <h1 className="text-balance text-[28px] font-semibold tracking-tight leading-[1.15]">
          Desktop-shell calm for AMOLED mobile
        </h1>
        <p className={`max-w-xl text-sm leading-relaxed ${muted}`}>
          Interact directly with the launcher canvas: swipe between pages, open the floating dock drawer, adjust end4-pC quick controls, or export the v1.0.0 Kotlin project for Android Studio.
        </p>
      </div>

      {/* Direct Launcher Actions */}
      <div className={`flex flex-col gap-3 rounded-2xl border p-4 ${border} ${card}`}>
        <div className="flex items-center justify-between">
          <span className="text-xs font-semibold">Quick Shell Controls</span>
          <button
            type="button"
            onClick={onToggleFullscreen}
            className="flex items-center gap-1.5 text-xs font-medium transition-opacity hover:opacity-80"
            style={{ color: accent }}
          >
            <Maximize2 size={13} /> Expand fullscreen
          </button>
        </div>

        <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
          {[
            { label: 'App Drawer', icon: LayoutGrid, action: onOpenDrawer },
            { label: 'Control Center', icon: SlidersHorizontal, action: onOpenControlCenter },
            { label: 'Notifications', icon: Bell, action: onOpenNotifications },
            { label: 'Customize Home', icon: PenLine, action: onOpenEdit },
            { label: 'Lock Preview', icon: Lock, action: onOpenLock },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.label}
                type="button"
                onClick={item.action}
                className={`flex min-h-[42px] items-center gap-2 rounded-xl border px-3 text-xs font-medium transition-colors ${border} ${
                  isLight ? 'hover:bg-black/5' : 'hover:bg-white/6'
                }`}
              >
                <Icon size={14} style={{ color: accent }} strokeWidth={1.8} />
                <span className="truncate">{item.label}</span>
              </button>
            );
          })}
        </div>

        <div className={`flex items-center justify-between border-t pt-3 text-xs ${border}`}>
          <span className={muted}>Home Page</span>
          <div className="flex items-center gap-1">
            {Array.from({ length: config.general.homePagesCount }).map((_, idx) => {
              const active = idx === currentPage;
              return (
                <button
                  key={idx}
                  type="button"
                  onClick={() => onChangePage(idx)}
                  className="nexus-tabular rounded-lg px-2.5 py-1 text-xs font-medium transition-colors"
                  style={{
                    backgroundColor: active ? hexToRgba(accent, 0.18) : 'transparent',
                    color: active ? accent : undefined,
                  }}
                >
                  {idx + 1}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Live Theme & Palette */}
      <div className={`flex flex-col gap-4 rounded-2xl border p-4 ${border} ${card}`}>
        <div className="flex items-center justify-between">
          <span className="text-xs font-semibold">Theme & Accent</span>
          <span className={`font-mono text-[11px] ${muted}`}>{accent}</span>
        </div>

        <div className={`grid grid-cols-3 gap-1 rounded-xl p-1 ${isLight ? 'bg-black/5' : 'bg-white/5'}`}>
          {(['amoled', 'dark', 'light'] as ThemeMode[]).map((mode) => {
            const active = config.appearance.themeMode === mode;
            return (
              <button
                key={mode}
                type="button"
                onClick={() => onChangeTheme(mode)}
                className="rounded-lg py-1.5 text-xs font-medium capitalize transition-colors"
                style={{
                  backgroundColor: active ? accent : 'transparent',
                  color: active ? '#050507' : undefined,
                }}
              >
                {mode}
              </button>
            );
          })}
        </div>

        <div className="grid grid-cols-6 gap-2">
          {PRESET_ACCENTS.map((preset) => {
            const selected = !config.appearance.dynamicColorFromWallpaper && config.appearance.primaryAccent.toLowerCase() === preset.primary.toLowerCase();
            return (
              <button
                key={preset.name}
                type="button"
                onClick={() => onSelectAccent(preset.primary, preset.secondary)}
                title={preset.name}
                aria-label={`Select ${preset.name} accent`}
                className={`h-8 rounded-xl border transition-transform hover:scale-105 ${
                  selected ? 'ring-2 ring-offset-2 ring-offset-[#101116]' : border
                }`}
                style={{
                  backgroundColor: preset.primary,
                }}
              />
            );
          })}
        </div>

        <div className={`flex flex-col gap-2 border-t pt-3 ${border}`}>
          <span className={`text-xs ${muted}`}>AMOLED Wallpapers</span>
          <div className="grid grid-cols-5 gap-2">
            {wallpapers.slice(0, 5).map((wp) => {
              const active = config.wallpapers.activeId === wp.id;
              return (
                <button
                  key={wp.id}
                  type="button"
                  onClick={() => onSelectWallpaper(wp)}
                  aria-label={`Apply ${wp.title} wallpaper`}
                  className="group relative aspect-[9/14] overflow-hidden rounded-xl border transition-transform hover:scale-[1.03]"
                  style={{
                    borderColor: active ? accent : isLight ? 'rgba(17,19,26,0.12)' : 'rgba(255,255,255,0.1)',
                  }}
                >
                  {wp.src ? (
                    <img
                      src={wp.src}
                      alt={wp.title}
                      referrerPolicy="no-referrer"
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    <div className="h-full w-full" style={{ background: wp.cssBackground }} />
                  )}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Live Dock Controls */}
      <div className={`flex flex-col gap-3 rounded-2xl border p-4 ${border} ${card}`}>
        <span className="text-xs font-semibold">Dock Geometry</span>
        <label className="flex items-center justify-between gap-4 text-xs">
          <span className={muted}>Icon Size</span>
          <div className="flex items-center gap-3">
            <input
              type="range"
              min={38}
              max={56}
              value={config.dock.iconSize}
              onChange={(e) => onUpdateDock({ iconSize: Number(e.target.value) })}
              className="nexus-range w-32"
            />
            <span className="nexus-tabular w-9 text-right font-mono text-[11px]">{config.dock.iconSize}px</span>
          </div>
        </label>
        <label className="flex items-center justify-between gap-4 text-xs">
          <span className={muted}>Corner Radius</span>
          <div className="flex items-center gap-3">
            <input
              type="range"
              min={10}
              max={36}
              value={config.dock.cornerRadius}
              onChange={(e) => onUpdateDock({ cornerRadius: Number(e.target.value) })}
              className="nexus-range w-32"
            />
            <span className="nexus-tabular w-9 text-right font-mono text-[11px]">{config.dock.cornerRadius}px</span>
          </div>
        </label>
        <label className="flex items-center justify-between gap-4 text-xs">
          <span className={muted}>Glass Opacity</span>
          <div className="flex items-center gap-3">
            <input
              type="range"
              min={35}
              max={96}
              value={Math.round(config.dock.opacity * 100)}
              onChange={(e) => onUpdateDock({ opacity: Number(e.target.value) / 100 })}
              className="nexus-range w-32"
            />
            <span className="nexus-tabular w-9 text-right font-mono text-[11px]">{Math.round(config.dock.opacity * 100)}%</span>
          </div>
        </label>
      </div>
    </aside>
  );
}
