package com.amongusdetective.android;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

public class BubbleService extends Service {
    private WindowManager manager;
    private TextView bubble;
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY; }
        if (bubble != null) return START_STICKY;
        manager = (WindowManager) getSystemService(WINDOW_SERVICE);
        bubble = new TextView(this); bubble.setText("⌕"); bubble.setTextSize(26); bubble.setTextColor(0xFF07141B); bubble.setGravity(Gravity.CENTER); bubble.setBackgroundColor(0xFF65D8D5); bubble.setElevation(12);
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(58, 58, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END; p.x = 18; p.y = 280;
        bubble.setOnClickListener(v -> { Intent open = getPackageManager().getLaunchIntentForPackage(getPackageName()); if (open != null) { open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(open); } });
        try { manager.addView(bubble, p); } catch (Exception e) { stopSelf(); }
        return START_STICKY;
    }
    @Override public void onDestroy() { if (bubble != null && manager != null) { try { manager.removeView(bubble); } catch (Exception ignored) {} } bubble = null; super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
