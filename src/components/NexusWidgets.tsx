import {
  BatteryCharging,
  BatteryFull,
  CloudSun,
  Pause,
  Play,
  SkipBack,
  SkipForward,
  Cpu,
  HardDrive,
  Smartphone,
  LayoutGrid,
  Settings,
  Camera,
  SlidersHorizontal,
} from 'lucide-react';
import type {
  MusicTrack,
  NexusConfig,
  NexusWidgetInstance,
  SystemState,
} from '../types/nexus';
import { formatClock, formatDuration, hexToRgba } from '../utils/nexusLogic';

interface WidgetRenderProps {
  widget: NexusWidgetInstance;
  config: NexusConfig;
  now: Date;
  system: SystemState;
  track: MusicTrack;
  accent: string;
  onTogglePlay: () => void;
  onNextTrack: () => void;
  onPrevTrack: () => void;
  onNoteChange: (text: string) => void;
  onOpenDrawer: () => void;
  onOpenControlCenter: () => void;
  onOpenSettings: () => void;
  onLaunchCamera: () => void;
}

export function NexusWidgetCard({
  widget,
  config,
  now,
  system,
  track,
  accent,
  onTogglePlay,
  onNextTrack,
  onPrevTrack,
  onNoteChange,
  onOpenDrawer,
  onOpenControlCenter,
  onOpenSettings,
  onLaunchCamera,
}: WidgetRenderProps) {
  const isLight = config.appearance.themeMode === 'light';
  const blurEnabled = config.performance.enableBlur && !config.performance.lowMemoryFallback;
  const surfaceBg = isLight
    ? `rgba(255, 255, 255, ${Math.max(0.55, widget.opacity)})`
    : hexToRgba('#101116', Math.max(0.38, widget.opacity));
  const borderColor = isLight ? 'rgba(17, 19, 26, 0.08)' : 'rgba(245, 245, 250, 0.09)';
  const textPrimary = isLight ? '#11131A' : '#F5F5FA';
  const textMuted = isLight ? '#5C6170' : '#A3A5B3';

  const clock = formatClock(now, config.general.clock24Hour, config.general.showSeconds);
  const progressPct = track.durationSec > 0 ? Math.min(100, (track.elapsedSec / track.durationSec) * 100) : 0;

  return (
    <div
      className={`relative flex flex-col justify-between overflow-hidden border p-3.5 transition-transform duration-200 ${
        widget.span === 2 ? 'col-span-2' : 'col-span-1'
      }`}
      style={{
        borderRadius: `${widget.radius}px`,
        backgroundColor: surfaceBg,
        borderColor,
        color: textPrimary,
        backdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity}px)` : undefined,
        WebkitBackdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity}px)` : undefined,
      }}
    >
      {widget.kind === 'digital_clock' && (
        <div className="flex items-end justify-between gap-2">
          <div>
            <div className="nexus-tabular font-mono text-3xl font-semibold leading-none tracking-tight">
              {clock.time}
              {clock.period && <span className="ml-1.5 text-xs font-normal" style={{ color: textMuted }}>{clock.period}</span>}
            </div>
            <div className="mt-1.5 text-xs" style={{ color: textMuted }}>
              {clock.dateFull}
            </div>
          </div>
          <div className="text-right text-xs" style={{ color: accent }}>
            {config.widgets.city}
          </div>
        </div>
      )}

      {widget.kind === 'analog_clock' && <AnalogClockFace now={now} accent={accent} textMuted={textMuted} isLight={isLight} />}

      {widget.kind === 'calendar' && (
        <div className="flex h-full flex-col justify-between gap-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-medium" style={{ color: accent }}>
              {now.toLocaleDateString('en-US', { month: 'long' })}
            </span>
            <span className="nexus-tabular font-mono text-xs" style={{ color: textMuted }}>
              {now.getFullYear()}
            </span>
          </div>
          <div className="nexus-tabular text-3xl font-semibold leading-none tracking-tight">
            {now.getDate()}
          </div>
          <div className="text-[11px] leading-snug" style={{ color: textMuted }}>
            {now.toLocaleDateString('en-US', { weekday: 'long' })} · 18:30 Review
          </div>
        </div>
      )}

      {widget.kind === 'weather' && (
        <div className="flex h-full flex-col justify-between gap-1.5">
          <div className="flex items-center justify-between gap-1">
            <CloudSun size={18} style={{ color: accent }} strokeWidth={1.7} />
            <span className="truncate text-[11px]" style={{ color: textMuted }}>Partly cloudy</span>
          </div>
          <div className="flex items-baseline justify-between gap-1">
            <span className="nexus-tabular text-2xl font-semibold leading-none">29°</span>
            <span className="nexus-tabular whitespace-nowrap text-[10px]" style={{ color: textMuted }}>
              H 32° · L 25°
            </span>
          </div>
          <div className="truncate text-[11px]" style={{ color: textMuted }}>
            {config.widgets.city}
          </div>
        </div>
      )}

      {widget.kind === 'battery' && (
        <div className="flex h-full flex-col justify-between gap-2">
          <div className="flex items-center justify-between">
            {system.charging ? (
              <BatteryCharging size={18} style={{ color: accent }} strokeWidth={1.75} />
            ) : (
              <BatteryFull size={18} style={{ color: accent }} strokeWidth={1.75} />
            )}
            <span className="text-[11px]" style={{ color: textMuted }}>
              {system.charging ? 'Charging' : 'On battery'}
            </span>
          </div>
          <div className="nexus-tabular text-2xl font-semibold leading-none">
            {system.batteryLevel}%
          </div>
          <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/10">
            <div
              className="h-full rounded-full transition-all duration-300"
              style={{ width: `${system.batteryLevel}%`, backgroundColor: accent }}
            />
          </div>
        </div>
      )}

      {widget.kind === 'music' && (
        <div className="flex flex-col gap-2.5">
          <div className="flex items-center justify-between gap-2">
            <div className="min-w-0">
              <div className="truncate text-sm font-semibold">{track.title}</div>
              <div className="truncate text-[11px]" style={{ color: textMuted }}>
                {track.artist} · {track.album}
              </div>
            </div>
            <div className="flex shrink-0 items-center gap-1">
              <button
                type="button"
                onClick={onPrevTrack}
                aria-label="Previous track"
                className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
                style={{ color: textPrimary }}
              >
                <SkipBack size={14} />
              </button>
              <button
                type="button"
                onClick={onTogglePlay}
                aria-label={track.playing ? 'Pause music' : 'Play music'}
                className="flex h-9 w-9 items-center justify-center rounded-full transition-transform active:scale-95"
                style={{ backgroundColor: accent, color: '#050507' }}
              >
                {track.playing ? <Pause size={15} /> : <Play size={15} className="ml-0.5" />}
              </button>
              <button
                type="button"
                onClick={onNextTrack}
                aria-label="Next track"
                className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
                style={{ color: textPrimary }}
              >
                <SkipForward size={14} />
              </button>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <span className="nexus-tabular font-mono text-[10px]" style={{ color: textMuted }}>
              {formatDuration(track.elapsedSec)}
            </span>
            <div className="h-1 flex-1 overflow-hidden rounded-full bg-white/12">
              <div
                className="h-full rounded-full transition-all duration-300"
                style={{ width: `${progressPct}%`, backgroundColor: accent }}
              />
            </div>
            <span className="nexus-tabular font-mono text-[10px]" style={{ color: textMuted }}>
              {formatDuration(track.durationSec)}
            </span>
          </div>
        </div>
      )}

      {widget.kind === 'system_info' && (
        <div className="flex flex-col gap-2.5">
          <div className="flex items-center justify-between text-xs">
            <span className="font-semibold">System snapshot</span>
            <span className="font-mono text-[10px]" style={{ color: accent }}>ARM64 · API 36</span>
          </div>
          <div className="grid grid-cols-3 gap-2">
            <div className="flex flex-col gap-0.5">
              <div className="flex items-center gap-1 text-[10px]" style={{ color: textMuted }}>
                <Cpu size={11} /> RAM
              </div>
              <div className="nexus-tabular font-mono text-xs font-medium">5.2 / 8 GB</div>
            </div>
            <div className="flex flex-col gap-0.5">
              <div className="flex items-center gap-1 text-[10px]" style={{ color: textMuted }}>
                <HardDrive size={11} /> Storage
              </div>
              <div className="nexus-tabular font-mono text-xs font-medium">118 / 256 GB</div>
            </div>
            <div className="flex flex-col gap-0.5">
              <div className="flex items-center gap-1 text-[10px]" style={{ color: textMuted }}>
                <Smartphone size={11} /> Device
              </div>
              <div className="truncate text-xs font-medium">Reno 15 F</div>
            </div>
          </div>
        </div>
      )}

      {widget.kind === 'date_time' && (
        <div className="flex h-full flex-col justify-between gap-2">
          <div className="text-[11px]" style={{ color: textMuted }}>Today</div>
          <div className="nexus-tabular font-mono text-lg font-semibold leading-tight">
            {clock.time}
          </div>
          <div className="text-[11px]" style={{ color: accent }}>{clock.dateShort}</div>
        </div>
      )}

      {widget.kind === 'notes' && (
        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold">Quick Note</span>
            <span className="text-[10px]" style={{ color: textMuted }}>Saved locally</span>
          </div>
          <textarea
            aria-label="Quick note"
            value={config.widgets.noteText}
            onChange={(e) => onNoteChange(e.target.value)}
            rows={2}
            className="w-full resize-none bg-transparent text-xs leading-relaxed outline-none placeholder:opacity-50"
            style={{ color: textPrimary }}
            placeholder="Write a note..."
          />
        </div>
      )}

      {widget.kind === 'quick_shortcuts' && (
        <div className="flex flex-col gap-2">
          <span className="text-xs font-semibold">Quick Shortcuts</span>
          <div className="grid grid-cols-4 gap-2">
            {[
              { label: 'Drawer', icon: LayoutGrid, action: onOpenDrawer },
              { label: 'Control', icon: SlidersHorizontal, action: onOpenControlCenter },
              { label: 'Camera', icon: Camera, action: onLaunchCamera },
              { label: 'Settings', icon: Settings, action: onOpenSettings },
            ].map((item) => {
              const Icon = item.icon;
              return (
                <button
                  key={item.label}
                  type="button"
                  onClick={item.action}
                  className="flex flex-col items-center gap-1 rounded-xl py-2 text-[11px] transition-colors hover:bg-white/10"
                  style={{
                    backgroundColor: isLight ? 'rgba(17,19,26,0.05)' : 'rgba(245,245,250,0.05)',
                  }}
                >
                  <Icon size={15} style={{ color: accent }} strokeWidth={1.8} />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}

function AnalogClockFace({
  now,
  accent,
  textMuted,
  isLight,
}: {
  now: Date;
  accent: string;
  textMuted: string;
  isLight: boolean;
}) {
  const hours = now.getHours() % 12;
  const minutes = now.getMinutes();
  const hourAngle = hours * 30 + minutes * 0.5;
  const minuteAngle = minutes * 6;

  return (
    <div className="flex items-center justify-between gap-2">
      <svg viewBox="0 0 64 64" className="h-14 w-14 shrink-0" aria-label="Analog clock">
        <circle
          cx="32"
          cy="32"
          r="28"
          fill="none"
          stroke={isLight ? 'rgba(17,19,26,0.14)' : 'rgba(245,245,250,0.16)'}
          strokeWidth="1.5"
        />
        {[0, 90, 180, 270].map((deg) => (
          <line
            key={deg}
            x1="32"
            y1="8"
            x2="32"
            y2="12"
            stroke={textMuted}
            strokeWidth="1.6"
            strokeLinecap="round"
            transform={`rotate(${deg} 32 32)`}
          />
        ))}
        <line
          x1="32"
          y1="32"
          x2="32"
          y2="19"
          stroke={isLight ? '#11131A' : '#F5F5FA'}
          strokeWidth="2.6"
          strokeLinecap="round"
          transform={`rotate(${hourAngle} 32 32)`}
        />
        <line
          x1="32"
          y1="32"
          x2="32"
          y2="13"
          stroke={accent}
          strokeWidth="1.8"
          strokeLinecap="round"
          transform={`rotate(${minuteAngle} 32 32)`}
        />
        <circle cx="32" cy="32" r="2.6" fill={accent} />
      </svg>
      <div className="text-right text-[11px]" style={{ color: textMuted }}>
        <div>{now.toLocaleDateString('en-US', { weekday: 'short' })}</div>
        <div className="nexus-tabular font-mono text-sm font-medium" style={{ color: isLight ? '#11131A' : '#F5F5FA' }}>
          {now.getDate()}
        </div>
      </div>
    </div>
  );
}
