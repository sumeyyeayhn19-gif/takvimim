package com.takvimim.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

import java.util.Calendar;
import java.util.TimeZone;

/** Bildirim çubuğunda sabit duran namaz vakti bildirimi. */
public class VakitService extends Service {
    static final String CHANNEL = "vakit_sabit";
    static final int NOTIF_ID = 4711;
    static final String[] AD = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        guncelle();
        return START_STICKY;
    }

    static String hhmm(int m) {
        m = ((m % 1440) + 1440) % 1440;
        return String.format("%02d:%02d", m / 60, m % 60);
    }

    void guncelle() {
        SharedPreferences p = getSharedPreferences("vakit", Context.MODE_PRIVATE);
        double lat = 41.01, lon = 28.98;
        try { lat = Double.parseDouble(p.getString("lat", "41.01")); } catch (Exception e) { }
        try { lon = Double.parseDouble(p.getString("lon", "28.98")); } catch (Exception e) { }
        boolean sa = "sa".equals(p.getString("mt", ""));
        String sehir = p.getString("city", "İstanbul");

        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));
        int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH) + 1, d = c.get(Calendar.DAY_OF_MONTH);
        Calendar g = (Calendar) c.clone();
        g.set(Calendar.HOUR_OF_DAY, 0); g.set(Calendar.MINUTE, 0); g.set(Calendar.SECOND, 0); g.set(Calendar.MILLISECOND, 0);
        long gece = g.getTimeInMillis();
        long simdi = System.currentTimeMillis();

        int[] t = VakitHesap.times(lat, lon, y, m, d, sa);
        int idx = -1;
        for (int i = 0; i < 6; i++) {
            if (gece + t[i] * 60000L > simdi) { idx = i; break; }
        }
        long sonraki;
        String sonAd;
        int sonDk;
        if (idx < 0) {
            Calendar y2 = (Calendar) c.clone();
            y2.add(Calendar.DAY_OF_MONTH, 1);
            int[] t2 = VakitHesap.times(lat, lon, y2.get(Calendar.YEAR), y2.get(Calendar.MONTH) + 1, y2.get(Calendar.DAY_OF_MONTH), sa);
            sonraki = gece + 86400000L + t2[0] * 60000L;
            sonAd = "İmsak";
            sonDk = t2[0];
        } else {
            sonraki = gece + t[idx] * 60000L;
            sonAd = AD[idx];
            sonDk = t[idx];
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            boolean vurgu = (i == idx) || (idx < 0 && i == 0);
            sb.append(vurgu ? "▶ " : "    ").append(AD[i]).append("  ").append(hhmm(t[i]));
            if (i < 5) sb.append("\n");
        }

        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Namaz vakitleri", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Sıradaki vakit ve kalan süre");
            ch.setShowBadge(false);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }

        Intent open = getPackageManager().getLaunchIntentForPackage(getPackageName());
        PendingIntent tap = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_today)
                .setContentTitle(sonAd + " " + hhmm(sonDk) + (idx < 0 ? " (yarın)" : ""))
                .setContentText(sehir + " · kalan süre sağda")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(sb.toString()).setBigContentTitle(sehir + " namaz vakitleri"))
                .setWhen(sonraki)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setContentIntent(tap)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }

        // Sıradaki vakitte yeniden güncelle
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(this, 1, new Intent(this, AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long at = sonraki + 1000;
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Exception e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }
}
