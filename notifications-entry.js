import { LocalNotifications } from '@capacitor/local-notifications';

const EVENT_ID_BASE = 100000;
const EVENT_ID_RANGE = 450000;
const LEARNING_ID_BASE = 700000;
const LEARNING_LIMIT = 120;
const INTERVAL_MS = 3.5 * 60 * 60 * 1000;

function stableId(value, base, range) {
  let h = 2166136261;
  for (const ch of String(value)) {
    h ^= ch.charCodeAt(0);
    h = Math.imul(h, 16777619);
  }
  return base + (h >>> 0) % range;
}

async function ensureChannel() {
  try {
    await LocalNotifications.createChannel({
      id: 'learnlog-reminders',
      name: 'یادآوری‌های LearnLog',
      description: 'یادآوری مناسبت‌ها و مرور یادگیری‌ها',
      importance: 5,
      visibility: 1
    });
  } catch (_) {}
}

async function requestPermission() {
  let p = await LocalNotifications.checkPermissions();
  if (p.display !== 'granted') p = await LocalNotifications.requestPermissions();
  if (p.display === 'granted') {
    await ensureChannel();
    try {
      let exact = await LocalNotifications.checkExactNotificationSetting();
      if (exact.exact_alarm !== 'granted') {
        await LocalNotifications.changeExactNotificationSetting();
      }
    } catch (e) {
      console.warn('دسترسی زمان‌بندی دقیق بررسی نشد', e);
    }
  }
  return p.display === 'granted';
}

async function testNotification() {
  const ok = await requestPermission();
  if (!ok) throw new Error('مجوز نمایش اعلان فعال نیست.');
  await LocalNotifications.schedule({
    notifications: [{
      id: 999999,
      title: 'آزمایش اعلان LearnLog',
      body: 'اگر این پیام را می‌بینی، اعلان‌های گوشی درست کار می‌کنند.',
      channelId: 'learnlog-reminders',
      schedule: { at: new Date(Date.now() + 5000), allowWhileIdle: true }
    }]
  });
  return true;
}

async function schedule({ events = [], notes = [], learningStartAt = null } = {}) {
  const p = await LocalNotifications.checkPermissions();
  if (p.display !== 'granted') return false;
  await ensureChannel();

  const pending = await LocalNotifications.getPending();
  const old = (pending.notifications || []).filter(n =>
    (n.id >= EVENT_ID_BASE && n.id < EVENT_ID_BASE + EVENT_ID_RANGE) ||
    (n.id >= LEARNING_ID_BASE && n.id < LEARNING_ID_BASE + LEARNING_LIMIT)
  );
  if (old.length) await LocalNotifications.cancel({ notifications: old.map(n => ({ id: n.id })) });

  const now = Date.now();
  const notifications = [];
  for (const event of events) {
    if (!event.eventDate || !event.title) continue;
    const eventDay = new Date(event.eventDate + 'T09:00:00');
    const remindAt = new Date(eventDay.getTime() - 5 * 86400000);
    if (remindAt.getTime() <= now) continue;
    const id = stableId(event.id || event.title + event.eventDate, EVENT_ID_BASE, EVENT_ID_RANGE);
    notifications.push({
      id,
      title: 'یادآوری مناسبت ایرانی',
      body: '۵ روز مانده: ' + event.title,
      channelId: 'learnlog-reminders',
      schedule: { at: remindAt, allowWhileIdle: true, repeats: false },
      extra: { type: 'event', eventId: event.id || '' }
    });
  }

  if (notes.length && learningStartAt) {
    const ordered = [...notes].sort((a, b) => String(a.createdAt || '').localeCompare(String(b.createdAt || '')));
    const start = new Date(learningStartAt).getTime();
    const elapsed = now - start;
    const firstIndex = elapsed < 30000 ? 0 : Math.max(0, Math.floor(elapsed / INTERVAL_MS) + 1);
    for (let offset = 0; offset < LEARNING_LIMIT; offset++) {
      const cycleIndex = firstIndex + offset;
      const note = ordered[cycleIndex % ordered.length];
      const plannedAt = start + cycleIndex * INTERVAL_MS;
      const at = new Date(plannedAt <= now ? now + 2000 : plannedAt);
      notifications.push({
        id: LEARNING_ID_BASE + (cycleIndex % LEARNING_LIMIT),
        title: 'وقت مرور یادگیری در LearnLog ✦',
        body: note.title || 'یادگیری ذخیره‌شده‌ات را مرور کن',
        channelId: 'learnlog-reminders',
        schedule: { at, allowWhileIdle: true, repeats: false },
        extra: { type: 'learning', noteId: note.id || '' }
      });
    }
  }

  if (notifications.length) {
    await LocalNotifications.schedule({ notifications });
  }
  return true;
}

window.LearnLogNotifications = { requestPermission, schedule, testNotification };
