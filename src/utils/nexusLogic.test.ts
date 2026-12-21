import test from 'node:test';
import assert from 'node:assert/strict';
import {
  normalizeSearchText,
  filterAndSortApps,
  toggleDockApp,
  reorderList,
  groupNotifications,
  getAnimationTiming,
  parseImportedConfig,
  formatDuration,
  getIconBorderRadius,
} from './nexusLogic';
import { APP_CATALOG, SEED_NOTIFICATIONS, DEFAULT_CONFIG } from '../data/catalog';

test('normalizeSearchText strips Vietnamese diacritics and maps đ/Đ', () => {
  assert.equal(normalizeSearchText('Cài đặt hệ thống'), 'cai dat he thong');
  assert.equal(normalizeSearchText('Đường dẫn Máy ảnh'), 'duong dan may anh');
  assert.equal(normalizeSearchText('  Tin Nhắn  '), 'tin nhan');
});

test('filterAndSortApps filters by name, package, and shortcut case-insensitively', () => {
  const cam = filterAndSortApps(APP_CATALOG, 'cam', 'All', 'alpha');
  assert.equal(cam.length, 1);
  assert.equal(cam[0].id, 'camera');

  const portrait = filterAndSortApps(APP_CATALOG, 'portrait', 'All', 'alpha');
  assert.equal(portrait[0].id, 'camera');
});

test('filterAndSortApps filters by category and sorts by recency', () => {
  const media = filterAndSortApps(APP_CATALOG, '', 'Media', 'recent');
  assert.ok(media.length >= 4);
  for (let i = 1; i < media.length; i++) {
    assert.ok(media[i].lastUsedMinutesAgo >= media[i - 1].lastUsedMinutesAgo);
  }
});

test('toggleDockApp pins, unpins, and respects maxApps cap', () => {
  const initial = ['phone', 'messages', 'browser', 'camera'];
  assert.deepEqual(toggleDockApp(initial, 'messages', 5), ['phone', 'browser', 'camera']);
  assert.deepEqual(toggleDockApp(initial, 'music', 5), ['phone', 'messages', 'browser', 'camera', 'music']);
  assert.deepEqual(toggleDockApp(['a', 'b', 'c', 'd'], 'e', 4), ['a', 'b', 'c', 'e']);
});

test('reorderList moves elements without mutating source', () => {
  const src = ['a', 'b', 'c', 'd'];
  const res = reorderList(src, 0, 2);
  assert.deepEqual(res, ['b', 'c', 'a', 'd']);
  assert.deepEqual(src, ['a', 'b', 'c', 'd']);
  assert.deepEqual(reorderList(src, 1, 1), src);
});

test('groupNotifications groups by app or flattens cleanly', () => {
  const grouped = groupNotifications(SEED_NOTIFICATIONS, true);
  const messagesGroup = grouped.find((g) => g.group === 'Messages');
  assert.ok(messagesGroup);
  assert.equal(messagesGroup.items.length, 2);

  const flat = groupNotifications(SEED_NOTIFICATIONS, false);
  assert.equal(flat.length, 1);
  assert.equal(flat[0].items.length, SEED_NOTIFICATIONS.length);
});

test('getAnimationTiming respects reduced motion and scales by speed', () => {
  const reduced = getAnimationTiming('expressive', 1, true);
  assert.equal(reduced.durationMs, 0);

  const normal = getAnimationTiming('smooth', 1, false);
  const fast = getAnimationTiming('smooth', 2, false);
  assert.equal(fast.durationMs, Math.round(normal.durationMs / 2));
});

test('parseImportedConfig validates JSON and merges partial configs safely', () => {
  const bad = parseImportedConfig('{not valid');
  assert.equal(bad.ok, false);

  const ok = parseImportedConfig(JSON.stringify({ dock: { maxApps: 6 } }));
  assert.equal(ok.ok, true);
  if (ok.ok) {
    assert.equal(ok.config.dock.maxApps, 6);
    assert.equal(ok.config.appearance.themeMode, DEFAULT_CONFIG.appearance.themeMode);
  }
});

test('formatDuration and getIconBorderRadius format deterministically', () => {
  assert.equal(formatDuration(92), '1:32');
  assert.equal(formatDuration(0), '0:00');
  assert.equal(getIconBorderRadius('circle', 48), '9999px');
  assert.equal(getIconBorderRadius('squircle', 50), '16px');
});
