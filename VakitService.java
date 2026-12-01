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
import android.graphics.Color;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.widget.RemoteViews;

import androidx.core.app.NotificationCompat;

import java.util.Calendar;
import java.util.TimeZone;

/** Bildirim çubuğunda sabit duran namaz vakti bildirimi. */
public class VakitService extends Service {
    static final String CHANNEL = "vakit_sabit";
    static final int NOTIF_ID = 4711;
    static final String[] AD = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};
    static final String[] KALAN = {"Sabaha", "Güneşe", "Öğleye", "İkindiye", "Akşama", "Yatsıya"};
    static final String[] HJM = {"Muharrem", "Safer", "Rebiülevvel", "Rebiülahir", "Cemaziyelevvel", "Cemaziyelahir",
            "Recep", "Şaban", "Ramazan", "Şevval", "Zilkade", "Zilhicce"};
    static final int TURUNCU = Color.parseColor("#E8590C");

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            guncelle();
        } catch (Throwable e) {
            yedekBildirim();
        }
        return START_STICKY;
    }

    void kanalOlustur() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Namaz vakitleri", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Sıradaki vakit ve kalan süre");
            ch.setShowBadge(false);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
    }

    /** Bir şey ters giderse uygulama kapanmasın: sade bir bildirim göster. */
    void yedekBildirim() {
        try {
            kanalOlustur();
            Notification n = new NotificationCompat.Builder(this, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_menu_today)
                    .setContentTitle("Namaz vakitleri")
                    .setOngoing(true)
                    .setSilent(true)
                    .build();
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Throwable e) {
            stopSelf();
        }
    }

    static String hhmm(int m) {
        m = ((m % 1440) + 1440) % 1440;
        return String.format("%02d:%02d", m / 60, m % 60);
    }

    static String hicri(int y, int mo, int d) {
        if (Build.VERSION.SDK_INT < 26) return "";
        try {
            java.time.chrono.HijrahDate h = java.time.chrono.HijrahDate.from(java.time.LocalDate.of(y, mo, d));
            int hm = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR);
            int hd = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH);
            return "≈ " + hd + " " + HJM[hm - 1];
        } catch (Throwable e) {
            return "";
        }
    }

    /** Altı vakitlik satırı doldurur; içinde bulunulan vakit turuncu olur. */
    static void satirDoldur(RemoteViews rv, int[] t, int cur, int[] nId, int[] tId) {
        for (int i = 0; i < 6; i++) {
            rv.setTextViewText(nId[i], AD[i]);
            rv.setTextViewText(tId[i], hhmm(t[i]));
            if (i == cur) {
                rv.setTextColor(nId[i], TURUNCU);
                rv.setTextColor(tId[i], TURUNCU);
            }
        }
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
        int sonIdx;
        int sonDk;
        if (idx < 0) {
            Calendar y2 = (Calendar) c.clone();
            y2.add(Calendar.DAY_OF_MONTH, 1);
            int[] t2 = VakitHesap.times(lat, lon, y2.get(Calendar.YEAR), y2.get(Calendar.MONTH) + 1, y2.get(Calendar.DAY_OF_MONTH), sa);
            sonraki = gece + 86400000L + t2[0] * 60000L;
            sonIdx = 0;
            sonDk = t2[0];
        } else {
            sonraki = gece + t[idx] * 60000L;
            sonIdx = idx;
            sonDk = t[idx];
        }
        // Şu an içinde bulunulan vakit (imsaktan önce ve yatsıdan sonra: yatsı)
        int cur = (idx <= 0) ? 5 : idx - 1;

        int[] nId = {R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5};
        int[] tId = {R.id.t0, R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5};

        RemoteViews dar = new RemoteViews(getPackageName(), R.layout.vakit_dar);
        satirDoldur(dar, t, cur, nId, tId);

        RemoteViews genis = new RemoteViews(getPackageName(), R.layout.vakit_genis);
        satirDoldur(genis, t, cur, nId, tId);
        genis.setTextViewText(R.id.sehir, sehir);
        genis.setTextViewText(R.id.hicri, hicri(y, m, d));
        genis.setTextViewText(R.id.kalanAd, KALAN[sonIdx]);
        long base = SystemClock.elapsedRealtime() + (sonraki - simdi);
        genis.setChronometer(R.id.kalan, base, null, true);
        if (Build.VERSION.SDK_INT >= 24) genis.setChronometerCountDown(R.id.kalan, true);

        kanalOlustur();
        boolean ozel = true;
        try {
            dar.apply(this, new android.widget.FrameLayout(this));
            genis.apply(this, new android.widget.FrameLayout(this));
        } catch (Throwable e) {
            ozel = false;
        }
        StringBuilder metin = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            metin.append(i == cur ? "▶ " : "    ").append(AD[i]).append("  ").append(hhmm(t[i]));
            if (i < 5) metin.append("\n");
        }

        Intent open = getPackageManager().getLaunchIntentForPackage(getPackageName());
        PendingIntent tap = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder nb = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_vakit)
                .setContentTitle(AD[sonIdx] + " " + hhmm(sonDk))
                .setContentText(sehir)
                .setSubText(AD[sonIdx] + ":" + hhmm(sonDk));
        if (ozel) {
            nb.setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                    .setCustomContentView(dar)
                    .setCustomBigContentView(genis);
        } else {
            nb.setStyle(new NotificationCompat.BigTextStyle().bigText(metin.toString()));
        }
        Notification n = nb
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
