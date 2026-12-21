import {
  Wifi,
  Bluetooth,
  Plane,
  Sun,
  Volume2,
  BatteryCharging,
  BatteryFull,
  Moon,
  X,
  Smartphone,
  Cpu,
  HardDrive,
} from 'lucide-react';
import type { NexusConfig, SystemState, ThemeMode } from '../types/nexus';
import { hexToRgba } from '../utils/nexusLogic';

interface ControlCenterProps {
  config: NexusConfig;
  system: SystemState;
  accent: string;
  onClose: () => void;
  onToggleSystem: (key: 'wifi' | 'bluetooth' | 'airplaneMode' | 'charging') => void;
  onChangeSystemNumber: (key: 'brightness' | 'volume', value: number) => void;
  onChangeTheme: (mode: ThemeMode) => void;
  onUpdateAppearance: (patch: Partial<NexusConfig['appearance']>) => void;
  onUpdateAnimationSpeed: (speed: number) => void;
}

export function ControlCenterOverlay({
  config,
  system,
  accent,
  onClose,
  onToggleSystem,
  onChangeSystemNumber,
  onChangeTheme,
  onUpdateAppearance,
  onUpdateAnimationSpeed,
}: ControlCenterProps) {
  const isLight = config.appearance.themeMode === 'light';
  const blurEnabled = config.performance.enableBlur && !config.performance.lowMemoryFallback;
  const panelBg = isLight
    ? 'rgba(248, 249, 252, 0.92)'
    : hexToRgba(config.appearance.themeMode === 'amoled' ? '#0C0D12' : '#12151E', 0.9);
  const cardBg = isLight ? 'rgba(17, 19, 26, 0.05)' : 'rgba(245, 245, 250, 0.06)';
  const borderColor = isLight ? 'rgba(17, 19, 26, 0.09)' : 'rgba(245, 245, 250, 0.09)';
  const textMuted = isLight ? '#5C6170' : '#A3A5B3';

  return (
    <div
      className="absolute inset-0 z-40 flex flex-col p-3.5"
      style={{
        backgroundColor: isLight ? 'rgba(17, 19, 26, 0.28)' : 'rgba(0, 0, 0, 0.56)',
        backdropFilter: blurEnabled ? 'blur(12px)' : undefined,
      }}
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-label="Control Center"
        className="anim-panel flex max-h-full flex-col gap-3.5 overflow-y-auto border p-4 shadow-2xl"
        style={{
          borderRadius: `${Math.min(30, config.appearance.cornerRadius + 4)}px`,
          backgroundColor: panelBg,
          borderColor,
          color: isLight ? '#11131A' : '#F5F5FA',
          backdropFilter: blurEnabled ? `blur(${config.appearance.blurIntensity + 6}px)` : undefined,
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-sm font-semibold">Control Center</h2>
            <p className="text-[11px]" style={{ color: textMuted }}>
              Quick settings · Appearance · Device
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close control center"
            className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
          >
            <X size={16} />
          </button>
        </div>

        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => onToggleSystem('wifi')}
            className="flex items-center gap-2.5 rounded-2xl border px-3 py-2.5 text-left transition-colors"
            style={{
              backgroundColor: system.wifi ? hexToRgba(accent, 0.18) : cardBg,
              borderColor: system.wifi ? hexToRgba(accent, 0.42) : 'transparent',
            }}
          >
            <Wifi size={16} style={{ color: system.wifi ? accent : textMuted }} />
            <div className="min-w-0">
              <div className="text-xs font-medium">Wi-Fi</div>
              <div className="text-[10px]" style={{ color: textMuted }}>
                {system.wifi ? 'Connected' : 'Off'}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => onToggleSystem('bluetooth')}
            className="flex items-center gap-2.5 rounded-2xl border px-3 py-2.5 text-left transition-colors"
            style={{
              backgroundColor: system.bluetooth ? hexToRgba(accent, 0.18) : cardBg,
              borderColor: system.bluetooth ? hexToRgba(accent, 0.42) : 'transparent',
            }}
          >
            <Bluetooth size={16} style={{ color: system.bluetooth ? accent : textMuted }} />
            <div className="min-w-0">
              <div className="text-xs font-medium">Bluetooth</div>
              <div className="text-[10px]" style={{ color: textMuted }}>
                {system.bluetooth ? 'Ready' : 'Off'}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => onToggleSystem('airplaneMode')}
            className="flex items-center gap-2.5 rounded-2xl border px-3 py-2.5 text-left transition-colors"
            style={{
              backgroundColor: system.airplaneMode ? hexToRgba(accent, 0.18) : cardBg,
              borderColor: system.airplaneMode ? hexToRgba(accent, 0.42) : 'transparent',
            }}
          >
            <Plane size={16} style={{ color: system.airplaneMode ? accent : textMuted }} />
            <div className="min-w-0">
              <div className="text-xs font-medium">Airplane</div>
              <div className="text-[10px]" style={{ color: textMuted }}>
                {system.airplaneMode ? 'Enabled' : 'Off'}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => onToggleSystem('charging')}
            className="flex items-center gap-2.5 rounded-2xl border border-transparent px-3 py-2.5 text-left transition-colors"
            style={{ backgroundColor: cardBg }}
          >
            {system.charging ? (
              <BatteryCharging size={16} style={{ color: accent }} />
            ) : (
              <BatteryFull size={16} style={{ color: accent }} />
            )}
            <div className="min-w-0">
              <div className="nexus-tabular text-xs font-medium">{system.batteryLevel}%</div>
              <div className="text-[10px]" style={{ color: textMuted }}>
                {system.charging ? 'Charging' : 'Battery'}
              </div>
            </div>
          </button>
        </div>

        <div className="flex flex-col gap-3 rounded-2xl p-3" style={{ backgroundColor: cardBg }}>
          <label className="flex flex-col gap-1.5">
            <span className="flex items-center justify-between text-[11px]">
              <span className="flex items-center gap-1.5 font-medium"><Sun size={13} style={{ color: accent }} /> Brightness</span>
              <span className="nexus-tabular font-mono" style={{ color: textMuted }}>{system.brightness}%</span>
            </span>
            <input
              type="range"
              min={25}
              max={100}
              value={system.brightness}
              onChange={(e) => onChangeSystemNumber('brightness', Number(e.target.value))}
              className="nexus-range w-full"
            />
          </label>
          <label className="flex flex-col gap-1.5">
            <span className="flex items-center justify-between text-[11px]">
              <span className="flex items-center gap-1.5 font-medium"><Volume2 size={13} style={{ color: accent }} /> Volume</span>
              <span className="nexus-tabular font-mono" style={{ color: textMuted }}>{system.volume}%</span>
            </span>
            <input
              type="range"
              min={0}
              max={100}
              value={system.volume}
              onChange={(e) => onChangeSystemNumber('volume', Number(e.target.value))}
              className="nexus-range w-full"
            />
          </label>
        </div>

        <div className="flex flex-col gap-2">
          <div className="flex items-center gap-1.5 text-[11px] font-medium" style={{ color: textMuted }}>
            <Moon size={12} /> Theme Mode
          </div>
          <div className="grid grid-cols-3 gap-1.5 rounded-xl p-1" style={{ backgroundColor: cardBg }}>
            {(['amoled', 'dark', 'light'] as ThemeMode[]).map((mode) => {
              const active = config.appearance.themeMode === mode;
              return (
                <button
                  key={mode}
                  type="button"
                  onClick={() => onChangeTheme(mode)}
                  className="rounded-lg py-1.5 text-[11px] font-medium capitalize transition-colors"
                  style={{
                    backgroundColor: active ? accent : 'transparent',
                    color: active ? '#050507' : isLight ? '#11131A' : '#F5F5FA',
                  }}
                >
                  {mode}
                </button>
              );
            })}
          </div>
        </div>

        <div className="flex flex-col gap-2.5 rounded-2xl p-3" style={{ backgroundColor: cardBg }}>
          <span className="text-[11px] font-medium" style={{ color: textMuted }}>Appearance</span>
          <label className="flex items-center justify-between gap-3 text-[11px]">
            <span>Corner Radius</span>
            <input
              type="range"
              min={8}
              max={32}
              value={config.appearance.cornerRadius}
              onChange={(e) => onUpdateAppearance({ cornerRadius: Number(e.target.value) })}
              className="nexus-range w-28"
            />
          </label>
          <label className="flex items-center justify-between gap-3 text-[11px]">
            <span>Blur</span>
            <input
              type="range"
              min={0}
              max={28}
              value={config.appearance.blurIntensity}
              onChange={(e) => onUpdateAppearance({ blurIntensity: Number(e.target.value) })}
              className="nexus-range w-28"
            />
          </label>
          <label className="flex items-center justify-between gap-3 text-[11px]">
            <span>Opacity</span>
            <input
              type="range"
              min={40}
              max={96}
              value={Math.round(config.appearance.surfaceOpacity * 100)}
              onChange={(e) => onUpdateAppearance({ surfaceOpacity: Number(e.target.value) / 100 })}
              className="nexus-range w-28"
            />
          </label>
          <label className="flex items-center justify-between gap-3 text-[11px]">
            <span>Anim Speed</span>
            <input
              type="range"
              min={50}
              max={200}
              step={10}
              value={Math.round(config.animations.speed * 100)}
              onChange={(e) => onUpdateAnimationSpeed(Number(e.target.value) / 100)}
              className="nexus-range w-28"
            />
          </label>
        </div>

        <div className="grid grid-cols-3 gap-2 border-t pt-2.5 text-[10px]" style={{ borderColor, color: textMuted }}>
          <div className="flex flex-col gap-0.5">
            <span className="flex items-center gap-1"><Smartphone size={11} /> Model</span>
            <span className="font-medium" style={{ color: isLight ? '#11131A' : '#F5F5FA' }}>Reno 15 F</span>
          </div>
          <div className="flex flex-col gap-0.5">
            <span className="flex items-center gap-1"><Cpu size={11} /> RAM</span>
            <span className="nexus-tabular font-mono font-medium" style={{ color: isLight ? '#11131A' : '#F5F5FA' }}>8 GB</span>
          </div>
          <div className="flex flex-col gap-0.5">
            <span className="flex items-center gap-1"><HardDrive size={11} /> OS</span>
            <span className="nexus-tabular font-mono font-medium" style={{ color: isLight ? '#11131A' : '#F5F5FA' }}>Android 16</span>
          </div>
        </div>
      </div>
    </div>
  );
}
