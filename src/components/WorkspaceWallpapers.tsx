import { useRef } from 'react';
import { Heart, Upload, Check } from 'lucide-react';
import type { NexusConfig, NexusWallpaper } from '../types/nexus';
import { hexToRgba } from '../utils/nexusLogic';

interface WorkspaceWallpapersProps {
  config: NexusConfig;
  wallpapers: NexusWallpaper[];
  accent: string;
  onSelectWallpaper: (wp: NexusWallpaper) => void;
  onToggleFavorite: (id: string) => void;
  onUploadWallpaper: (file: File) => void;
  onUpdateDim: (dim: number) => void;
  onToggleDynamicColor: (enabled: boolean) => void;
}

export function WorkspaceWallpapers({
  config,
  wallpapers,
  accent,
  onSelectWallpaper,
  onToggleFavorite,
  onUploadWallpaper,
  onUpdateDim,
  onToggleDynamicColor,
}: WorkspaceWallpapersProps) {
  const fileRef = useRef<HTMLInputElement>(null);
  const isLight = config.appearance.themeMode === 'light';
  const muted = isLight ? 'text-[#5C6170]' : 'text-[#A3A5B3]';
  const border = isLight ? 'border-black/10' : 'border-white/10';
  const card = isLight ? 'bg-white' : 'bg-[#101116]';

  const historyWallpapers = config.wallpapers.historyIds
    .map((id) => wallpapers.find((w) => w.id === id))
    .filter((w): w is NexusWallpaper => Boolean(w));

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Wallpaper Engine</h1>
          <p className={`mt-1 text-sm ${muted}`}>
            Curated AMOLED compositions with real-time dynamic accent extraction and custom local uploads.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <label className={`flex items-center gap-2 rounded-xl border px-3 py-2 text-xs ${border} ${card}`}>
            <input
              type="checkbox"
              checked={config.appearance.dynamicColorFromWallpaper}
              onChange={(e) => onToggleDynamicColor(e.target.checked)}
              className="accent-current"
              style={{ accentColor: accent }}
            />
            Dynamic color
          </label>

          <label className={`flex items-center gap-2 rounded-xl border px-3 py-2 text-xs ${border} ${card}`}>
            <span className={muted}>Dim</span>
            <input
              type="range"
              min={0}
              max={60}
              value={Math.round(config.wallpapers.dimAmount * 100)}
              onChange={(e) => onUpdateDim(Number(e.target.value) / 100)}
              className="nexus-range w-20"
            />
          </label>

          <input
            ref={fileRef}
            type="file"
            accept="image/*"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) onUploadWallpaper(file);
              e.target.value = '';
            }}
          />
          <button
            type="button"
            onClick={() => fileRef.current?.click()}
            className="flex items-center gap-2 rounded-xl px-4 py-2 text-xs font-semibold transition-transform active:scale-95"
            style={{ backgroundColor: accent, color: '#050507' }}
          >
            <Upload size={14} /> Upload Image
          </button>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
        {wallpapers.map((wp) => {
          const active = config.wallpapers.activeId === wp.id;
          const fav = config.wallpapers.favoriteIds.includes(wp.id);
          return (
            <div
              key={wp.id}
              className={`group flex flex-col overflow-hidden rounded-2xl border ${card}`}
              style={{ borderColor: active ? accent : isLight ? 'rgba(17,19,26,0.1)' : 'rgba(255,255,255,0.1)' }}
            >
              <button
                type="button"
                onClick={() => onSelectWallpaper(wp)}
                aria-label={`Set ${wp.title} as wallpaper`}
                className="relative aspect-[9/14] w-full overflow-hidden text-left"
              >
                {wp.src ? (
                  <img
                    src={wp.src}
                    alt={wp.title}
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover transition-transform duration-300 group-hover:scale-[1.03]"
                  />
                ) : (
                  <div className="h-full w-full" style={{ background: wp.cssBackground }} />
                )}
                <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/85 via-black/40 to-transparent p-3">
                  <div className="flex items-center justify-between gap-2 text-[#F5F5FA]">
                    <span className="truncate text-xs font-semibold">{wp.title}</span>
                    {active && <Check size={14} style={{ color: accent }} />}
                  </div>
                  <div className="mt-0.5 truncate text-[10px] text-[#A3A5B3]">{wp.subtitle}</div>
                </div>
              </button>

              <div className={`flex items-center justify-between border-t px-3 py-2 text-[11px] ${border}`}>
                <div className="flex items-center gap-1.5">
                  <span
                    className="h-3 w-3 rounded-full border border-white/15"
                    style={{ backgroundColor: wp.accent }}
                    title={`Primary accent ${wp.accent}`}
                  />
                  <span className={muted}>{wp.collection}</span>
                </div>
                <button
                  type="button"
                  onClick={() => onToggleFavorite(wp.id)}
                  aria-label={`${fav ? 'Unfavorite' : 'Favorite'} ${wp.title}`}
                  className="flex h-7 w-7 items-center justify-center rounded-lg transition-colors hover:bg-white/10"
                >
                  <Heart
                    size={13}
                    fill={fav ? accent : 'none'}
                    style={{ color: fav ? accent : undefined }}
                  />
                </button>
              </div>
            </div>
          );
        })}
      </div>

      {historyWallpapers.length > 0 && (
        <section className={`flex flex-col gap-3 rounded-2xl border p-4 ${border} ${card}`}>
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold">Recent History</h2>
            <span className={`text-xs ${muted}`}>{historyWallpapers.length} applied</span>
          </div>
          <div className="flex flex-wrap gap-2">
            {historyWallpapers.map((wp) => (
              <button
                key={wp.id}
                type="button"
                onClick={() => onSelectWallpaper(wp)}
                className="flex items-center gap-2 rounded-xl border px-3 py-1.5 text-xs font-medium transition-colors"
                style={{
                  borderColor: config.wallpapers.activeId === wp.id ? accent : undefined,
                  backgroundColor: config.wallpapers.activeId === wp.id ? hexToRgba(accent, 0.14) : undefined,
                }}
              >
                <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: wp.accent }} />
                {wp.title}
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
