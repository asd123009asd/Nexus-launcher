import { useRef, useState } from 'react';
import {
  BatteryCharging,
  BatteryFull,
  Bell,
  CloudSun,
  Folder,
  LayoutGrid,
  Lock,
  Search,
  SlidersHorizontal,
  Wifi,
  X,
} from 'lucide-react';
import type {
  MusicTrack,
  NexusApp,
  NexusConfig,
  NexusFolder,
  NexusNotification,
  NexusWallpaper,
  SystemState,
  ThemeMode,
} from '../types/nexus';
import { formatClock, hexToRgba } from '../utils/nexusLogic';
import { AppGlyph } from './AppGlyph';
import { NexusWidgetCard } from './NexusWidgets';
import { ControlCenterOverlay } from './ControlCenterOverlay';
import { AppDrawerOverlay } from './AppDrawerOverlay';
import { NotificationOverlay } from './NotificationOverlay';

interface PhoneLauncherProps {
  apps: NexusApp[];
  config: NexusConfig;
  wallpaper: NexusWallpaper;
  accent: string;
  now: Date;
  system: SystemState;
  track: MusicTrack;
  notifications: NexusNotification[];
  currentPage: number;
  drawerOpen: boolean;
  controlCenterOpen: boolean;
  notificationsOpen: boolean;
  editMode: boolean;
  lockPreview: boolean;
  fullscreen?: boolean;
  launchToast: string | null;
  onPageChange: (page: number) => void;
  onSetDrawerOpen: (open: boolean) => void;
  onSetControlCenterOpen: (open: boolean) => void;
  onSetNotificationsOpen: (open: boolean) => void;
  onSetEditMode: (editing: boolean) => void;
  onSetLockPreview: (locked: boolean) => void;
  onLaunchApp: (app: NexusApp) => void;
  onToggleDock: (appId: string) => void;
  onToggleFavorite: (appId: string) => void;
  onToggleHomeApp: (appId: string) => void;
  onToggleSystem: (key: 'wifi' | 'bluetooth' | 'airplaneMode' | 'charging') => void;
  onChangeSystemNumber: (key: 'brightness' | 'volume', value: number) => void;
  onChangeTheme: (mode: ThemeMode) => void;
  onUpdateAppearance: (patch: Partial<NexusConfig['appearance']>) => void;
  onUpdateAnimationSpeed: (speed: number) => void;
  onTogglePlay: () => void;
  onNextTrack: () => void;
  onPrevTrack: () => void;
  onNoteChange: (text: string) => void;
  onOpenSettings: () => void;
  onGrantNotifConsent: () => void;
  onRevokeNotifConsent: () => void;
  onDismissNotif: (id: string) => void;
  onClearNotifs: () => void;
  onGoToWallpapers: () => void;
  onGoToWidgets: () => void;
}

export function PhoneLauncher({
  apps,
  config,
  wallpaper,
  accent,
  now,
  system,
  track,
  notifications,
  currentPage,
  drawerOpen,
  controlCenterOpen,
  notificationsOpen,
  editMode,
  lockPreview,
  fullscreen = false,
  launchToast,
  onPageChange,
  onSetDrawerOpen,
  onSetControlCenterOpen,
  onSetNotificationsOpen,
  onSetEditMode,
  onSetLockPreview,
  onLaunchApp,
  onToggleDock,
  onToggleFavorite,
  onToggleHomeApp,
  onToggleSystem,
  onChangeSystemNumber,
  onChangeTheme,
  onUpdateAppearance,
  onUpdateAnimationSpeed,
  onTogglePlay,
  onNextTrack,
  onPrevTrack,
  onNoteChange,
  onOpenSettings,
  onGrantNotifConsent,
  onRevokeNotifConsent,
  onDismissNotif,
  onClearNotifs,
  onGoToWallpapers,
  onGoToWidgets,
}: PhoneLauncherProps) {
  const [openFolder, setOpenFolder] = useState<NexusFolder | null>(null);
  const pointerStartRef = useRef<{ x: number; y: number } | null>(null);
  const lastTapRef = useRef<number>(0);

  const isLight = config.appearance.themeMode === 'light';
  const blurEnabled = config.performance.enableBlur && !config.performance.lowMemoryFallback;
  const clock = formatClock(now, config.general.clock24Hour, config.general.showSeconds);

  const dockApps = config.dock.appIds
    .slice(0, config.dock.maxApps)
    .map((id) => apps.find((a) => a.id === id))
    .filter((a): a is NexusApp => Boolean(a));

  const pageWidgets = config.widgets.items.filter(
    (w) => w.visible && w.page === currentPage
  );

  const pageFolders = config.home.folders.filter((f) => f.page === currentPage);

  const homeAppsForPage =
    currentPage === 1
      ? config.home.homeAppIds
          .map((id) => apps.find((a) => a.id === id))
          .filter((a): a is NexusApp => Boolean(a))
      : [];

  const unreadCount = notifications.filter((n) => n.unread).length;
  const brightnessFilter = `brightness(${Math.max(0.55, system.brightness / 100)})`;

  const glassBg = isLight
    ? `rgba(255, 255, 255, ${Math.max(0.68, config.appearance.surfaceOpacity)})`
    : hexToRgba('#101116', Math.max(0.42, config.appearance.surfaceOpacity));

  const dockBg = isLight
    ? `rgba(255, 255, 255, ${Math.max(0.7, config.dock.opacity)})`
    : hexToRgba('#101116', Math.max(0.42, config.dock.opacity));

  const borderColor = isLight ? 'rgba(17, 19, 26, 0.1)' : 'rgba(245, 245, 250, 0.1)';
  const textPrimary = isLight ? '#11131A' : '#F5F5FA';
  const textMuted = isLight ? '#5C6170' : '#A3A5B3';

  function handlePointerDown(e: React.PointerEvent<HTMLDivElement>) {
    pointerStartRef.current = { x: e.clientX, y: e.clientY };
  }

  function handlePointerUp(e: React.PointerEvent<HTMLDivElement>) {
    const start = pointerStartRef.current;
    pointerStartRef.current = null;
    if (!start || drawerOpen || controlCenterOpen || notificationsOpen || openFolder) return;

    const dx = e.clientX - start.x;
    const dy = e.clientY - start.y;

    if (Math.abs(dx) > 58 && Math.abs(dx) > Math.abs(dy) && config.gestures.horizontalSwipePages) {
      if (dx < 0 && currentPage < config.general.homePagesCount - 1) {
        onPageChange(currentPage + 1);
      } else if (dx > 0 && currentPage > 0) {
        onPageChange(currentPage - 1);
      }
      return;
    }

    if (dy < -64 && Math.abs(dy) > Math.abs(dx) && config.gestures.swipeUpDrawer) {
      onSetDrawerOpen(true);
      return;
    }

    if (dy > 64 && Math.abs(dy) > Math.abs(dx) && config.gestures.swipeDownControlCenter) {
      onSetControlCenterOpen(true);
    }
  }

  function handleCanvasClick(e: React.MouseEvent<HTMLDivElement>) {
    if (e.target !== e.currentTarget) return;
    const nowMs = Date.now();
    if (nowMs - lastTapRef.current < 320) {
      switch (config.gestures.doubleTapAction) {
        case 'control_center':
          onSetControlCenterOpen(true);
          break;
        case 'app_drawer':
          onSetDrawerOpen(true);
          break;
        case 'notifications':
          onSetNotificationsOpen(true);
          break;
        case 'lock_preview':
          onSetLockPreview(true);
          break;
        default:
          break;
      }
    }
    lastTapRef.current = nowMs;
  }

  return (
    <div
      data-testid="nexus-phone-shell"
      className={`relative flex flex-col overflow-hidden select-none transition-all duration-300 ${
        fullscreen
          ? 'h-full w-full rounded-none border-0'
          : 'mx-auto h-[min(770px,calc(100vh-104px))] min-h-[600px] w-full max-w-[388px] rounded-[40px] border border-white/15 shadow-[0_28px_80px_rgba(0,0,0,0.72)] max-sm:h-[100dvh] max-sm:max-w-none max-sm:rounded-none max-sm:border-0'
      }`}
      style={{
        backgroundColor: isLight ? '#F3F4F8' : '#050507',
        filter: brightnessFilter,
      }}
      onPointerDown={handlePointerDown}
      onPointerUp={handlePointerUp}
      onClick={handleCanvasClick}
    >
      {/* Wallpaper Layer */}
      <div className="pointer-events-none absolute inset-0 overflow-hidden">
        {wallpaper.src ? (
          <img
            src={wallpaper.src}
            alt={wallpaper.title}
            referrerPolicy="no-referrer"
            className="h-full w-full object-cover"
          />
        ) : (
          <div
            className="h-full w-full"
            style={{ background: wallpaper.cssBackground ?? '#050507' }}
          />
        )}
        <div
          className="absolute inset-0"
          style={{
            backgroundColor: isLight
              ? `rgba(243, 244, 248, ${Math.min(0.84, 0.48 + config.wallpapers.dimAmount * 0.4)})`
              : `rgba(5, 5, 7, ${config.wallpapers.dimAmount})`,
          }}
        />
      </div>

      {/* Camera cutout dot for device bezel mode */}
      {!fullscreen && (
        <div className="pointer-events-none relative z-20 hidden justify-center pt-2.5 sm:flex">
          <div className="h-3.5 w-3.5 rounded-full bg-black ring-1 ring-white/10" />
        </div>
      )}

      {/* Top Floating Status Island */}
      {config.home.showTopStatusIsland && (
        <div
          className="relative z-20 flex items-center justify-between gap-2 pt-2.5 pb-1"
          style={{ paddingLeft: `${config.home.homePadding}px`, paddingRight: `${config.home.homePadding}px` }}
        >
          <button
            type="button"
            onClick={() => onSetNotificationsOpen(true)}
            aria-label="Open notification dashboard"
            className="flex min-h-[34px] items-center gap-2 border px-3 text-[11px] font-medium transition-colors"
            style={{
              borderRadius: `${Math.min(20, config.appearance.cornerRadius)}px`,
              backgroundColor: glassBg,
              borderColor,
              color: textPrimary,
              backdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity}px)` : undefined,
            }}
          >
            <span className="nexus-tabular font-mono">{clock.time}</span>
            <span style={{ color: textMuted }}>·</span>
            <span style={{ color: textMuted }}>{clock.dateShort}</span>
            {config.notifications.showUnreadCount && unreadCount > 0 && (
              <>
                <span style={{ color: textMuted }}>·</span>
                <Bell size={11} style={{ color: accent }} />
                <span className="nexus-tabular" style={{ color: accent }}>{unreadCount}</span>
              </>
            )}
          </button>

          <button
            type="button"
            onClick={() => onSetControlCenterOpen(true)}
            aria-label="Open control center"
            className="flex min-h-[34px] items-center gap-2 border px-3 text-[11px] font-medium transition-colors"
            style={{
              borderRadius: `${Math.min(20, config.appearance.cornerRadius)}px`,
              backgroundColor: glassBg,
              borderColor,
              color: textPrimary,
              backdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity}px)` : undefined,
            }}
          >
            {config.home.showWeatherSummary && (
              <span className="flex items-center gap-1" style={{ color: textMuted }}>
                <CloudSun size={12} style={{ color: accent }} />
                <span className="nexus-tabular">29°</span>
              </span>
            )}
            {system.wifi && <Wifi size={12} style={{ color: textPrimary }} />}
            <span className="flex items-center gap-1 nexus-tabular font-mono">
              {system.charging ? (
                <BatteryCharging size={13} style={{ color: accent }} />
              ) : (
                <BatteryFull size={13} style={{ color: accent }} />
              )}
              {system.batteryLevel}%
            </span>
          </button>
        </div>
      )}

      {config.home.showSystemInfoInTopBar && (
        <div
          className="relative z-20 pt-0.5 text-center font-mono text-[10px]"
          style={{ color: textMuted }}
        >
          RAM 5.2/8 GB · ARM64 · Android 16 · {config.widgets.city}
        </div>
      )}

      {/* Home Canvas */}
      <div
        className="relative z-10 flex flex-1 flex-col justify-between overflow-y-auto py-4"
        style={{ paddingLeft: `${config.home.homePadding}px`, paddingRight: `${config.home.homePadding}px` }}
        onContextMenu={(e) => {
          if (config.gestures.longPressEdit) {
            e.preventDefault();
            onSetEditMode(true);
          }
        }}
      >
        {/* Page 0 Hero Clock & Search */}
        {currentPage === 0 ? (
          <div className="flex flex-col gap-5 pt-4">
            {config.home.showHeroClock && (
              <div className="anim-enter flex flex-col">
                <div
                  className="nexus-tabular font-semibold tracking-tight leading-none"
                  style={{
                    fontSize: fullscreen ? 'clamp(4rem, 7vw, 6.25rem)' : '3.85rem',
                    color: textPrimary,
                  }}
                >
                  {clock.time}
                  {clock.period && (
                    <span className="ml-2 text-lg font-medium" style={{ color: textMuted }}>
                      {clock.period}
                    </span>
                  )}
                </div>
                <div className="mt-2 flex items-center gap-2 text-sm" style={{ color: textMuted }}>
                  <span>{clock.dateFull}</span>
                  <span aria-hidden="true">·</span>
                  <span style={{ color: accent }}>29° {config.widgets.city}</span>
                </div>
              </div>
            )}

            {config.home.showSearchBar && (
              <button
                type="button"
                onClick={() => onSetDrawerOpen(true)}
                aria-label="Search applications"
                className="flex min-h-[46px] w-full items-center justify-between gap-2.5 border px-4 text-left text-xs transition-transform active:scale-[0.99]"
                style={{
                  borderRadius: `${Math.min(24, config.appearance.cornerRadius)}px`,
                  backgroundColor: glassBg,
                  borderColor,
                  color: textMuted,
                  backdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity}px)` : undefined,
                }}
              >
                <span className="flex items-center gap-2.5">
                  <Search size={15} style={{ color: accent }} />
                  Search apps, shortcuts, settings
                </span>
                <span className="font-mono text-[10px] opacity-70">/</span>
              </button>
            )}
          </div>
        ) : (
          <div className="flex flex-col gap-3 pt-1">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium" style={{ color: textMuted }}>
                {currentPage === 1 ? 'Workspace & Apps' : 'System & Controls'}
              </span>
              <span className="nexus-tabular font-mono text-[10px]" style={{ color: accent }}>
                Page {currentPage + 1} / {config.general.homePagesCount}
              </span>
            </div>

            {/* Folders and Home Grid Apps on Page 1 */}
            {(homeAppsForPage.length > 0 || pageFolders.length > 0) && (
              <div
                className="grid gap-x-2 gap-y-3"
                style={{ gridTemplateColumns: `repeat(${config.home.gridColumns}, minmax(0, 1fr))` }}
              >
                {pageFolders.map((folder) => (
                  <button
                    key={folder.id}
                    type="button"
                    onClick={() => setOpenFolder(folder)}
                    className="flex flex-col items-center gap-1.5 rounded-2xl py-1 transition-transform active:scale-95"
                  >
                    <span
                      className="flex items-center justify-center border"
                      style={{
                        width: `${config.home.iconSize}px`,
                        height: `${config.home.iconSize}px`,
                        borderRadius: '18px',
                        backgroundColor: glassBg,
                        borderColor,
                        color: accent,
                        backdropFilter: blurEnabled ? 'blur(14px)' : undefined,
                      }}
                    >
                      <Folder size={22} strokeWidth={1.7} />
                    </span>
                    {config.home.showAppLabels && (
                      <span className="max-w-full truncate text-[10px] font-medium" style={{ color: textPrimary }}>
                        {folder.name}
                      </span>
                    )}
                  </button>
                ))}

                {homeAppsForPage.map((app) => (
                  <button
                    key={app.id}
                    type="button"
                    onClick={() => onLaunchApp(app)}
                    className="flex flex-col items-center gap-1.5 rounded-2xl py-1 transition-transform active:scale-95"
                  >
                    <AppGlyph
                      icon={app.icon}
                      tint={app.tint}
                      size={config.home.iconSize}
                      shape={config.appearance.iconShape}
                      themeMode={config.appearance.themeMode}
                    />
                    {config.home.showAppLabels && (
                      <span className="max-w-full truncate text-[10px] font-medium" style={{ color: textPrimary }}>
                        {app.name}
                      </span>
                    )}
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {/* Widgets Grid */}
        <div className="mt-auto flex flex-col gap-2.5 pt-4">
          {pageWidgets.length > 0 && (
            <div className="grid grid-cols-2 gap-2.5">
              {pageWidgets.map((w) => (
                <NexusWidgetCard
                  key={w.id}
                  widget={w}
                  config={config}
                  now={now}
                  system={system}
                  track={track}
                  accent={accent}
                  onTogglePlay={onTogglePlay}
                  onNextTrack={onNextTrack}
                  onPrevTrack={onPrevTrack}
                  onNoteChange={onNoteChange}
                  onOpenDrawer={() => onSetDrawerOpen(true)}
                  onOpenControlCenter={() => onSetControlCenterOpen(true)}
                  onOpenSettings={onOpenSettings}
                  onLaunchCamera={() => {
                    const cam = apps.find((a) => a.id === 'camera');
                    if (cam) onLaunchApp(cam);
                  }}
                />
              ))}
            </div>
          )}

          {pageWidgets.length === 0 && currentPage !== 0 && homeAppsForPage.length === 0 && (
            <div
              className="flex flex-col items-center gap-2 rounded-2xl border p-6 text-center"
              style={{ backgroundColor: glassBg, borderColor, color: textPrimary }}
            >
              <p className="text-xs font-medium">Empty Home Page</p>
              <p className="text-[11px]" style={{ color: textMuted }}>
                Add widgets or pin applications to fill this workspace.
              </p>
              <button
                type="button"
                onClick={onGoToWidgets}
                className="mt-1 rounded-xl px-3 py-1.5 text-[11px] font-semibold"
                style={{ backgroundColor: accent, color: '#050507' }}
              >
                Open Widgets
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Bottom Zone: Page Indicator + Floating Glass Dock + Gesture Pill */}
      <div
        className="relative z-20 flex flex-col gap-2.5 pb-3"
        style={{ paddingLeft: `${config.home.homePadding}px`, paddingRight: `${config.home.homePadding}px` }}
      >
        {config.home.showPageIndicator && (
          <div className="flex items-center justify-center gap-2">
            {Array.from({ length: config.general.homePagesCount }).map((_, idx) => {
              const active = idx === currentPage;
              return (
                <button
                  key={idx}
                  type="button"
                  onClick={() => onPageChange(idx)}
                  aria-label={`Go to home page ${idx + 1}`}
                  className="h-1.5 rounded-full transition-all duration-200"
                  style={{
                    width: active ? '22px' : '6px',
                    backgroundColor: active ? accent : isLight ? 'rgba(17,19,26,0.22)' : 'rgba(245,245,250,0.26)',
                  }}
                />
              );
            })}
          </div>
        )}

        {config.dock.enabled && (
          <div
            data-testid="nexus-dock"
            className="mx-auto flex w-full max-w-[440px] items-center justify-center border px-3 py-2.5 shadow-xl"
            style={{
              gap: `${config.dock.spacing}px`,
              borderRadius: `${config.dock.cornerRadius}px`,
              backgroundColor: dockBg,
              borderColor,
              backdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity + 4}px)` : undefined,
              WebkitBackdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity + 4}px)` : undefined,
            }}
          >
            {dockApps.map((app) => (
              <button
                key={app.id}
                type="button"
                onClick={() => onLaunchApp(app)}
                aria-label={`Launch ${app.name}`}
                className={`flex flex-col items-center gap-1 transition-transform ${
                  config.animations.dockSpring ? 'hover:-translate-y-1 active:scale-90' : 'active:scale-95'
                }`}
              >
                <AppGlyph
                  icon={app.icon}
                  tint={app.tint}
                  size={config.dock.iconSize}
                  shape={config.appearance.iconShape}
                  themeMode={config.appearance.themeMode}
                />
                {config.dock.showLabels && (
                  <span className="max-w-[52px] truncate text-[9px] font-medium" style={{ color: textPrimary }}>
                    {app.name}
                  </span>
                )}
              </button>
            ))}

            {config.dock.showDrawerTrigger && (
              <button
                type="button"
                onClick={() => onSetDrawerOpen(true)}
                aria-label="Open app drawer"
                className={`flex flex-col items-center gap-1 transition-transform ${
                  config.animations.dockSpring ? 'hover:-translate-y-1 active:scale-90' : 'active:scale-95'
                }`}
              >
                <span
                  className="flex items-center justify-center border"
                  style={{
                    width: `${config.dock.iconSize}px`,
                    height: `${config.dock.iconSize}px`,
                    borderRadius: config.appearance.iconShape === 'circle' ? '9999px' : '16px',
                    backgroundColor: hexToRgba(accent, 0.16),
                    borderColor: hexToRgba(accent, 0.34),
                    color: accent,
                  }}
                >
                  <LayoutGrid size={Math.round(config.dock.iconSize * 0.42)} strokeWidth={1.9} />
                </span>
                {config.dock.showLabels && (
                  <span className="text-[9px] font-medium" style={{ color: textPrimary }}>
                    Apps
                  </span>
                )}
              </button>
            )}
          </div>
        )}

        <button
          type="button"
          onClick={() => {
            if (drawerOpen) onSetDrawerOpen(false);
            else if (controlCenterOpen) onSetControlCenterOpen(false);
            else if (notificationsOpen) onSetNotificationsOpen(false);
            else onPageChange(config.general.defaultPage);
          }}
          aria-label="Home gesture indicator"
          className="mx-auto mt-0.5 h-1 w-28 rounded-full transition-opacity hover:opacity-100"
          style={{
            backgroundColor: isLight ? 'rgba(17,19,26,0.28)' : 'rgba(245,245,250,0.34)',
          }}
        />
      </div>

      {/* Folder Overlay */}
      {openFolder && (
        <div
          className="absolute inset-0 z-30 flex items-center justify-center bg-black/55 p-6 backdrop-blur-md"
          onClick={() => setOpenFolder(null)}
        >
          <div
            role="dialog"
            aria-label={`Folder ${openFolder.name}`}
            className="anim-enter w-full max-w-[300px] rounded-[28px] border p-5"
            style={{
              backgroundColor: isLight ? 'rgba(255,255,255,0.95)' : 'rgba(16,17,22,0.94)',
              borderColor,
              color: textPrimary,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-4 flex items-center justify-between">
              <h3 className="text-sm font-semibold">{openFolder.name}</h3>
              <button
                type="button"
                onClick={() => setOpenFolder(null)}
                aria-label="Close folder"
                className="flex h-7 w-7 items-center justify-center rounded-full hover:bg-white/10"
              >
                <X size={15} />
              </button>
            </div>
            <div className="grid grid-cols-3 gap-3">
              {openFolder.appIds.map((id) => {
                const app = apps.find((a) => a.id === id);
                if (!app) return null;
                return (
                  <button
                    key={app.id}
                    type="button"
                    onClick={() => {
                      onLaunchApp(app);
                      setOpenFolder(null);
                    }}
                    className="flex flex-col items-center gap-1.5"
                  >
                    <AppGlyph
                      icon={app.icon}
                      tint={app.tint}
                      size={48}
                      shape={config.appearance.iconShape}
                      themeMode={config.appearance.themeMode}
                    />
                    <span className="truncate text-[10px] font-medium">{app.name}</span>
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* Home Customization Sheet */}
      {editMode && (
        <div
          className="absolute inset-0 z-40 flex items-end bg-black/50 p-3 backdrop-blur-sm"
          onClick={() => onSetEditMode(false)}
        >
          <div
            role="dialog"
            aria-label="Home customization"
            className="anim-drawer w-full rounded-[26px] border p-4"
            style={{
              backgroundColor: isLight ? '#FFFFFF' : '#101116',
              borderColor,
              color: textPrimary,
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-3 flex items-center justify-between">
              <h3 className="text-sm font-semibold">Customize Home</h3>
              <button
                type="button"
                onClick={() => onSetEditMode(false)}
                aria-label="Close customization sheet"
                className="flex h-7 w-7 items-center justify-center rounded-full hover:bg-white/10"
              >
                <X size={14} />
              </button>
            </div>
            <div className="grid grid-cols-3 gap-2 text-xs">
              <button
                type="button"
                onClick={() => {
                  onSetEditMode(false);
                  onGoToWallpapers();
                }}
                className="rounded-xl py-3 font-medium"
                style={{ backgroundColor: isLight ? 'rgba(17,19,26,0.06)' : 'rgba(245,245,250,0.07)' }}
              >
                Wallpapers
              </button>
              <button
                type="button"
                onClick={() => {
                  onSetEditMode(false);
                  onGoToWidgets();
                }}
                className="rounded-xl py-3 font-medium"
                style={{ backgroundColor: isLight ? 'rgba(17,19,26,0.06)' : 'rgba(245,245,250,0.07)' }}
              >
                Widgets
              </button>
              <button
                type="button"
                onClick={() => {
                  onSetEditMode(false);
                  onOpenSettings();
                }}
                className="flex items-center justify-center gap-1 rounded-xl py-3 font-medium"
                style={{ backgroundColor: hexToRgba(accent, 0.16), color: accent }}
              >
                <SlidersHorizontal size={13} /> Settings
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Lock Screen Preview */}
      {lockPreview && (
        <div
          className="absolute inset-0 z-50 flex flex-col items-center justify-between bg-black/55 px-6 py-12 backdrop-blur-sm"
          onClick={() => onSetLockPreview(false)}
        >
          <div className="text-center text-[#F5F5FA]">
            <div className="nexus-tabular text-6xl font-semibold tracking-tight">{clock.time}</div>
            <div className="mt-2 text-sm text-[#A3A5B3]">{clock.dateFull}</div>
          </div>
          <button
            type="button"
            onClick={() => onSetLockPreview(false)}
            className="flex items-center gap-2 rounded-2xl border border-white/15 bg-black/50 px-5 py-2.5 text-xs font-medium text-[#F5F5FA]"
          >
            <Lock size={13} style={{ color: accent }} /> Tap to unlock preview
          </button>
        </div>
      )}

      {/* App Drawer */}
      {drawerOpen && (
        <AppDrawerOverlay
          apps={apps}
          config={config}
          accent={accent}
          onClose={() => onSetDrawerOpen(false)}
          onLaunchApp={onLaunchApp}
          onToggleDock={onToggleDock}
          onToggleFavorite={onToggleFavorite}
          onToggleHomeApp={onToggleHomeApp}
        />
      )}

      {/* Control Center */}
      {controlCenterOpen && (
        <ControlCenterOverlay
          config={config}
          system={system}
          accent={accent}
          onClose={() => onSetControlCenterOpen(false)}
          onToggleSystem={onToggleSystem}
          onChangeSystemNumber={onChangeSystemNumber}
          onChangeTheme={onChangeTheme}
          onUpdateAppearance={onUpdateAppearance}
          onUpdateAnimationSpeed={onUpdateAnimationSpeed}
        />
      )}

      {/* Notification Dashboard */}
      {notificationsOpen && (
        <NotificationOverlay
          config={config}
          notifications={notifications}
          accent={accent}
          onClose={() => onSetNotificationsOpen(false)}
          onGrantConsent={onGrantNotifConsent}
          onRevokeConsent={onRevokeNotifConsent}
          onDismiss={onDismissNotif}
          onClearAll={onClearNotifs}
        />
      )}

      {/* Transient launch feedback toast */}
      {launchToast && (
        <div
          role="status"
          className="anim-enter pointer-events-none absolute top-14 left-1/2 z-50 -translate-x-1/2 whitespace-nowrap rounded-xl border border-white/15 bg-[#101116]/95 px-3.5 py-2 text-xs font-medium text-[#F5F5FA] shadow-lg"
        >
          {launchToast}
        </div>
      )}
    </div>
  );
}
