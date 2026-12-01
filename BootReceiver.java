package com.takvimim.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.content.ContextCompat;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        try {
            if (ctx.getSharedPreferences("vakit", Context.MODE_PRIVATE).contains("lat")) {
                ContextCompat.startForegroundService(ctx, new Intent(ctx, VakitService.class));
            }
        } catch (Exception e) { }
    }
}
