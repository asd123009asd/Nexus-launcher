import { useState, useMemo, useRef, useEffect } from 'react';
import { Search, X, Pin, Star, MoreVertical, ArrowUpRight } from 'lucide-react';
import type { AppCategory, NexusApp, NexusConfig } from '../types/nexus';
import { filterAndSortApps, hexToRgba } from '../utils/nexusLogic';
import { AppGlyph } from './AppGlyph';

const CATEGORIES: AppCategory[] = ['All', 'Communication', 'Media', 'Productivity', 'System', 'Utilities'];

interface AppDrawerProps {
  apps: NexusApp[];
  config: NexusConfig;
  accent: string;
  onClose: () => void;
  onLaunchApp: (app: NexusApp) => void;
  onToggleDock: (appId: string) => void;
  onToggleFavorite: (appId: string) => void;
  onToggleHomeApp: (appId: string) => void;
}

export function AppDrawerOverlay({
  apps,
  config,
  accent,
  onClose,
  onLaunchApp,
  onToggleDock,
  onToggleFavorite,
  onToggleHomeApp,
}: AppDrawerProps) {
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState<AppCategory>('All');
  const [menuAppId, setMenuAppId] = useState<string | null>(null);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (config.drawer.autoFocusSearch) {
      inputRef.current?.focus();
    }
  }, [config.drawer.autoFocusSearch]);

  const isLight = config.appearance.themeMode === 'light';
  const blurEnabled = config.performance.enableBlur && !config.performance.lowMemoryFallback;
  const isFloating = config.drawer.mode === 'floating';

  const bg = isLight
    ? 'rgba(246, 247, 250, 0.94)'
    : hexToRgba(config.appearance.themeMode === 'amoled' ? '#07070A' : '#0E1118', 0.94);
  const cardBg = isLight ? 'rgba(17, 19, 26, 0.05)' : 'rgba(245, 245, 250, 0.06)';
  const borderColor = isLight ? 'rgba(17, 19, 26, 0.09)' : 'rgba(245, 245, 250, 0.09)';
  const textMuted = isLight ? '#5C6170' : '#A3A5B3';

  const recentApps = useMemo(
    () => [...apps].sort((a, b) => a.lastUsedMinutesAgo - b.lastUsedMinutesAgo).slice(0, 4),
    [apps]
  );

  const visibleApps = useMemo(
    () => filterAndSortApps(apps, query, category, config.drawer.sortOrder, config.drawer.favoriteAppIds),
    [apps, query, category, config.drawer.sortOrder, config.drawer.favoriteAppIds]
  );

  const menuApp = apps.find((a) => a.id === menuAppId) ?? null;

  return (
    <div
      className={`absolute inset-0 z-40 flex flex-col ${isFloating ? 'justify-end p-3' : ''}`}
      style={{
        backgroundColor: isFloating ? 'rgba(0,0,0,0.48)' : 'transparent',
      }}
      onClick={isFloating ? onClose : undefined}
    >
      <div
        role="dialog"
        aria-label="Application Drawer"
        className={`anim-drawer flex flex-col overflow-hidden ${
          isFloating ? 'h-[82%] rounded-[28px] border shadow-2xl' : 'h-full'
        }`}
        style={{
          backgroundColor: bg,
          borderColor,
          color: isLight ? '#11131A' : '#F5F5FA',
          backdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity + 8}px)` : undefined,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 pt-4 pb-2">
          <div>
            <h2 className="text-sm font-semibold">Applications</h2>
            <p className="nexus-tabular text-[11px]" style={{ color: textMuted }}>
              {visibleApps.length} of {apps.length} installed
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close app drawer"
            className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
          >
            <X size={16} />
          </button>
        </div>

        <div className="px-4 pb-2.5">
          <div
            className="flex items-center gap-2 rounded-2xl border px-3 py-2.5"
            style={{ backgroundColor: cardBg, borderColor }}
          >
            <Search size={14} style={{ color: textMuted }} />
            <input
              ref={inputRef}
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search apps, packages, shortcuts..."
              aria-label="Search installed applications"
              className="w-full bg-transparent text-xs outline-none placeholder:opacity-60"
            />
            {query && (
              <button
                type="button"
                onClick={() => setQuery('')}
                aria-label="Clear search"
                className="text-[11px]"
                style={{ color: accent }}
              >
                Clear
              </button>
            )}
          </div>
        </div>

        {config.drawer.showCategories && (
          <div className="flex gap-1.5 overflow-x-auto px-4 pb-3 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
            {CATEGORIES.map((cat) => {
              const active = category === cat;
              return (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setCategory(cat)}
                  className="shrink-0 whitespace-nowrap rounded-lg px-2.5 py-1 text-[11px] font-medium transition-colors"
                  style={{
                    backgroundColor: active ? hexToRgba(accent, 0.2) : cardBg,
                    color: active ? accent : textMuted,
                  }}
                >
                  {cat}
                </button>
              );
            })}
          </div>
        )}

        <div className="flex-1 overflow-y-auto px-4 pb-5">
          {config.drawer.showRecentRow && !query && category === 'All' && (
            <div className="mb-4 border-b pb-3.5" style={{ borderColor }}>
              <div className="mb-2 text-[11px] font-medium" style={{ color: textMuted }}>
                Recent
              </div>
              <div className="grid grid-cols-4 gap-2">
                {recentApps.map((app) => (
                  <button
                    key={app.id}
                    type="button"
                    onClick={() => onLaunchApp(app)}
                    className="flex flex-col items-center gap-1.5 rounded-2xl py-1.5 transition-transform active:scale-95"
                  >
                    <AppGlyph
                      icon={app.icon}
                      tint={app.tint}
                      size={44}
                      shape={config.appearance.iconShape}
                      themeMode={config.appearance.themeMode}
                    />
                    <span className="max-w-full truncate text-[10px] font-medium">{app.name}</span>
                  </button>
                ))}
              </div>
            </div>
          )}

          {visibleApps.length === 0 ? (
            <div className="flex flex-col items-center justify-center gap-2 py-12 text-center">
              <p className="text-xs font-medium">No matching applications</p>
              <p className="text-[11px]" style={{ color: textMuted }}>
                Try a different keyword or reset the category filter.
              </p>
              <button
                type="button"
                onClick={() => {
                  setQuery('');
                  setCategory('All');
                }}
                className="mt-1 rounded-lg px-3 py-1.5 text-[11px] font-medium"
                style={{ backgroundColor: hexToRgba(accent, 0.18), color: accent }}
              >
                Show all apps
              </button>
            </div>
          ) : (
            <div
              className="grid gap-x-2 gap-y-3"
              style={{ gridTemplateColumns: `repeat(${config.drawer.columns}, minmax(0, 1fr))` }}
            >
              {visibleApps.map((app) => {
                const isPinned = config.dock.appIds.includes(app.id);
                const isFav = config.drawer.favoriteAppIds.includes(app.id);
                return (
                  <div key={app.id} className="group relative flex flex-col items-center">
                    <button
                      type="button"
                      onClick={() => onLaunchApp(app)}
                      onContextMenu={(e) => {
                        e.preventDefault();
                        setMenuAppId(app.id);
                      }}
                      className="flex w-full flex-col items-center gap-1.5 rounded-2xl py-1.5 transition-transform active:scale-95"
                    >
                      <AppGlyph
                        icon={app.icon}
                        tint={app.tint}
                        size={config.drawer.columns === 5 ? 40 : 46}
                        shape={config.appearance.iconShape}
                        themeMode={config.appearance.themeMode}
                      />
                      <span className="max-w-full truncate px-0.5 text-[10px] font-medium">
                        {app.name}
                      </span>
                    </button>
                    <button
                      type="button"
                      onClick={() => setMenuAppId(app.id)}
                      aria-label={`Options for ${app.name}`}
                      className="absolute top-0 right-0 flex h-5 w-5 items-center justify-center rounded-full opacity-0 transition-opacity hover:bg-white/15 focus:opacity-100 group-hover:opacity-100"
                      style={{ color: isPinned || isFav ? accent : textMuted }}
                    >
                      <MoreVertical size={11} />
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {menuApp && (
          <div
            className="border-t p-3.5"
            style={{
              backgroundColor: isLight ? '#FFFFFF' : '#13151C',
              borderColor,
            }}
          >
            <div className="mb-2.5 flex items-center justify-between gap-2">
              <div className="flex items-center gap-2.5 min-w-0">
                <AppGlyph
                  icon={menuApp.icon}
                  tint={menuApp.tint}
                  size={34}
                  shape={config.appearance.iconShape}
                  themeMode={config.appearance.themeMode}
                />
                <div className="min-w-0">
                  <div className="truncate text-xs font-semibold">{menuApp.name}</div>
                  <div className="truncate font-mono text-[10px]" style={{ color: textMuted }}>
                    {menuApp.packageName}
                  </div>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setMenuAppId(null)}
                aria-label="Close app options"
                className="flex h-7 w-7 items-center justify-center rounded-full hover:bg-white/10"
              >
                <X size={14} />
              </button>
            </div>

            <div className="grid grid-cols-3 gap-1.5 text-[11px]">
              <button
                type="button"
                onClick={() => {
                  onToggleDock(menuApp.id);
                  setMenuAppId(null);
                }}
                className="flex items-center justify-center gap-1 rounded-xl py-2 font-medium"
                style={{ backgroundColor: cardBg }}
              >
                <Pin size={12} style={{ color: accent }} />
                {config.dock.appIds.includes(menuApp.id) ? 'Unpin' : 'Dock'}
              </button>
              <button
                type="button"
                onClick={() => {
                  onToggleFavorite(menuApp.id);
                  setMenuAppId(null);
                }}
                className="flex items-center justify-center gap-1 rounded-xl py-2 font-medium"
                style={{ backgroundColor: cardBg }}
              >
                <Star size={12} style={{ color: accent }} />
                {config.drawer.favoriteAppIds.includes(menuApp.id) ? 'Unstar' : 'Favorite'}
              </button>
              <button
                type="button"
                onClick={() => {
                  onToggleHomeApp(menuApp.id);
                  setMenuAppId(null);
                }}
                className="flex items-center justify-center gap-1 rounded-xl py-2 font-medium"
                style={{ backgroundColor: cardBg }}
              >
                <ArrowUpRight size={12} style={{ color: accent }} />
                {config.home.homeAppIds.includes(menuApp.id) ? 'Remove' : 'Home'}
              </button>
            </div>

            <div className="mt-2 flex flex-wrap gap-x-2 gap-y-1 text-[10px]" style={{ color: textMuted }}>
              <span>Shortcuts:</span>
              {menuApp.shortcuts.map((s) => (
                <button
                  key={s}
                  type="button"
                  onClick={() => {
                    onLaunchApp(menuApp);
                    setMenuAppId(null);
                  }}
                  className="underline decoration-dotted underline-offset-2 hover:opacity-100"
                >
                  {s}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
