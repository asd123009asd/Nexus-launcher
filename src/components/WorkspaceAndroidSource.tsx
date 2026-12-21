import { useState } from 'react';
import { Check, Copy, Download, FileCode2, FolderTree } from 'lucide-react';
import { ANDROID_PHASE1_FILES } from '../data/androidProject';
import { hexToRgba } from '../utils/nexusLogic';
import type { ThemeMode } from '../types/nexus';

interface WorkspaceAndroidSourceProps {
  themeMode: ThemeMode;
  accent: string;
  onDownloadZip: () => void;
}

export function WorkspaceAndroidSource({
  themeMode,
  accent,
  onDownloadZip,
}: WorkspaceAndroidSourceProps) {
  const [selectedPath, setSelectedPath] = useState(ANDROID_PHASE1_FILES[0].path);
  const [copied, setCopied] = useState(false);

  const activeFile = ANDROID_PHASE1_FILES.find((f) => f.path === selectedPath) ?? ANDROID_PHASE1_FILES[0];
  const isLight = themeMode === 'light';
  const muted = isLight ? 'text-[#5C6170]' : 'text-[#A3A5B3]';
  const border = isLight ? 'border-black/10' : 'border-white/10';
  const card = isLight ? 'bg-white' : 'bg-[#101116]';

  async function handleCopy() {
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Android Studio Project · v1.0.0</h1>
          <p className={`mt-1 max-w-2xl text-sm ${muted}`}>
            This browser environment cannot compile APKs directly. Below is the stabilized Phase 6 (v1.0.0) Kotlin, Jetpack Compose, Material 3, and Gradle Kotlin DSL project extended with OPPO ColorOS 17 compatibility, OEM-safe intent fallbacks, and runtime Diagnostics.
          </p>
        </div>
        <button
          type="button"
          onClick={onDownloadZip}
          className="flex items-center gap-2 rounded-xl px-4 py-2.5 text-xs font-semibold transition-transform active:scale-95"
          style={{ backgroundColor: accent, color: '#050507' }}
        >
          <Download size={14} /> Download v1.0.0 ZIP
        </button>
      </div>

      <div className="grid gap-5 lg:grid-cols-[290px_1fr]">
        <aside className={`flex flex-col gap-2 rounded-2xl border p-3 ${border} ${card}`}>
          <div className={`flex items-center gap-2 border-b px-2 pb-2.5 text-xs font-semibold ${border}`}>
            <FolderTree size={14} style={{ color: accent }} />
            <span>NEXUSLauncher-v1.0 ({ANDROID_PHASE1_FILES.length} files)</span>
          </div>
          <div className="flex max-h-[540px] flex-col gap-0.5 overflow-y-auto">
            {ANDROID_PHASE1_FILES.map((file) => {
              const active = file.path === activeFile.path;
              const shortName = file.path.split('/').pop() ?? file.path;
              const dir = file.path.includes('/') ? file.path.slice(0, file.path.lastIndexOf('/')) : 'root';
              return (
                <button
                  key={file.path}
                  type="button"
                  onClick={() => setSelectedPath(file.path)}
                  className="flex flex-col items-start rounded-xl px-2.5 py-2 text-left transition-colors"
                  style={{
                    backgroundColor: active ? hexToRgba(accent, 0.14) : 'transparent',
                    color: active ? accent : undefined,
                  }}
                >
                  <span className="flex w-full items-center gap-1.5 text-xs font-medium">
                    <FileCode2 size={12} className="shrink-0 opacity-70" />
                    <span className="truncate">{shortName}</span>
                  </span>
                  <span className={`truncate pl-4 font-mono text-[10px] ${active ? 'opacity-80' : muted}`}>
                    {dir}
                  </span>
                </button>
              );
            })}
          </div>
        </aside>

        <section className={`flex min-w-0 flex-col overflow-hidden rounded-2xl border ${border} ${card}`}>
          <div className={`flex flex-wrap items-center justify-between gap-2 border-b px-4 py-3 ${border}`}>
            <div className="min-w-0">
              <div className="truncate font-mono text-xs font-semibold">{activeFile.path}</div>
              <div className={`truncate text-[11px] ${muted}`}>{activeFile.summary}</div>
            </div>
            <button
              type="button"
              onClick={handleCopy}
              className={`flex shrink-0 items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-medium ${border}`}
            >
              {copied ? <Check size={13} style={{ color: accent }} /> : <Copy size={13} />}
              {copied ? 'Copied' : 'Copy'}
            </button>
          </div>
          <pre
            className={`max-h-[540px] overflow-auto p-4 font-mono text-xs leading-relaxed ${
              activeFile.language === 'markdown' ? 'whitespace-pre-wrap break-words font-sans text-[13px]' : ''
            }`}
            style={{
              backgroundColor: isLight ? '#F8F9FC' : '#07080B',
              color: isLight ? '#181C26' : '#DCE2EE',
            }}
          >
            <code>{activeFile.content}</code>
          </pre>
        </section>
      </div>

      <div className={`grid gap-4 rounded-2xl border p-4 text-xs sm:grid-cols-3 ${border} ${card}`}>
        <div>
          <div className="font-semibold">Phase 6 + ColorOS 17 Compatibility</div>
          <p className={`mt-1 leading-relaxed ${muted}`}>
            Preserves Phases 1–5 plus v1.0.0 stabilization, runtime OS/SDK/ColorOS Diagnostics screen, OEM-safe intent fallbacks, onNewIntent() home return, WallpaperManager policy guards, display cutout insets, and zero hidden/privileged APIs.
          </p>
        </div>
        <div>
          <div className="font-semibold">Build & Release APK</div>
          <p className={`mt-1 font-mono text-[11px] leading-relaxed ${muted}`}>
            ./gradlew assembleRelease{'\n'}
            adb install -r app-release.apk
          </p>
        </div>
        <div>
          <div className="font-semibold">Signing & Device QA</div>
          <p className={`mt-1 leading-relaxed ${muted}`}>
            Configure optional keystore.properties or NEXUS_* env vars (zero hardcoded secrets). Open in Android Studio to generate gradlew and run the ColorOS 17 device checklist on OPPO Reno 15 F 5G.
          </p>
        </div>
      </div>
    </div>
  );
}
