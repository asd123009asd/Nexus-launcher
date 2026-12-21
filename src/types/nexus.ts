export type ThemeMode = 'amoled' | 'dark' | 'light';
export type AnimationPreset = 'minimal' | 'smooth' | 'expressive' | 'performance';
export type IconShape = 'squircle' | 'circle' | 'rounded' | 'square';
export type AppCategory = 'All' | 'Communication' | 'Media' | 'Productivity' | 'System' | 'Utilities';
export type DrawerMode = 'fullscreen' | 'floating';
export type DoubleTapAction = 'lock_preview' | 'app_drawer' | 'control_center' | 'notifications' | 'none';
export type WidgetKind =
  | 'digital_clock'
  | 'analog_clock'
  | 'calendar'
  | 'weather'
  | 'battery'
  | 'music'
  | 'system_info'
  | 'date_time'
  | 'notes'
  | 'quick_shortcuts';

export type WorkspaceTab = 'launcher' | 'widgets' | 'wallpapers' | 'settings' | 'android';

export type SettingsCategoryId =
  | 'general'
  | 'appearance'
  | 'home'
  | 'dock'
  | 'drawer'
  | 'widgets'
  | 'wallpapers'
  | 'animations'
  | 'gestures'
  | 'notifications'
  | 'performance'
  | 'backup'
  | 'about';

export type AppIconName =
  | 'phone'
  | 'message'
  | 'globe'
  | 'camera'
  | 'image'
  | 'music'
  | 'video'
  | 'map'
  | 'calendar'
  | 'clock'
  | 'mail'
  | 'file-text'
  | 'folder'
  | 'settings'
  | 'terminal'
  | 'calculator'
  | 'compass'
  | 'book-open'
  | 'cloud'
  | 'shield'
  | 'wallet'
  | 'mic'
  | 'radio'
  | 'code';

export interface NexusApp {
  id: string;
  name: string;
  packageName: string;
  category: Exclude<AppCategory, 'All'>;
  icon: AppIconName;
  tint: string;
  shortcuts: string[];
  lastUsedMinutesAgo: number;
  isFavorite?: boolean;
}

export interface NexusFolder {
  id: string;
  name: string;
  appIds: string[];
  page: number;
}

export interface NexusWidgetInstance {
  id: string;
  kind: WidgetKind;
  page: number;
  span: 1 | 2;
  visible: boolean;
  opacity: number;
  radius: number;
}

export interface NexusWallpaper {
  id: string;
  title: string;
  subtitle: string;
  src?: string;
  cssBackground?: string;
  accent: string;
  secondaryAccent: string;
  collection: 'AMOLED' | 'Minimal' | 'Custom';
}

export interface NexusNotification {
  id: string;
  appId: string;
  appName: string;
  title: string;
  body: string;
  timestamp: string;
  group: string;
  unread: boolean;
}

export interface SystemState {
  wifi: boolean;
  bluetooth: boolean;
  airplaneMode: boolean;
  brightness: number;
  volume: number;
  batteryLevel: number;
  charging: boolean;
}

export interface MusicTrack {
  title: string;
  artist: string;
  album: string;
  durationSec: number;
  elapsedSec: number;
  playing: boolean;
}

export interface NexusConfig {
  schemaVersion: number;
  general: {
    clock24Hour: boolean;
    showSeconds: boolean;
    defaultPage: number;
    homePagesCount: number;
    reduceMotion: boolean;
    deviceLabel: string;
  };
  appearance: {
    themeMode: ThemeMode;
    dynamicColorFromWallpaper: boolean;
    primaryAccent: string;
    secondaryAccent: string;
    blurIntensity: number;
    surfaceOpacity: number;
    cornerRadius: number;
    iconShape: IconShape;
  };
  home: {
    showTopStatusIsland: boolean;
    showSystemInfoInTopBar: boolean;
    showWeatherSummary: boolean;
    showHeroClock: boolean;
    showSearchBar: boolean;
    showPageIndicator: boolean;
    gridColumns: 4 | 5;
    iconSize: number;
    homePadding: number;
    showAppLabels: boolean;
    homeAppIds: string[];
    folders: NexusFolder[];
  };
  dock: {
    enabled: boolean;
    appIds: string[];
    maxApps: 4 | 5 | 6;
    iconSize: number;
    spacing: number;
    opacity: number;
    cornerRadius: number;
    showLabels: boolean;
    showDrawerTrigger: boolean;
  };
  drawer: {
    mode: DrawerMode;
    columns: 4 | 5;
    showCategories: boolean;
    showRecentRow: boolean;
    autoFocusSearch: boolean;
    sortOrder: 'alpha' | 'recent' | 'category';
    favoriteAppIds: string[];
  };
  widgets: {
    items: NexusWidgetInstance[];
    globalTransparency: number;
    globalRadius: number;
    noteText: string;
    city: string;
  };
  wallpapers: {
    activeId: string;
    favoriteIds: string[];
    historyIds: string[];
    customWallpapers: NexusWallpaper[];
    dimAmount: number;
  };
  animations: {
    preset: AnimationPreset;
    speed: number;
    dockSpring: boolean;
    pageTransitions: boolean;
  };
  gestures: {
    swipeUpDrawer: boolean;
    swipeDownControlCenter: boolean;
    doubleTapAction: DoubleTapAction;
    longPressEdit: boolean;
    horizontalSwipePages: boolean;
  };
  notifications: {
    listenerConsentGranted: boolean;
    groupByApp: boolean;
    showPreviews: boolean;
    showUnreadCount: boolean;
  };
  performance: {
    enableBlur: boolean;
    cacheAppIcons: boolean;
    lowMemoryFallback: boolean;
    limitFrameEffects: boolean;
  };
}

export interface AndroidSourceFile {
  path: string;
  phase: 'Phase 1' | 'Phase 2' | 'Phase 3' | 'Phase 4' | 'Phase 5' | 'Phase 6';
  language: 'kotlin' | 'xml' | 'gradle' | 'toml' | 'markdown';
  summary: string;
  content: string;
}
