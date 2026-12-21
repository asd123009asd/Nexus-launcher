import {
  Phone,
  MessageSquare,
  Globe,
  Camera,
  Image as ImageIcon,
  Music,
  Video,
  MapPin,
  Calendar,
  Clock,
  Mail,
  FileText,
  Folder,
  Settings,
  Terminal,
  Calculator,
  Compass,
  BookOpen,
  Cloud,
  Shield,
  Wallet,
  Mic,
  Radio,
  Code2,
} from 'lucide-react';
import type { AppIconName, IconShape, ThemeMode } from '../types/nexus';
import { getIconBorderRadius, hexToRgba } from '../utils/nexusLogic';

const ICON_MAP: Record<AppIconName, typeof Phone> = {
  phone: Phone,
  message: MessageSquare,
  globe: Globe,
  camera: Camera,
  image: ImageIcon,
  music: Music,
  video: Video,
  map: MapPin,
  calendar: Calendar,
  clock: Clock,
  mail: Mail,
  'file-text': FileText,
  folder: Folder,
  settings: Settings,
  terminal: Terminal,
  calculator: Calculator,
  compass: Compass,
  'book-open': BookOpen,
  cloud: Cloud,
  shield: Shield,
  wallet: Wallet,
  mic: Mic,
  radio: Radio,
  code: Code2,
};

interface AppGlyphProps {
  icon: AppIconName;
  tint: string;
  size: number;
  shape: IconShape;
  themeMode: ThemeMode;
  accent?: string;
}

export function AppGlyph({ icon, tint, size, shape, themeMode, accent }: AppGlyphProps) {
  const Icon = ICON_MAP[icon] ?? Globe;
  const radius = getIconBorderRadius(shape, size);
  const iconSize = Math.round(size * 0.44);
  const isLight = themeMode === 'light';
  const color = accent || tint;

  return (
    <span
      className="flex shrink-0 items-center justify-center border transition-transform duration-150"
      style={{
        width: `${size}px`,
        height: `${size}px`,
        borderRadius: radius,
        background: isLight
          ? `linear-gradient(155deg, ${hexToRgba(color, 0.14)}, rgba(255,255,255,0.92))`
          : `linear-gradient(155deg, ${hexToRgba(color, 0.2)}, rgba(25, 27, 35, 0.86))`,
        borderColor: isLight ? 'rgba(17, 19, 26, 0.1)' : hexToRgba(color, 0.24),
        color: isLight ? '#181B24' : color,
      }}
    >
      <Icon size={iconSize} strokeWidth={1.85} />
    </span>
  );
}
