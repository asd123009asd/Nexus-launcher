import { ArrowDown, ArrowUp, Eye, EyeOff, Plus, Trash2 } from 'lucide-react';
import type { NexusConfig, NexusWidgetInstance, WidgetKind } from '../types/nexus';
import { WIDGET_CATALOG } from '../data/catalog';
import { hexToRgba } from '../utils/nexusLogic';

interface WorkspaceWidgetsProps {
  config: NexusConfig;
  accent: string;
  onAddWidget: (kind: WidgetKind, page: number, span: 1 | 2) => void;
  onRemoveWidget: (id: string) => void;
  onToggleVisibility: (id: string) => void;
  onToggleSpan: (id: string) => void;
  onMoveWidget: (index: number, direction: -1 | 1) => void;
  onUpdateWidgetPage: (id: string, page: number) => void;
  onUpdateGlobalWidgets: (patch: Partial<NexusConfig['widgets']>) => void;
}

export function WorkspaceWidgets({
  config,
  accent,
  onAddWidget,
  onRemoveWidget,
  onToggleVisibility,
  onToggleSpan,
  onMoveWidget,
  onUpdateWidgetPage,
  onUpdateGlobalWidgets,
}: WorkspaceWidgetsProps) {
  const isLight = config.appearance.themeMode === 'light';
  const muted = isLight ? 'text-[#5C6170]' : 'text-[#A3A5B3]';
  const border = isLight ? 'border-black/10' : 'border-white/10';
  const card = isLight ? 'bg-white' : 'bg-[#101116]';

  const getTitle = (w: NexusWidgetInstance) =>
    WIDGET_CATALOG.find((c) => c.kind === w.kind)?.title ?? w.kind;

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Widget Environment</h1>
          <p className={`mt-1 text-sm ${muted}`}>
            Configure all 10 built-in desktop-inspired widgets across your home pages. Native Android AppWidgetHost support is planned in Phase 5.
          </p>
        </div>
        <div className={`flex items-center gap-4 rounded-xl border px-4 py-2.5 text-xs ${border} ${card}`}>
          <label className="flex items-center gap-2">
            <span className={muted}>Opacity</span>
            <input
              type="range"
              min={35}
              max={96}
              value={Math.round(config.widgets.globalTransparency * 100)}
              onChange={(e) => {
                const val = Number(e.target.value) / 100;
                onUpdateGlobalWidgets({
                  globalTransparency: val,
                  items: config.widgets.items.map((item) => ({ ...item, opacity: val })),
                });
              }}
              className="nexus-range w-24"
            />
          </label>
          <label className="flex items-center gap-2">
            <span className={muted}>Radius</span>
            <input
              type="range"
              min={8}
              max={32}
              value={config.widgets.globalRadius}
              onChange={(e) => {
                const val = Number(e.target.value);
                onUpdateGlobalWidgets({
                  globalRadius: val,
                  items: config.widgets.items.map((item) => ({ ...item, radius: val })),
                });
              }}
              className="nexus-range w-24"
            />
          </label>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        {/* Active Placed Widgets */}
        <section className={`flex flex-col gap-3 rounded-2xl border p-4 ${border} ${card}`}>
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold">Active on Home</h2>
            <span className={`nexus-tabular text-xs ${muted}`}>{config.widgets.items.length} widgets</span>
          </div>

          {config.widgets.items.length === 0 ? (
            <p className={`py-8 text-center text-xs ${muted}`}>
              No widgets placed. Add one from the catalog to populate your home screen.
            </p>
          ) : (
            <div className={`divide-y ${isLight ? 'divide-black/8' : 'divide-white/8'}`}>
              {config.widgets.items.map((w, idx) => (
                <div key={w.id} className="flex items-center justify-between gap-2 py-2.5">
                  <div className="min-w-0">
                    <div className="truncate text-sm font-medium">{getTitle(w)}</div>
                    <div className={`flex items-center gap-2 text-[11px] ${muted}`}>
                      <span>Page {w.page + 1}</span>
                      <span>·</span>
                      <span>{w.span === 2 ? 'Wide (2 col)' : 'Compact (1 col)'}</span>
                      <span>·</span>
                      <span>{w.visible ? 'Visible' : 'Hidden'}</span>
                    </div>
                  </div>
                  <div className="flex shrink-0 items-center gap-1">
                    <select
                      aria-label={`Assign ${getTitle(w)} page`}
                      value={w.page}
                      onChange={(e) => onUpdateWidgetPage(w.id, Number(e.target.value))}
                      className={`rounded-lg border px-2 py-1 text-[11px] outline-none ${border} ${card}`}
                    >
                      {Array.from({ length: config.general.homePagesCount }).map((_, p) => (
                        <option key={p} value={p}>P{p + 1}</option>
                      ))}
                    </select>
                    <button
                      type="button"
                      onClick={() => onToggleSpan(w.id)}
                      className={`rounded-lg border px-2 py-1 text-[11px] font-medium ${border}`}
                      title="Toggle widget width"
                    >
                      {w.span === 2 ? '1x' : '2x'}
                    </button>
                    <button
                      type="button"
                      onClick={() => onMoveWidget(idx, -1)}
                      disabled={idx === 0}
                      aria-label={`Move ${getTitle(w)} up`}
                      className="flex h-7 w-7 items-center justify-center rounded-lg hover:bg-white/10 disabled:opacity-30"
                    >
                      <ArrowUp size={13} />
                    </button>
                    <button
                      type="button"
                      onClick={() => onMoveWidget(idx, 1)}
                      disabled={idx === config.widgets.items.length - 1}
                      aria-label={`Move ${getTitle(w)} down`}
                      className="flex h-7 w-7 items-center justify-center rounded-lg hover:bg-white/10 disabled:opacity-30"
                    >
                      <ArrowDown size={13} />
                    </button>
                    <button
                      type="button"
                      onClick={() => onToggleVisibility(w.id)}
                      aria-label={`${w.visible ? 'Hide' : 'Show'} ${getTitle(w)}`}
                      className="flex h-7 w-7 items-center justify-center rounded-lg hover:bg-white/10"
                    >
                      {w.visible ? <Eye size={13} style={{ color: accent }} /> : <EyeOff size={13} className={muted} />}
                    </button>
                    <button
                      type="button"
                      onClick={() => onRemoveWidget(w.id)}
                      aria-label={`Remove ${getTitle(w)}`}
                      className="flex h-7 w-7 items-center justify-center rounded-lg text-rose-400 hover:bg-rose-500/10"
                    >
                      <Trash2 size={13} />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Catalog */}
        <section className={`flex flex-col gap-3 rounded-2xl border p-4 ${border} ${card}`}>
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold">Widget Catalog</h2>
            <span className={`text-xs ${muted}`}>10 native modules</span>
          </div>

          <div className="grid gap-2.5 sm:grid-cols-2">
            {WIDGET_CATALOG.map((item) => (
              <div
                key={item.kind}
                className={`flex flex-col justify-between gap-3 rounded-xl border p-3 ${border}`}
              >
                <div>
                  <div className="text-xs font-semibold">{item.title}</div>
                  <p className={`mt-0.5 text-[11px] leading-snug ${muted}`}>{item.description}</p>
                </div>
                <button
                  type="button"
                  onClick={() => onAddWidget(item.kind, 0, item.defaultSpan)}
                  className="flex items-center justify-center gap-1.5 rounded-lg py-1.5 text-xs font-medium transition-colors"
                  style={{ backgroundColor: hexToRgba(accent, 0.16), color: accent }}
                >
                  <Plus size={13} /> Add to Home
                </button>
              </div>
            ))}
          </div>

          <div className={`mt-1 flex flex-col gap-2 border-t pt-3 ${border}`}>
            <label className="flex flex-col gap-1 text-xs">
              <span className={muted}>Weather City</span>
              <input
                type="text"
                value={config.widgets.city}
                onChange={(e) => onUpdateGlobalWidgets({ city: e.target.value })}
                className={`rounded-xl border px-3 py-2 text-xs outline-none ${border} bg-transparent`}
              />
            </label>
          </div>
        </section>
      </div>
    </div>
  );
}
