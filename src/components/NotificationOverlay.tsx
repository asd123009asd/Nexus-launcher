import { Bell, ShieldCheck, Trash2, X } from 'lucide-react';
import type { NexusConfig, NexusNotification } from '../types/nexus';
import { groupNotifications, hexToRgba } from '../utils/nexusLogic';

interface NotificationOverlayProps {
  config: NexusConfig;
  notifications: NexusNotification[];
  accent: string;
  onClose: () => void;
  onGrantConsent: () => void;
  onRevokeConsent: () => void;
  onDismiss: (id: string) => void;
  onClearAll: () => void;
}

export function NotificationOverlay({
  config,
  notifications,
  accent,
  onClose,
  onGrantConsent,
  onRevokeConsent,
  onDismiss,
  onClearAll,
}: NotificationOverlayProps) {
  const isLight = config.appearance.themeMode === 'light';
  const blurEnabled = config.performance.enableBlur && !config.performance.lowMemoryFallback;
  const panelBg = isLight
    ? 'rgba(248, 249, 252, 0.94)'
    : hexToRgba(config.appearance.themeMode === 'amoled' ? '#0C0D12' : '#12151E', 0.92);
  const cardBg = isLight ? 'rgba(17, 19, 26, 0.05)' : 'rgba(245, 245, 250, 0.06)';
  const borderColor = isLight ? 'rgba(17, 19, 26, 0.09)' : 'rgba(245, 245, 250, 0.09)';
  const textMuted = isLight ? '#5C6170' : '#A3A5B3';

  const groups = groupNotifications(notifications, config.notifications.groupByApp);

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
        aria-label="Notification Dashboard"
        className="anim-panel flex max-h-full flex-col gap-3 overflow-y-auto border p-4 shadow-2xl"
        style={{
          borderRadius: `${Math.min(30, config.appearance.cornerRadius + 4)}px`,
          backgroundColor: panelBg,
          borderColor,
          color: isLight ? '#11131A' : '#F5F5FA',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-sm font-semibold">Notifications</h2>
            <p className="nexus-tabular text-[11px]" style={{ color: textMuted }}>
              {config.notifications.listenerConsentGranted
                ? `${notifications.length} active · Local only`
                : 'Permission required'}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close notifications"
            className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-white/10"
          >
            <X size={16} />
          </button>
        </div>

        {!config.notifications.listenerConsentGranted ? (
          <div className="flex flex-col items-center gap-3 rounded-2xl p-5 text-center" style={{ backgroundColor: cardBg }}>
            <ShieldCheck size={28} style={{ color: accent }} strokeWidth={1.6} />
            <div className="text-xs font-semibold">Notification Listener Consent</div>
            <p className="text-[11px] leading-relaxed" style={{ color: textMuted }}>
              On Android, NEXUS reads notifications only after you grant explicit NotificationListenerService access. Nothing leaves your device.
            </p>
            <button
              type="button"
              onClick={onGrantConsent}
              className="mt-1 w-full rounded-xl py-2.5 text-xs font-semibold transition-transform active:scale-[0.98]"
              style={{ backgroundColor: accent, color: '#050507' }}
            >
              Enable preview access
            </button>
          </div>
        ) : (
          <>
            {groups.length === 0 ? (
              <div className="flex flex-col items-center gap-2 rounded-2xl py-10 text-center" style={{ backgroundColor: cardBg }}>
                <Bell size={20} style={{ color: textMuted }} />
                <p className="text-xs font-medium">All caught up</p>
                <p className="text-[11px]" style={{ color: textMuted }}>No notifications in local history.</p>
              </div>
            ) : (
              <div className="flex flex-col gap-3">
                {groups.map(({ group, items }) => (
                  <div key={group} className="flex flex-col gap-1.5">
                    <div className="flex items-center justify-between text-[11px]" style={{ color: textMuted }}>
                      <span className="font-medium">{group}</span>
                      <span className="nexus-tabular">{items.length}</span>
                    </div>
                    {items.map((n) => (
                      <div
                        key={n.id}
                        className="flex items-start justify-between gap-2 rounded-2xl p-3"
                        style={{ backgroundColor: cardBg }}
                      >
                        <div className="min-w-0 flex-1">
                          <div className="flex items-center justify-between gap-2">
                            <span className="truncate text-xs font-semibold">{n.title}</span>
                            <span className="shrink-0 text-[10px]" style={{ color: textMuted }}>
                              {n.timestamp}
                            </span>
                          </div>
                          {config.notifications.showPreviews && (
                            <p className="mt-0.5 text-[11px] leading-snug" style={{ color: textMuted }}>
                              {n.body}
                            </p>
                          )}
                        </div>
                        <button
                          type="button"
                          onClick={() => onDismiss(n.id)}
                          aria-label={`Dismiss notification from ${n.title}`}
                          className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full hover:bg-white/10"
                          style={{ color: textMuted }}
                        >
                          <X size={12} />
                        </button>
                      </div>
                    ))}
                  </div>
                ))}
              </div>
            )}

            <div className="flex items-center justify-between border-t pt-2.5 text-[11px]" style={{ borderColor }}>
              <button
                type="button"
                onClick={onRevokeConsent}
                className="transition-colors hover:underline"
                style={{ color: textMuted }}
              >
                Revoke access
              </button>
              {notifications.length > 0 && (
                <button
                  type="button"
                  onClick={onClearAll}
                  className="flex items-center gap-1 font-medium transition-colors hover:opacity-80"
                  style={{ color: accent }}
                >
                  <Trash2 size={12} /> Clear all
                </button>
              )}
            </div>
          </>
        )}
      </div>
    </div>
  );
}
