package com.amongusdetective.android;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class BubbleService extends Service {
    private WindowManager manager;
    private TextView bubble;
    private WindowManager.LayoutParams params;
    private float downRawX, downRawY;
    private int startX, startY;
    private boolean moved;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY; }
        if (bubble != null) return START_STICKY;
        manager = (WindowManager) getSystemService(WINDOW_SERVICE);
        bubble = new TextView(this);
        bubble.setText("🔎");
        bubble.setTextSize(25);
        bubble.setTextColor(0xFF07141B);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF65D8D5);
        bg.setCornerRadius(1000);
        bg.setStroke(3, 0xFFFFFFFF);
        bubble.setBackground(bg);
        bubble.setElevation(14);
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(60, 60, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 24;
        params.y = 220;
        bubble.setOnTouchListener((view, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downRawX = event.getRawX(); downRawY = event.getRawY();
                    startX = params.x; startY = params.y; moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int)(event.getRawX() - downRawX);
                    int dy = (int)(event.getRawY() - downRawY);
                    if (Math.abs(dx) > 6 || Math.abs(dy) > 6) moved = true;
                    params.x = Math.max(0, startX + dx);
                    params.y = Math.max(0, startY + dy);
                    try { manager.updateViewLayout(bubble, params); } catch (Exception ignored) {}
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved) {
                        Intent open = getPackageManager().getLaunchIntentForPackage(getPackageName());
                        if (open != null) { open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(open); }
                    }
                    return true;
            }
            return false;
        });
        try { manager.addView(bubble, params); } catch (Exception e) { bubble = null; stopSelf(); }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (bubble != null && manager != null) { try { manager.removeView(bubble); } catch (Exception ignored) {} }
        bubble = null;
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
