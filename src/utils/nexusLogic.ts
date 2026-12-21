import type {
  AppCategory,
  AnimationPreset,
  NexusApp,
  NexusConfig,
  NexusNotification,
  NexusWallpaper,
  NexusWidgetInstance,
  WidgetKind,
} from '../types/nexus';
import { DEFAULT_CONFIG } from '../data/catalog';

export function normalizeSearchText(input: string): string {
  return input
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase()
    .trim();
}

export function filterAndSortApps(
  apps: NexusApp[],
  query: string,
  category: AppCategory,
  sortOrder: 'alpha' | 'recent' | 'category',
  favoriteIds: string[] = []
): NexusApp[] {
  const q = normalizeSearchText(query);
  const filtered = apps.filter((app) => {
    const matchesCategory = category === 'All' || app.category === category;
    if (!matchesCategory) return false;
    if (!q) return true;
    return (
      normalizeSearchText(app.name).includes(q) ||
      normalizeSearchText(app.category).includes(q) ||
      normalizeSearchText(app.packageName).includes(q) ||
      app.shortcuts.some((s) => normalizeSearchText(s).includes(q))
    );
  });

  return [...filtered].sort((a, b) => {
    if (sortOrder === 'recent') {
      return a.lastUsedMinutesAgo - b.lastUsedMinutesAgo;
    }
    if (sortOrder === 'category') {
      const catDiff = a.category.localeCompare(b.category);
      if (catDiff !== 0) return catDiff;
      return a.name.localeCompare(b.name);
    }
    const favA = favoriteIds.includes(a.id) ? 0 : 1;
    const favB = favoriteIds.includes(b.id) ? 0 : 1;
    if (q && favA !== favB) return favA - favB;
    return a.name.localeCompare(b.name);
  });
}

export function toggleDockApp(dockIds: string[], appId: string, maxApps: number): string[] {
  if (dockIds.includes(appId)) {
    return dockIds.filter((id) => id !== appId);
  }
  if (dockIds.length >= maxApps) {
    return [...dockIds.slice(0, maxApps - 1), appId];
  }
  return [...dockIds, appId];
}

export function reorderList<T>(items: T[], fromIndex: number, toIndex: number): T[] {
  if (
    fromIndex < 0 ||
    toIndex < 0 ||
    fromIndex >= items.length ||
    toIndex >= items.length ||
    fromIndex === toIndex
  ) {
    return items;
  }
  const copy = [...items];
  const [moved] = copy.splice(fromIndex, 1);
  copy.splice(toIndex, 0, moved);
  return copy;
}

export function addWidgetInstance(
  widgets: NexusWidgetInstance[],
  kind: WidgetKind,
  page: number,
  defaultSpan: 1 | 2,
  globalOpacity: number,
  globalRadius: number
): NexusWidgetInstance[] {
  const newWidget: NexusWidgetInstance = {
    id: `w-${kind}-${Date.now()}`,
    kind,
    page,
    span: defaultSpan,
    visible: true,
    opacity: globalOpacity,
    radius: globalRadius,
  };
  return [...widgets, newWidget];
}

export function groupNotifications(
  notifications: NexusNotification[],
  groupByApp: boolean
): Array<{ group: string; items: NexusNotification[] }> {
  if (!groupByApp) {
    return notifications.length > 0 ? [{ group: 'All Notifications', items: notifications }] : [];
  }
  const map = new Map<string, NexusNotification[]>();
  for (const n of notifications) {
    const key = n.group || n.appName;
    const list = map.get(key) ?? [];
    list.push(n);
    map.set(key, list);
  }
  return Array.from(map.entries()).map(([group, items]) => ({ group, items }));
}

export function getAnimationTiming(preset: AnimationPreset, speed: number, reduceMotion: boolean): {
  durationMs: number;
  easing: string;
} {
  if (reduceMotion) {
    return { durationMs: 0, easing: 'linear' };
  }
  const safeSpeed = Math.max(0.5, Math.min(2, speed || 1));
  const base: Record<AnimationPreset, { ms: number; easing: string }> = {
    minimal: { ms: 130, easing: 'cubic-bezier(0.2, 0, 0, 1)' },
    smooth: { ms: 220, easing: 'cubic-bezier(0.16, 1, 0.3, 1)' },
    expressive: { ms: 300, easing: 'cubic-bezier(0.22, 1.22, 0.36, 1)' },
    performance: { ms: 110, easing: 'cubic-bezier(0.25, 0.46, 0.45, 0.94)' },
  };
  const chosen = base[preset];
  return {
    durationMs: Math.round(chosen.ms / safeSpeed),
    easing: chosen.easing,
  };
}

export function parseImportedConfig(rawJson: string): { ok: true; config: NexusConfig } | { ok: false; error: string } {
  try {
    const parsed = JSON.parse(rawJson);
    if (!parsed || typeof parsed !== 'object') {
      return { ok: false, error: 'Configuration file must be a JSON object.' };
    }
    const merged: NexusConfig = {
      ...DEFAULT_CONFIG,
      ...parsed,
      general: { ...DEFAULT_CONFIG.general, ...(parsed.general ?? {}) },
      appearance: { ...DEFAULT_CONFIG.appearance, ...(parsed.appearance ?? {}) },
      home: { ...DEFAULT_CONFIG.home, ...(parsed.home ?? {}) },
      dock: { ...DEFAULT_CONFIG.dock, ...(parsed.dock ?? {}) },
      drawer: { ...DEFAULT_CONFIG.drawer, ...(parsed.drawer ?? {}) },
      widgets: { ...DEFAULT_CONFIG.widgets, ...(parsed.widgets ?? {}) },
      wallpapers: { ...DEFAULT_CONFIG.wallpapers, ...(parsed.wallpapers ?? {}) },
      animations: { ...DEFAULT_CONFIG.animations, ...(parsed.animations ?? {}) },
      gestures: { ...DEFAULT_CONFIG.gestures, ...(parsed.gestures ?? {}) },
      notifications: { ...DEFAULT_CONFIG.notifications, ...(parsed.notifications ?? {}) },
      performance: { ...DEFAULT_CONFIG.performance, ...(parsed.performance ?? {}) },
    };
    return { ok: true, config: merged };
  } catch {
    return { ok: false, error: 'Invalid JSON syntax. Please select a valid NEXUS backup file.' };
  }
}

export function findWallpaperById(
  curated: NexusWallpaper[],
  custom: NexusWallpaper[],
  id: string
): NexusWallpaper {
  return [...custom, ...curated].find((w) => w.id === id) ?? curated[0];
}

export function formatClock(date: Date, use24Hour: boolean, showSeconds: boolean): {
  time: string;
  period: string;
  dateShort: string;
  dateFull: string;
} {
  let hours = date.getHours();
  const minutes = String(date.getMinutes()).padStart(2, '0');
  const seconds = String(date.getSeconds()).padStart(2, '0');
  let period = '';
  if (!use24Hour) {
    period = hours >= 12 ? 'PM' : 'AM';
    hours = hours % 12 || 12;
  }
  const hourStr = use24Hour ? String(hours).padStart(2, '0') : String(hours);
  const time = showSeconds ? `${hourStr}:${minutes}:${seconds}` : `${hourStr}:${minutes}`;

  const dateShort = date.toLocaleDateString('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
  });
  const dateFull = date.toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
  });

  return { time, period, dateShort, dateFull };
}

export function hexToRgba(hex: string, alpha: number): string {
  const clean = hex.replace('#', '');
  if (clean.length !== 6) return `rgba(16, 17, 22, ${alpha})`;
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  return `rgba(${r}, ${g}, ${b}, ${Math.max(0, Math.min(1, alpha))})`;
}

export function getIconBorderRadius(shape: NexusConfig['appearance']['iconShape'], size: number): string {
  switch (shape) {
    case 'circle':
      return '9999px';
    case 'square':
      return `${Math.round(size * 0.14)}px`;
    case 'rounded':
      return `${Math.round(size * 0.24)}px`;
    case 'squircle':
    default:
      return `${Math.round(size * 0.31)}px`;
  }
}

export function formatDuration(totalSeconds: number): string {
  const s = Math.max(0, Math.floor(totalSeconds));
  const mins = Math.floor(s / 60);
  const secs = s % 60;
  return `${mins}:${String(secs).padStart(2, '0')}`;
}
