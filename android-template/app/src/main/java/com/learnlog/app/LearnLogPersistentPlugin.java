package com.learnlog.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;
import androidx.core.app.NotificationCompat;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONArray;
import org.json.JSONException;

@CapacitorPlugin(name = "LearnLogPersistent")
public class LearnLogPersistentPlugin extends Plugin {
    static final String PREFS = "learnlog_persistent_cycle";
    static final String CHANNEL = "learnlog-persistent";
    static final int NOTIFICATION_ID = 880031;
    static final long INTERVAL = 3L * 60L * 60L * 1000L + 30L * 60L * 1000L;

    @PluginMethod
    public void syncCycle(PluginCall call) {
        String titlesJson = call.getString("titles", "[]");
        long startAt = call.getLong("startAt", 0L);
        if (startAt <= 0) {
            call.reject("زمان شروع یادگیری مشخص نیست.");
            return;
        }
        try {
            JSONArray titles = new JSONArray(titlesJson);
            SharedPreferences prefs = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            boolean fresh = !prefs.getBoolean("active", false);
            prefs.edit().putString("titles", titles.toString()).putLong("startAt", startAt)
                .putBoolean("active", titles.length() > 0).apply();
            if (titles.length() == 0) {
                cancelCycle();
                call.resolve();
                return;
            }
            ensureChannel();
            if (fresh) {
                prefs.edit().putInt("index", 0).apply();
                showNotification(titles.optString(0, "یادگیری ذخیره‌شده"));
                scheduleAt(System.currentTimeMillis() + INTERVAL);
            } else {
                ensureNextAlarm(prefs);
                if (Build.VERSION.SDK_INT >= 23 && !NotificationManagerCompatHelper.enabled(getContext())) {
                    call.reject("اعلان‌های برنامه در تنظیمات اندروید خاموش‌اند.");
                    return;
                }
            }
            call.resolve();
        } catch (JSONException e) {
            call.reject("فهرست یادگیری‌ها معتبر نیست.", e);
        }
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "یادگیری‌های LearnLog", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("اعلان ثابت برای مرور یادگیری‌ها");
            channel.setShowBadge(false);
            getContext().getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private void showNotification(String title) {
        Intent launch = getContext().getPackageManager().getLaunchIntentForPackage(getContext().getPackageName());
        PendingIntent content = launch == null ? null : PendingIntent.getActivity(getContext(), 880032, launch,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        NotificationCompat.Builder builder = new NotificationCompat.Builder(getContext(), CHANNEL)
            .setSmallIcon(getContext().getApplicationInfo().icon)
            .setContentTitle("یادگیری بعدی در LearnLog")
            .setContentText(title)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(title))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        if (content != null) builder.setContentIntent(content);
        getContext().getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, builder.build());
    }

    private void scheduleAt(long at) {
        AlarmManager alarms = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(getContext(), LearnLogCycleReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(getContext(), 880033, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        try {
            if (Build.VERSION.SDK_INT >= 23) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else alarms.setExact(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    private void ensureNextAlarm(SharedPreferences prefs) {
        long start = prefs.getLong("startAt", 0L);
        long now = System.currentTimeMillis();
        int index = prefs.getInt("index", 0);
        long next = start + (long)(index + 1) * INTERVAL;
        if (next <= now) next = now + 1000L;
        scheduleAt(next);
    }

    private void cancelCycle() {
        AlarmManager alarms = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(getContext(), LearnLogCycleReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(getContext(), 880033, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        alarms.cancel(pi);
        getContext().getSystemService(NotificationManager.class).cancel(NOTIFICATION_ID);
    }

    static void updateFromReceiver(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean("active", false)) return;
        try {
            JSONArray titles = new JSONArray(prefs.getString("titles", "[]"));
            if (titles.length() == 0) return;
            int index = (prefs.getInt("index", 0) + 1) % titles.length();
            prefs.edit().putInt("index", index).apply();
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = new NotificationChannel(CHANNEL, "یادگیری‌های LearnLog", NotificationManager.IMPORTANCE_DEFAULT);
                context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
            }
            Notification notification = new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(context.getApplicationInfo().icon)
                .setContentTitle("یادگیری بعدی در LearnLog")
                .setContentText(titles.optString(index, "یادگیری ذخیره‌شده"))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(titles.optString(index, "یادگیری ذخیره‌شده")))
                .setOngoing(true).setAutoCancel(false).setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT).build();
            context.getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification);
            scheduleNext(context, System.currentTimeMillis() + INTERVAL);
        } catch (JSONException ignored) {}
    }

    static void scheduleNext(Context context, long at) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, LearnLogCycleReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(context, 880033, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        try {
            if (Build.VERSION.SDK_INT >= 23) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else alarms.setExact(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }
}

final class NotificationManagerCompatHelper {
    static boolean enabled(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm.areNotificationsEnabled();
    }
}
