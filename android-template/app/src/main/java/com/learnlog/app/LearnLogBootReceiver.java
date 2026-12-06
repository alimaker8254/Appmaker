package com.learnlog.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class LearnLogBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = context.getSharedPreferences(LearnLogPersistentPlugin.PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean("active", false)) return;
        long start = prefs.getLong("startAt", 0L);
        int index = prefs.getInt("index", 0);
        long interval = LearnLogPersistentPlugin.INTERVAL;
        long next = start + (long)(index + 1) * interval;
        if (next <= System.currentTimeMillis()) next = System.currentTimeMillis() + 1000L;
        LearnLogPersistentPlugin.scheduleNext(context, next);
    }
}
