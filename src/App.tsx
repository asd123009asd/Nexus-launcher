import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Minimize2, Smartphone, Boxes, Image as ImageIcon, Settings, FileCode2 } from 'lucide-react';
import {
  APP_CATALOG,
  CURATED_WALLPAPERS,
  DEFAULT_CONFIG,
  INITIAL_TRACKS,
  SEED_NOTIFICATIONS,
} from './data/catalog';
import type {
  MusicTrack,
  NexusApp,
  NexusConfig,
  NexusNotification,
  NexusWallpaper,
  SystemState,
  ThemeMode,
  WidgetKind,
  WorkspaceTab,
} from './types/nexus';
import {
  addWidgetInstance,
  findWallpaperById,
  getAnimationTiming,
  parseImportedConfig,
  reorderList,
  toggleDockApp,
} from './utils/nexusLogic';
import { extractPaletteFromImage } from './utils/colorExtract';
import { downloadAndroidProjectZip } from './utils/exportZip';
import { PhoneLauncher } from './components/PhoneLauncher';
import { DesktopCompanionPanel } from './components/DesktopCompanionPanel';
import { WorkspaceWidgets } from './components/WorkspaceWidgets';
import { WorkspaceWallpapers } from './components/WorkspaceWallpapers';
import { WorkspaceSettings } from './components/WorkspaceSettings';
import { WorkspaceAndroidSource } from './components/WorkspaceAndroidSource';

const STORAGE_KEY = 'nexus_launcher_config_v1';
const PREV_STORAGE_KEY = 'nexus_launcher_prev_config_v1';
const NOTIFS_STORAGE_KEY = 'nexus_launcher_notifications_v1';

function loadInitialConfig(): NexusConfig {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return DEFAULT_CONFIG;
    const parsed = parseImportedConfig(raw);
    return parsed.ok ? parsed.config : DEFAULT_CONFIG;
  } catch {
    return DEFAULT_CONFIG;
  }
}

function loadPreviousConfig(): NexusConfig | null {
  try {
    const raw = localStorage.getItem(PREV_STORAGE_KEY);
    if (!raw) return null;
    const parsed = parseImportedConfig(raw);
    return parsed.ok ? parsed.config : null;
  } catch {
    return null;
  }
}

function loadInitialNotifications(): NexusNotification[] {
  try {
    const raw = localStorage.getItem(NOTIFS_STORAGE_KEY);
    if (!raw) return SEED_NOTIFICATIONS;
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : SEED_NOTIFICATIONS;
  } catch {
    return SEED_NOTIFICATIONS;
  }
}

export default function App() {
  const [config, setConfig] = useState<NexusConfig>(loadInitialConfig);
  const [previousConfig, setPreviousConfig] = useState<NexusConfig | null>(loadPreviousConfig);
  const [notifications, setNotifications] = useState<NexusNotification[]>(loadInitialNotifications);

  const [tab, setTab] = useState<WorkspaceTab>('launcher');
  const [fullscreen, setFullscreen] = useState(false);
  const [currentPage, setCurrentPage] = useState(config.general.defaultPage);

  const [drawerOpen, setDrawerOpen] = useState(false);
  const [controlCenterOpen, setControlCenterOpen] = useState(false);
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [editMode, setEditMode] = useState(false);
  const [lockPreview, setLockPreview] = useState(false);

  const [now, setNow] = useState(() => new Date());
  const [launchToast, setLaunchToast] = useState<string | null>(null);
  const [exportStatus, setExportStatus] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  const [system, setSystem] = useState<SystemState>({
    wifi: true,
    bluetooth: true,
    airplaneMode: false,
    brightness: 94,
    volume: 62,
    batteryLevel: 84,
    charging: false,
  });

  const [trackIndex, setTrackIndex] = useState(0);
  const [tracks, setTracks] = useState<MusicTrack[]>(INITIAL_TRACKS);
  const currentTrack = tracks[trackIndex] ?? tracks[0];

  const allWallpapers = useMemo(
    () => [...config.wallpapers.customWallpapers, ...CURATED_WALLPAPERS],
    [config.wallpapers.customWallpapers]
  );

  const activeWallpaper = useMemo(
    () => findWallpaperById(CURATED_WALLPAPERS, config.wallpapers.customWallpapers, config.wallpapers.activeId),
    [config.wallpapers.activeId, config.wallpapers.customWallpapers]
  );

  const activeAccent = config.appearance.dynamicColorFromWallpaper
    ? activeWallpaper.accent
    : config.appearance.primaryAccent;

  const animTiming = useMemo(
    () => getAnimationTiming(config.animations.preset, config.animations.speed, config.general.reduceMotion),
    [config.animations.preset, config.animations.speed, config.general.reduceMotion]
  );

  // Persist config & notifications
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(config));
    } catch {
      // Storage quota fallback silently ignored
    }
  }, [config]);

  useEffect(() => {
    try {
      localStorage.setItem(NOTIFS_STORAGE_KEY, JSON.stringify(notifications));
    } catch {
      // Storage quota fallback silently ignored
    }
  }, [notifications]);

  // Sync theme classes & CSS variables onto documentElement
  useEffect(() => {
    const root = document.documentElement;
    if (config.appearance.themeMode === 'light') {
      root.classList.remove('dark', 'theme-dark');
    } else if (config.appearance.themeMode === 'dark') {
      root.classList.add('dark', 'theme-dark');
    } else {
      root.classList.add('dark');
      root.classList.remove('theme-dark');
    }
    root.style.setProperty('--nexus-accent', activeAccent);
    root.style.setProperty('--nexus-accent-secondary', config.appearance.secondaryAccent);
    root.style.setProperty('--anim-duration', `${animTiming.durationMs}ms`);
    root.style.setProperty('--anim-ease', animTiming.easing);
  }, [config.appearance.themeMode, config.appearance.secondaryAccent, activeAccent, animTiming]);

  // Live clock tick
  useEffect(() => {
    const id = window.setInterval(() => setNow(new Date()), config.general.showSeconds ? 1000 : 15000);
    return () => window.clearInterval(id);
  }, [config.general.showSeconds]);

  // Music player progression tick
  useEffect(() => {
    if (!currentTrack?.playing) return;
    const id = window.setInterval(() => {
      setTracks((prev) =>
        prev.map((t, i) => {
          if (i !== trackIndex) return t;
          const nextElapsed = t.elapsedSec + 1;
          if (nextElapsed >= t.durationSec) {
            return { ...t, elapsedSec: 0 };
          }
          return { ...t, elapsedSec: nextElapsed };
        })
      );
    }, 1000);
    return () => window.clearInterval(id);
  }, [currentTrack?.playing, trackIndex]);

  // Keyboard shortcuts
  useEffect(() => {
    function onKeyDown(e: KeyboardEvent) {
      const target = e.target as HTMLElement | null;
      const typing =
        target?.tagName === 'INPUT' ||
        target?.tagName === 'TEXTAREA' ||
        target?.tagName === 'SELECT';

      if (e.key === 'Escape') {
        setDrawerOpen(false);
        setControlCenterOpen(false);
        setNotificationsOpen(false);
        setEditMode(false);
        setLockPreview(false);
        setFullscreen(false);
        return;
      }

      if ((e.key === '/' && !typing) || ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k')) {
        e.preventDefault();
        setTab('launcher');
        setControlCenterOpen(false);
        setNotificationsOpen(false);
        setDrawerOpen(true);
      }
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const showToast = useCallback((message: string) => {
    setLaunchToast(message);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setLaunchToast(null), 2200);
  }, []);

  const updateConfig = useCallback((updater: (prev: NexusConfig) => NexusConfig) => {
    setConfig((prev) => {
      const next = updater(prev);
      setPreviousConfig(prev);
      try {
        localStorage.setItem(PREV_STORAGE_KEY, JSON.stringify(prev));
      } catch {
        // Ignore quota errors
      }
      return next;
    });
  }, []);

  const updateSection = useCallback(
    <K extends Exclude<keyof NexusConfig, 'schemaVersion'>>(
      section: K,
      patch: Partial<NexusConfig[K]>
    ) => {
      updateConfig((prev) => ({
        ...prev,
        [section]: { ...prev[section], ...patch },
      }));
    },
    [updateConfig]
  );

  const handleSelectWallpaper = useCallback(
    async (wp: NexusWallpaper) => {
      updateConfig((prev) => {
        const nextHistory = [wp.id, ...prev.wallpapers.historyIds.filter((id) => id !== wp.id)].slice(0, 8);
        return {
          ...prev,
          wallpapers: { ...prev.wallpapers, activeId: wp.id, historyIds: nextHistory },
          appearance: {
            ...prev.appearance,
            primaryAccent: prev.appearance.dynamicColorFromWallpaper ? wp.accent : prev.appearance.primaryAccent,
            secondaryAccent: prev.appearance.dynamicColorFromWallpaper ? wp.secondaryAccent : prev.appearance.secondaryAccent,
          },
        };
      });

      if (wp.src && config.appearance.dynamicColorFromWallpaper) {
        const extracted = await extractPaletteFromImage(wp.src);
        if (extracted) {
          setConfig((prev) => ({
            ...prev,
            appearance: {
              ...prev.appearance,
              primaryAccent: extracted.primary,
              secondaryAccent: extracted.secondary,
            },
          }));
        }
      }
    },
    [config.appearance.dynamicColorFromWallpaper, updateConfig]
  );

  const handleUploadWallpaper = useCallback(
    (file: File) => {
      const reader = new FileReader();
      reader.onload = async () => {
        const src = String(reader.result ?? '');
        const extracted = await extractPaletteFromImage(src);
        const wp: NexusWallpaper = {
          id: `custom-${Date.now()}`,
          title: file.name.replace(/\.[^.]+$/, '').slice(0, 22) || 'Custom Wallpaper',
          subtitle: 'Uploaded local image',
          src,
          accent: extracted?.primary ?? '#82B8E0',
          secondaryAccent: extracted?.secondary ?? '#8E9BFF',
          collection: 'Custom',
        };
        updateConfig((prev) => ({
          ...prev,
          wallpapers: {
            ...prev.wallpapers,
            activeId: wp.id,
            customWallpapers: [wp, ...prev.wallpapers.customWallpapers].slice(0, 6),
            historyIds: [wp.id, ...prev.wallpapers.historyIds.filter((id) => id !== wp.id)].slice(0, 8),
          },
          appearance: {
            ...prev.appearance,
            primaryAccent: prev.appearance.dynamicColorFromWallpaper ? wp.accent : prev.appearance.primaryAccent,
            secondaryAccent: prev.appearance.dynamicColorFromWallpaper ? wp.secondaryAccent : prev.appearance.secondaryAccent,
          },
        }));
      };
      reader.readAsDataURL(file);
    },
    [updateConfig]
  );

  const handleLaunchApp = useCallback(
    (app: NexusApp) => {
      setDrawerOpen(false);
      if (app.id === 'settings') {
        setTab('settings');
        showToast('Opened NEXUS Settings');
        return;
      }
      if (app.id === 'notes') {
        setCurrentPage(1);
        showToast('Opened Quick Note widget');
        return;
      }
      showToast(`Launching ${app.name} (${app.packageName})`);
    },
    [showToast]
  );

  const handleExportProject = useCallback(async () => {
    try {
      setExportStatus('Generating ZIP...');
      await downloadAndroidProjectZip();
      setExportStatus('Downloaded');
      window.setTimeout(() => setExportStatus(null), 2200);
    } catch {
      setExportStatus('Export failed');
      window.setTimeout(() => setExportStatus(null), 2200);
    }
  }, []);

  const handleExportJson = useCallback(() => {
    const blob = new Blob([JSON.stringify(config, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'nexus-launcher-backup.json';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  }, [config]);

  const handleImportJson = useCallback(
    (raw: string): { ok: true } | { ok: false; error: string } => {
      const parsed = parseImportedConfig(raw);
      if (!parsed.ok) return parsed;
      updateConfig(() => parsed.config);
      return { ok: true };
    },
    [updateConfig]
  );

  const handleToggleSystem = useCallback((key: 'wifi' | 'bluetooth' | 'airplaneMode' | 'charging') => {
    setSystem((prev) => {
      if (key === 'airplaneMode') {
        const nextAirplane = !prev.airplaneMode;
        return {
          ...prev,
          airplaneMode: nextAirplane,
          wifi: nextAirplane ? false : prev.wifi,
          bluetooth: nextAirplane ? false : prev.bluetooth,
        };
      }
      return { ...prev, [key]: !prev[key] };
    });
  }, []);

  const isLight = config.appearance.themeMode === 'light';
  const navBorder = isLight ? 'border-black/10' : 'border-white/9';
  const navBg = isLight ? 'bg-white/85' : 'bg-[#050507]/85';

  const phoneNode = (
    <PhoneLauncher
      apps={APP_CATALOG}
      config={config}
      wallpaper={activeWallpaper}
      accent={activeAccent}
      now={now}
      system={system}
      track={currentTrack}
      notifications={notifications}
      currentPage={Math.min(currentPage, config.general.homePagesCount - 1)}
      drawerOpen={drawerOpen}
      controlCenterOpen={controlCenterOpen}
      notificationsOpen={notificationsOpen}
      editMode={editMode}
      lockPreview={lockPreview}
      fullscreen={fullscreen}
      launchToast={launchToast}
      onPageChange={setCurrentPage}
      onSetDrawerOpen={(open) => {
        setDrawerOpen(open);
        if (open) {
          setControlCenterOpen(false);
          setNotificationsOpen(false);
        }
      }}
      onSetControlCenterOpen={(open) => {
        setControlCenterOpen(open);
        if (open) {
          setDrawerOpen(false);
          setNotificationsOpen(false);
        }
      }}
      onSetNotificationsOpen={(open) => {
        setNotificationsOpen(open);
        if (open) {
          setDrawerOpen(false);
          setControlCenterOpen(false);
        }
      }}
      onSetEditMode={setEditMode}
      onSetLockPreview={setLockPreview}
      onLaunchApp={handleLaunchApp}
      onToggleDock={(appId) =>
        updateSection('dock', {
          appIds: toggleDockApp(config.dock.appIds, appId, config.dock.maxApps),
        })
      }
      onToggleFavorite={(appId) =>
        updateSection('drawer', {
          favoriteAppIds: config.drawer.favoriteAppIds.includes(appId)
            ? config.drawer.favoriteAppIds.filter((id) => id !== appId)
            : [...config.drawer.favoriteAppIds, appId],
        })
      }
      onToggleHomeApp={(appId) =>
        updateSection('home', {
          homeAppIds: config.home.homeAppIds.includes(appId)
            ? config.home.homeAppIds.filter((id) => id !== appId)
            : [...config.home.homeAppIds, appId],
        })
      }
      onToggleSystem={handleToggleSystem}
      onChangeSystemNumber={(key, value) => setSystem((prev) => ({ ...prev, [key]: value }))}
      onChangeTheme={(mode: ThemeMode) => updateSection('appearance', { themeMode: mode })}
      onUpdateAppearance={(patch) => updateSection('appearance', patch)}
      onUpdateAnimationSpeed={(speed) => updateSection('animations', { speed })}
      onTogglePlay={() =>
        setTracks((prev) =>
          prev.map((t, i) => (i === trackIndex ? { ...t, playing: !t.playing } : t))
        )
      }
      onNextTrack={() => setTrackIndex((i) => (i + 1) % tracks.length)}
      onPrevTrack={() => setTrackIndex((i) => (i - 1 + tracks.length) % tracks.length)}
      onNoteChange={(text) => updateSection('widgets', { noteText: text })}
      onOpenSettings={() => setTab('settings')}
      onGrantNotifConsent={() => updateSection('notifications', { listenerConsentGranted: true })}
      onRevokeNotifConsent={() => updateSection('notifications', { listenerConsentGranted: false })}
      onDismissNotif={(id) => setNotifications((prev) => prev.filter((n) => n.id !== id))}
      onClearNotifs={() => setNotifications([])}
      onGoToWallpapers={() => setTab('wallpapers')}
      onGoToWidgets={() => setTab('widgets')}
    />
  );

  if (fullscreen) {
    return (
      <div className="relative h-screen w-screen overflow-hidden bg-[#050507]">
        {phoneNode}
        <button
          type="button"
          onClick={() => setFullscreen(false)}
          aria-label="Exit fullscreen launcher"
          className="fixed top-4 right-4 z-[60] flex items-center gap-1.5 rounded-xl border border-white/15 bg-[#101116]/90 px-3 py-2 text-xs font-medium text-[#F5F5FA] backdrop-blur-md transition-opacity hover:opacity-90"
        >
          <Minimize2 size={13} /> Exit fullscreen
        </button>
      </div>
    );
  }

  return (
    <div
      className="min-h-screen transition-colors duration-200"
      style={{
        backgroundColor: 'var(--nexus-bg)',
        color: 'var(--nexus-text)',
      }}
    >
      {/* Top Bar — Strict 3-Zone Contract on desktop */}
      <header
        className={`sticky top-0 z-30 border-b backdrop-blur-md ${navBorder} ${navBg} ${
          tab === 'launcher' ? 'hidden sm:block' : 'block'
        }`}
      >
        <div className="mx-auto flex h-16 max-w-[1360px] items-center justify-between gap-8 px-6">
          <button
            type="button"
            onClick={() => setTab('launcher')}
            className="shrink-0 whitespace-nowrap text-base font-semibold tracking-tight"
          >
            NEXUS Launcher
          </button>

          <nav aria-label="Primary" className="hidden items-center gap-6 md:flex">
            {[
              { id: 'launcher', label: 'Launcher' },
              { id: 'widgets', label: 'Widgets' },
              { id: 'wallpapers', label: 'Wallpapers' },
              { id: 'settings', label: 'Settings' },
              { id: 'android', label: 'Android Source' },
            ].map((item) => {
              const active = tab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setTab(item.id as WorkspaceTab)}
                  className="shrink-0 whitespace-nowrap border-b-2 py-1 text-sm font-medium transition-colors"
                  style={{
                    borderColor: active ? activeAccent : 'transparent',
                    color: active ? (isLight ? '#11131A' : '#F5F5FA') : isLight ? '#5C6170' : '#A3A5B3',
                  }}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          <button
            type="button"
            onClick={handleExportProject}
            className="shrink-0 whitespace-nowrap rounded-xl px-4 py-2 text-xs font-semibold transition-transform active:scale-95"
            style={{ backgroundColor: activeAccent, color: '#050507' }}
          >
            {exportStatus ?? 'Export Project'}
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main
        className={
          tab === 'launcher'
            ? 'mx-auto max-w-[1360px] px-0 py-0 sm:px-6 sm:py-5'
            : 'mx-auto max-w-[1360px] px-4 py-6 pb-24 sm:px-6 sm:py-8 sm:pb-10'
        }
      >
        {tab === 'launcher' && (
          <div className="grid items-start gap-8 lg:grid-cols-[minmax(360px,430px)_1fr]">
            <div className="w-full lg:sticky lg:top-[84px]">{phoneNode}</div>
            <div className="hidden sm:block">
              <DesktopCompanionPanel
                config={config}
                wallpapers={allWallpapers}
                accent={activeAccent}
                currentPage={currentPage}
                onChangeTheme={(mode) => updateSection('appearance', { themeMode: mode })}
                onSelectWallpaper={handleSelectWallpaper}
                onSelectAccent={(primary, secondary) =>
                  updateSection('appearance', {
                    dynamicColorFromWallpaper: false,
                    primaryAccent: primary,
                    secondaryAccent: secondary,
                  })
                }
                onUpdateDock={(patch) => updateSection('dock', patch)}
                onOpenDrawer={() => {
                  setControlCenterOpen(false);
                  setNotificationsOpen(false);
                  setDrawerOpen(true);
                }}
                onOpenControlCenter={() => {
                  setDrawerOpen(false);
                  setNotificationsOpen(false);
                  setControlCenterOpen(true);
                }}
                onOpenNotifications={() => {
                  setDrawerOpen(false);
                  setControlCenterOpen(false);
                  setNotificationsOpen(true);
                }}
                onOpenEdit={() => setEditMode(true)}
                onOpenLock={() => setLockPreview(true)}
                onToggleFullscreen={() => setFullscreen(true)}
                onChangePage={setCurrentPage}
              />
            </div>
          </div>
        )}

        {tab === 'widgets' && (
          <WorkspaceWidgets
            config={config}
            accent={activeAccent}
            onAddWidget={(kind: WidgetKind, page: number, span: 1 | 2) =>
              updateSection('widgets', {
                items: addWidgetInstance(
                  config.widgets.items,
                  kind,
                  page,
                  span,
                  config.widgets.globalTransparency,
                  config.widgets.globalRadius
                ),
              })
            }
            onRemoveWidget={(id) =>
              updateSection('widgets', {
                items: config.widgets.items.filter((w) => w.id !== id),
              })
            }
            onToggleVisibility={(id) =>
              updateSection('widgets', {
                items: config.widgets.items.map((w) =>
                  w.id === id ? { ...w, visible: !w.visible } : w
                ),
              })
            }
            onToggleSpan={(id) =>
              updateSection('widgets', {
                items: config.widgets.items.map((w) =>
                  w.id === id ? { ...w, span: w.span === 2 ? 1 : 2 } : w
                ),
              })
            }
            onMoveWidget={(index, dir) =>
              updateSection('widgets', {
                items: reorderList(config.widgets.items, index, index + dir),
              })
            }
            onUpdateWidgetPage={(id, page) =>
              updateSection('widgets', {
                items: config.widgets.items.map((w) => (w.id === id ? { ...w, page } : w)),
              })
            }
            onUpdateGlobalWidgets={(patch) => updateSection('widgets', patch)}
          />
        )}

        {tab === 'wallpapers' && (
          <WorkspaceWallpapers
            config={config}
            wallpapers={allWallpapers}
            accent={activeAccent}
            onSelectWallpaper={handleSelectWallpaper}
            onToggleFavorite={(id) =>
              updateSection('wallpapers', {
                favoriteIds: config.wallpapers.favoriteIds.includes(id)
                  ? config.wallpapers.favoriteIds.filter((fid) => fid !== id)
                  : [...config.wallpapers.favoriteIds, id],
              })
            }
            onUploadWallpaper={handleUploadWallpaper}
            onUpdateDim={(dim) => updateSection('wallpapers', { dimAmount: dim })}
            onToggleDynamicColor={(enabled) =>
              updateSection('appearance', {
                dynamicColorFromWallpaper: enabled,
                primaryAccent: enabled ? activeWallpaper.accent : config.appearance.primaryAccent,
                secondaryAccent: enabled ? activeWallpaper.secondaryAccent : config.appearance.secondaryAccent,
              })
            }
          />
        )}

        {tab === 'settings' && (
          <WorkspaceSettings
            config={config}
            accent={activeAccent}
            canRestorePrevious={Boolean(previousConfig)}
            onUpdateSection={updateSection}
            onExportJson={handleExportJson}
            onImportJson={handleImportJson}
            onRestorePrevious={() => {
              if (previousConfig) {
                setConfig(previousConfig);
                setPreviousConfig(null);
              }
            }}
            onResetDefaults={() => {
              setPreviousConfig(config);
              setConfig(DEFAULT_CONFIG);
              setCurrentPage(0);
            }}
            onOpenWallpapersTab={() => setTab('wallpapers')}
            onOpenWidgetsTab={() => setTab('widgets')}
          />
        )}

        {tab === 'android' && (
          <WorkspaceAndroidSource
            themeMode={config.appearance.themeMode}
            accent={activeAccent}
            onDownloadZip={handleExportProject}
          />
        )}
      </main>

      {/* Mobile Bottom Nav (shown only on non-launcher workspace tabs on narrow screens) */}
      {tab !== 'launcher' && (
        <nav
          aria-label="Mobile workspace navigation"
          className={`fixed right-0 bottom-0 left-0 z-30 grid h-16 grid-cols-5 items-center border-t backdrop-blur-md sm:hidden ${navBorder} ${navBg}`}
        >
          {[
            { id: 'launcher', label: 'Home', icon: Smartphone },
            { id: 'widgets', label: 'Widgets', icon: Boxes },
            { id: 'wallpapers', label: 'Walls', icon: ImageIcon },
            { id: 'settings', label: 'Settings', icon: Settings },
            { id: 'android', label: 'Code', icon: FileCode2 },
          ].map((item) => {
            const Icon = item.icon;
            const active = tab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setTab(item.id as WorkspaceTab)}
                className="flex flex-col items-center justify-center gap-0.5 text-[10px] font-medium"
                style={{ color: active ? activeAccent : isLight ? '#5C6170' : '#A3A5B3' }}
              >
                <Icon size={18} strokeWidth={1.8} />
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>
      )}
    </div>
  );
}
