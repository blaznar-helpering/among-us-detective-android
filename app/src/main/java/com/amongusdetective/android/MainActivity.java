package com.amongusdetective.android;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private static final int REQUEST_OVERLAY = 10;
    private static final int REQUEST_CAPTURE = 11;
    private WebView webView;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF080E17);
        getWindow().setNavigationBarColor(0xFF080E17);
        webView = new WebView(this);
        webView.setBackgroundColor(0xFF080E17);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new AndroidBridge(), "DetectiveAndroid");
        setContentView(webView);
        webView.loadUrl("https://raw.githubusercontent.com/blaznar-helpering/among-us-detective-android/main/site/index.html");
    }

    private class AndroidBridge {
        @JavascriptInterface public void requestOverlayPermission() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(MainActivity.this)) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                    startActivityForResult(intent, REQUEST_OVERLAY);
                } else notifyPage("Overlay permission already granted.");
            });
        }
        @JavascriptInterface public void showBubble() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(MainActivity.this)) {
                    notifyPage("Please allow Display over other apps first.");
                    requestOverlayPermission();
                } else {
                    startService(new Intent(MainActivity.this, BubbleService.class));
                    notifyPage("Floating detective bubble enabled.");
                }
            });
        }
        @JavascriptInterface public void hideBubble() {
            runOnUiThread(() -> { stopService(new Intent(MainActivity.this, BubbleService.class)); notifyPage("Floating bubble hidden."); });
        }
        @JavascriptInterface public void startScreenShare() {
            runOnUiThread(() -> {
                MediaProjectionManager manager = (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
                startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
            });
        }
        @JavascriptInterface public void stopScreenShare() {
            runOnUiThread(() -> { stopService(new Intent(MainActivity.this, ScreenCaptureService.class)); notifyPage("Screen sharing stopped."); });
        }
    }

    private void notifyPage(String message) {
        if (webView != null) {
            String safe = message.replace("\\", "\\\\").replace("'", "\\'");
            webView.post(() -> webView.evaluateJavascript("window.nativeStatus && window.nativeStatus('" + safe + "')", null));
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == REQUEST_OVERLAY) {
            notifyPage(Settings.canDrawOverlays(this) ? "Overlay permission granted. Tap Show Bubble." : "Overlay permission not granted.");
        } else if (request == REQUEST_CAPTURE) {
            if (result == RESULT_OK && data != null) {
                Intent service = new Intent(this, ScreenCaptureService.class);
                service.putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result);
                service.putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(service); else startService(service);
                notifyPage("Screen sharing started with Android permission. Stop it whenever you like.");
            } else notifyPage("Screen sharing cancelled. Nothing was captured.");
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
}
