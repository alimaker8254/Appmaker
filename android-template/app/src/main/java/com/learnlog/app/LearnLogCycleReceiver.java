package com.learnlog.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class LearnLogCycleReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        LearnLogPersistentPlugin.updateFromReceiver(context);
    }
}
