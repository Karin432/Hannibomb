package com.hannibomb;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Persistent status service plus transient HanniBomb game-event overlay. */
public final class StatusService extends Service {
    public static final String ACTION_GAME_EVENT = "com.hannibomb.STATUS_GAME_EVENT";
    private static final String CHANNEL = "hannibomb_status";
    private static final String OVERLAY_CHANNEL = "hannibomb_overlay_status";
    private static final int NOTIFICATION_ID = 216;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;
    private View currentOverlay;
    private Runnable removeOverlay;

    @Override public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Hannibomb status", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Status manager Hannibomb");
            channel.setShowBadge(false);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
            NotificationChannel overlayChannel = new NotificationChannel(OVERLAY_CHANNEL, "Hannibomb overlay", NotificationManager.IMPORTANCE_LOW);
            overlayChannel.setDescription("Notifikasi mini saat game dimulai atau selesai");
            overlayChannel.setShowBadge(false);
            getSystemService(NotificationManager.class).createNotificationChannel(overlayChannel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) {
            removeCurrentOverlay();
            stopForeground(true);
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        // Always enter foreground before handling an event; this service also owns the persistent status tile.
        Notification n = buildStatusNotification();
        startForeground(NOTIFICATION_ID, n);
        if (intent != null && ACTION_GAME_EVENT.equals(intent.getAction())) {
            String state = intent.getStringExtra("state");
            String label = intent.getStringExtra("label");
            if (label == null || label.trim().isEmpty()) label = intent.getStringExtra("package");
            if ("enter".equals(state) || "exit".equals(state)) showGameOverlay(state, label == null ? "Game" : label);
        }
        return START_STICKY;
    }

    private Notification buildStatusNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ic_stat_hannibomb)
                .setLargeIcon(BitmapFactory.decodeResource(getResources(), R.drawable.hanni_mascot))
                .setColor(0xFFE7C15A)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setShowWhen(false)
                .setPriority(Notification.PRIORITY_LOW)
                .setSubText("HANNIBOMB · v1.2.3")
                .setContentTitle("Hannibomb")
                .setContentText("AI Global siap · pemantau game aktif")
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private void showGameOverlay(String state, String label) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return;
        removeCurrentOverlay();
        boolean entering = "enter".equals(state);
        int pad = dp(13);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setPadding(pad, dp(10), pad, dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF20B0B0D);
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(1), 0xB8E7C15A);
        root.setBackground(bg);
        root.setElevation(dp(12));

        ImageView mascot = new ImageView(this);
        mascot.setImageResource(R.drawable.hanni_mascot);
        mascot.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(mascot, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(11), 0, dp(7), 0);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(0, -2, 1f);
        TextView title = new TextView(this);
        title.setText(entering ? "HANNIBOMB · AI AUTO GLOBAL" : "GAME SELESAI");
        title.setTextColor(0xFFF1D47D);
        title.setTextSize(10.5f);
        title.setLetterSpacing(.14f);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        TextView subtitle = new TextView(this);
        subtitle.setText((label == null ? "Game" : label) + (entering ? " · Performa aktif · ketuk × untuk tutup" : " · profil idle dipulihkan"));
        subtitle.setTextColor(Color.WHITE);
        subtitle.setTextSize(13.5f);
        subtitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        subtitle.setMaxLines(1);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(title);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.topMargin = dp(3);
        texts.addView(subtitle, subLp);
        root.addView(texts, textLp);

        TextView close = new TextView(this);
        close.setText("×");
        close.setTextSize(22);
        close.setTextColor(0xFFCFC8B5);
        close.setGravity(Gravity.CENTER);
        root.addView(close, new LinearLayout.LayoutParams(dp(26), dp(38)));
        root.setContentDescription(title.getText() + ". " + subtitle.getText());
        root.setClickable(true);

        int width = Math.max(dp(260), Math.min(getResources().getDisplayMetrics().widthPixels - dp(28), dp(430)));
        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(width, WindowManager.LayoutParams.WRAP_CONTENT,
                type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = dp(12);
        lp.y = dp(74);
        try {
            windowManager.addView(root, lp);
            currentOverlay = root;
            root.setAlpha(0f);
            root.setTranslationY(-dp(22));
            root.animate().alpha(1f).translationY(0f).setDuration(280).start();

            // A game-session chip stays above the game until the session ends.
            // It can be dragged around and dismissed with the small × control.
            final int[] start = new int[4];
            root.setOnTouchListener((view, event) -> {
                WindowManager.LayoutParams live = (WindowManager.LayoutParams) view.getLayoutParams();
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        start[0] = (int) event.getRawX();
                        start[1] = (int) event.getRawY();
                        start[2] = live.x;
                        start[3] = live.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int maxX = Math.max(0, getResources().getDisplayMetrics().widthPixels - width);
                        int maxY = Math.max(dp(24), getResources().getDisplayMetrics().heightPixels - dp(100));
                        live.x = Math.min(maxX, Math.max(0, start[2] + (int) event.getRawX() - start[0]));
                        live.y = Math.min(maxY, Math.max(dp(24), start[3] + (int) event.getRawY() - start[1]));
                        try { windowManager.updateViewLayout(view, live); } catch (Exception ignored) { }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return true;
                }
            });
            close.setOnClickListener(v -> removeCurrentOverlay());

            // The exit card is temporary; the entry chip remains visible for the active game.
            if (!entering) {
                removeOverlay = () -> {
                    if (currentOverlay != root) return;
                    root.animate().alpha(0f).translationY(-dp(12)).setDuration(180)
                            .withEndAction(this::removeCurrentOverlay).start();
                };
                main.postDelayed(removeOverlay, 3600);
            }
        } catch (Exception ignored) {
            currentOverlay = null;
        }
    }

    private void removeCurrentOverlay() {
        if (removeOverlay != null) main.removeCallbacks(removeOverlay);
        removeOverlay = null;
        if (currentOverlay != null) {
            try { windowManager.removeView(currentOverlay); } catch (Exception ignored) { }
            currentOverlay = null;
        }
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    @Override public void onDestroy() {
        removeCurrentOverlay();
        super.onDestroy();
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        // The manager UI may be swiped from Recents; the foreground status service must remain alive.
        try {
            Intent restart = new Intent(getApplicationContext(), StatusService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(restart);
            else startService(restart);
        } catch (Exception ignored) { }
        super.onTaskRemoved(rootIntent);
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
