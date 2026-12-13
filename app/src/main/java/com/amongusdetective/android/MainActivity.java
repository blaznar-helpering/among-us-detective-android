package com.amongusdetective.android;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int REQUEST_OVERLAY = 10;
    private static final int REQUEST_CAPTURE = 11;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF080E17);
        getWindow().setNavigationBarColor(0xFF080E17);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 38, 28, 28);
        root.setBackgroundColor(0xFF080E17);
        TextView title = new TextView(this);
        title.setText("AMONG US  DETECTIVE"); title.setTextColor(0xFF65D8D5); title.setTextSize(23); title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title, match());
        TextView subtitle = new TextView(this);
        subtitle.setText("FAIR-PLAY FIELD INVESTIGATION UNIT\nLog sightings. Keep guesses separate from evidence.");
        subtitle.setTextColor(0xFFB2C2D0); subtitle.setTextSize(14); subtitle.setPadding(0, 18, 0, 24);
        root.addView(subtitle, match());
        status = new TextView(this); status.setText("Ready. Native Android companion."); status.setTextColor(0xFF65D6A2); status.setTextSize(14); status.setPadding(0, 12, 0, 22); root.addView(status, match());
        addButton(root, "ALLOW FLOATING BUBBLE", this::requestOverlay);
        addButton(root, "SHOW DETECTIVE BUBBLE", this::startBubble);
        addButton(root, "HIDE DETECTIVE BUBBLE", () -> stopService(new Intent(this, BubbleService.class)));
        addButton(root, "START SCREEN SHARING", this::requestScreenCapture);
        addButton(root, "STOP SCREEN SHARING", () -> { stopService(new Intent(this, ScreenCaptureService.class)); status.setText("Screen sharing stopped."); });
        TextView privacy = new TextView(this);
        privacy.setText("Privacy: Android asks before screen sharing. No automatic gameplay control, hidden game data, or frame uploads. Screen sharing remains visible in Android notifications and can be stopped here.");
        privacy.setTextColor(0xFF91A5B8); privacy.setTextSize(12); privacy.setPadding(0, 24, 0, 0); root.addView(privacy, match());
        setContentView(root);
    }

    private LinearLayout.LayoutParams match() { return new LinearLayout.LayoutParams(-1, -2); }
    private void addButton(LinearLayout root, String text, Runnable action) {
        Button button = new Button(this); button.setText(text); button.setTextColor(0xFF07141B); button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF65D8D5));
        LinearLayout.LayoutParams p = match(); p.setMargins(0, 7, 0, 7); root.addView(button, p); button.setOnClickListener(v -> action.run());
    }
    private void requestOverlay() {
        if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this)) { status.setText("Overlay permission already granted."); return; }
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
        startActivityForResult(intent, REQUEST_OVERLAY);
    }
    private void startBubble() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) { status.setText("Allow Display over other apps first."); requestOverlay(); return; }
        startService(new Intent(this, BubbleService.class)); status.setText("Detective bubble enabled. Tap it to reopen this app.");
    }
    private void requestScreenCapture() {
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == REQUEST_OVERLAY) {
            status.setText(Settings.canDrawOverlays(this) ? "Overlay permission granted. Tap Show Detective Bubble." : "Overlay permission not granted.");
        } else if (request == REQUEST_CAPTURE) {
            if (result == RESULT_OK && data != null) {
                Intent service = new Intent(this, ScreenCaptureService.class);
                service.putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result);
                service.putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(service); else startService(service);
                status.setText("Screen sharing started with Android consent. Stop it at any time.");
            } else status.setText("Screen sharing cancelled. Nothing was captured.");
        }
    }
}
