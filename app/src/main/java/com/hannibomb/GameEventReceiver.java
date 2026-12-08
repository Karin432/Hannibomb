package com.hannibomb;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

/** Receives game foreground/background events emitted by the root daemon. */
public final class GameEventReceiver extends BroadcastReceiver {
    public static final String ACTION = "com.hannibomb.ACTION_GAME_EVENT";
    private static final String CHANNEL = "hannibomb_game_events_v2";
    private static final int ENTER_ID = 217;
    private static final int EXIT_ID = 218;

    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION.equals(intent.getAction())) return;
        String state = intent.getStringExtra("state");
        String pkg = intent.getStringExtra("package");
        String token = intent.getStringExtra("token");
        long timestamp = intent.getLongExtra("timestamp", 0L);
        String expected = context.getSharedPreferences("hannibomb_secure", Context.MODE_PRIVATE).getString("event_token", "");
        if (!("enter".equals(state) || "exit".equals(state))) return;
        if (pkg == null || !pkg.matches("[A-Za-z0-9_.]+")) return;
        if (expected == null || !expected.matches("[0-9a-f]{64}") || token == null || !token.matches("[0-9a-f]{64}")) return;
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), token.getBytes(StandardCharsets.US_ASCII))) return;
        long now = System.currentTimeMillis() / 1000L;
        if (timestamp <= 0L || Math.abs(now - timestamp) > 120L) return;

        String label = pkg;
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
            label = String.valueOf(pm.getApplicationLabel(info));
        } catch (Exception ignored) { }

        String profile = intent.getStringExtra("profile");
        String aiMode = intent.getStringExtra("ai_mode");
        postNotification(context, state, label, profile, aiMode);
        Intent service = new Intent(context, StatusService.class)
                .setAction(StatusService.ACTION_GAME_EVENT)
                .putExtra("state", state)
                .putExtra("package", pkg)
                .putExtra("label", label);
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service);
            else context.startService(service);
        } catch (Exception ignored) {
            // The event notification remains available even when a ROM blocks background service starts.
        }
    }

    private static void postNotification(Context context, String state, String label, String profile, String aiMode) {
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "HanniBomb · Status Game (Prioritas)", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Notifikasi saat AI Auto mendeteksi game masuk atau keluar");
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 70, 45, 90});
            manager.createNotificationChannel(channel);
        }
        boolean entering = "enter".equals(state);
        String title = entering ? "Game dimulai" : "Game selesai";
        boolean performaConfirmed = "perf".equals(profile) && ("perf".equals(aiMode) || aiMode == null || aiMode.isEmpty());
        String effective = "eco".equals(profile) ? "Eco" : "balance".equals(profile) ? "Balance" : "perf".equals(profile) ? "Performa" : "profil belum terverifikasi";
        String detail = entering
                ? label + (performaConfirmed ? " · AI Auto memilih Performa" : " · Game terdeteksi, sinkronisasi Performa…")
                : label + " · AI Auto kembali ke " + effective;
        Intent open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, entering ? 217 : 218, open,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        Notification notification = builder
                .setSmallIcon(R.drawable.ic_stat_hannibomb)
                .setLargeIcon(android.graphics.BitmapFactory.decodeResource(context.getResources(), R.drawable.hanni_mascot))
                .setColor(0xFFE7C15A)
                .setCategory(Notification.CATEGORY_EVENT)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentTitle(title)
                .setContentText(detail)
                .setStyle(new Notification.BigTextStyle().bigText(detail))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setShowWhen(true)
                .setDefaults(Notification.DEFAULT_ALL)
                .setOnlyAlertOnce(false)
                .setPriority(Notification.PRIORITY_MAX)
                .build();
        manager.notify(entering ? ENTER_ID : EXIT_ID, notification);
    }
}
