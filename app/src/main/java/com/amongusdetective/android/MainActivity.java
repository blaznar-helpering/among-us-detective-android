package com.amongusdetective.android;

import android.app.Activity;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String LIVE_UI_URL = "https://cdn.jsdelivr.net/gh/blaznar-helpering/among-us-detective-android@main/site/index.html";
    private static final int REQUEST_OVERLAY = 10;
    private static final int REQUEST_CAPTURE = 11;
    private static final int REQUEST_GEMMA_MODEL = 12;
    private static final int REQUEST_VISION_MODEL = 13;
    private static final int REQUEST_VISION_CHAT_MODEL = 14;
    private volatile String latestScreenFramePath;
    private final ExecutorService modelImportExecutor = Executors.newSingleThreadExecutor();
    private WebView webView;
    private final BroadcastReceiver visualScanReceiver = new BroadcastReceiver() {
        @Override public void onReceive(android.content.Context context, Intent intent) {
            String scan = intent.getStringExtra(ScreenCaptureService.EXTRA_SCAN);
            String detections = intent.getStringExtra(ScreenCaptureService.EXTRA_DETECTIONS);
            String framePath = intent.getStringExtra(ScreenCaptureService.EXTRA_FRAME_PATH);
            if (framePath != null) {
                latestScreenFramePath = framePath;
                if (webView != null) webView.post(() -> webView.evaluateJavascript("window.nativeFrameReady && window.nativeFrameReady()", null));
            }
            if (webView != null && scan != null) {
                String safe = org.json.JSONObject.quote(scan);
                webView.post(() -> webView.evaluateJavascript("window.nativeVisualScan && window.nativeVisualScan(" + safe + ")", null));
            }
            if (webView != null && detections != null) {
                String safe = org.json.JSONObject.quote(detections);
                webView.post(() -> webView.evaluateJavascript("window.nativeVisualDetections && window.nativeVisualDetections(" + safe + ")", null));
            }
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF080E17);
        getWindow().setNavigationBarColor(0xFF080E17);
        IntentFilter visualFilter = new IntentFilter(ScreenCaptureService.ACTION_VISUAL_SCAN);
        visualFilter.addAction(ScreenCaptureService.ACTION_VISUAL_DETECTIONS);
        visualFilter.addAction(ScreenCaptureService.ACTION_FRAME_READY);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(visualScanReceiver, visualFilter, RECEIVER_NOT_EXPORTED);
        else registerReceiver(visualScanReceiver, visualFilter);
        webView = new WebView(this);
        webView.setBackgroundColor(0xFF080E17);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (LIVE_UI_URL.equals(request.getUrl().toString())) {
                    try {
                        HttpURLConnection connection = (HttpURLConnection) new URL(LIVE_UI_URL).openConnection();
                        connection.setInstanceFollowRedirects(true);
                        connection.setConnectTimeout(15000);
                        connection.setReadTimeout(20000);
                        connection.setRequestProperty("User-Agent", "AmongUsDetective-Android");
                        connection.connect();
                        return new WebResourceResponse("text/html", "UTF-8",
                            connection.getResponseCode(), connection.getResponseMessage(),
                            Collections.singletonMap("Access-Control-Allow-Origin", "*"),
                            connection.getInputStream());
                    } catch (Exception error) {
                        String page = "<html><body style='background:#080e17;color:white;font-family:sans-serif;padding:24px'><h2>Couldn't load Among Us Detective</h2><p>Check your internet connection and reopen the app.</p></body></html>";
                        return new WebResourceResponse("text/html", "UTF-8", 200, "OK",
                            Collections.emptyMap(),
                            new java.io.ByteArrayInputStream(page.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }
        });
        webView.addJavascriptInterface(new AndroidBridge(), "DetectiveAndroid");
        setContentView(webView);
        webView.loadUrl(LIVE_UI_URL);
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
        @JavascriptInterface public void selectVisionModel() {
            runOnUiThread(() -> {
                Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                picker.addCategory(Intent.CATEGORY_OPENABLE);
                picker.setType("*/*");
                picker.putExtra(Intent.EXTRA_TITLE, "Select compatible Among Us vision .tflite model");
                startActivityForResult(picker, REQUEST_VISION_MODEL);
            });
        }
        @JavascriptInterface public void selectGemmaModel() {
            runOnUiThread(() -> {
                Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                picker.addCategory(Intent.CATEGORY_OPENABLE);
                picker.setType("*/*");
                picker.putExtra(Intent.EXTRA_TITLE, "Select Gemma 3 270M .litertlm model");
                startActivityForResult(picker, REQUEST_GEMMA_MODEL);
            });
        }
        @JavascriptInterface public void openGemmaModelPage() {
            runOnUiThread(() -> startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://huggingface.co/litert-community/gemma-3-270m-it"))));
        }
        @JavascriptInterface public void openGemmaModelDownload() {
            runOnUiThread(() -> startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://huggingface.co/litert-community/gemma-3-270m-it/resolve/main/gemma3-270m-it-q8.litertlm"))));
        }
        @JavascriptInterface public void askGemma(String question) {
            GemmaAssistant.ask(question, message -> runOnUiThread(() -> {
                if (webView != null) {
                    String safe = org.json.JSONObject.quote(message);
                    webView.evaluateJavascript("window.gemmaResult && window.gemmaResult(" + safe + ")", null);
                }
            }));
        }
        @JavascriptInterface public void selectVisionLanguageModel() {
            runOnUiThread(() -> {
                Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                picker.addCategory(Intent.CATEGORY_OPENABLE);
                picker.setType("*/*");
                picker.putExtra(Intent.EXTRA_TITLE, "Select Gemma 3n multimodal .litertlm model");
                startActivityForResult(picker, REQUEST_VISION_CHAT_MODEL);
            });
        }
        @JavascriptInterface public void loadSavedVisionLanguageModel() {
            runOnUiThread(() -> {
                String path = getSharedPreferences("detective_gemma_vision", MODE_PRIVATE).getString("model_path", null);
                if (path == null || !new File(path).isFile()) { notifyPage("No saved Gemma 3n visual model found. Import it first."); return; }
                notifyPage("Loading saved Gemma 3n visual model on-device…");
                GemmaVisionAssistant.initialize(this, path, message -> runOnUiThread(() -> {
                    if (webView != null) {
                        String safe = org.json.JSONObject.quote(message);
                        webView.evaluateJavascript("window.gemmaVisionResult && window.gemmaVisionResult(" + safe + ")", null);
                    }
                }));
            });
        }
        @JavascriptInterface public void openVisionLanguageModelPage() {
            runOnUiThread(() -> startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://huggingface.co/google/gemma-3n-E2B-it-litert-lm"))));
        }
        @JavascriptInterface public void analyzeCurrentScreen(String question) {
            String frame = latestScreenFramePath;
            if (frame == null || !new File(frame).isFile()) {
                notifyPage("No screen frame yet. Start screen sharing, switch to Among Us, and wait a few seconds.");
                return;
            }
            GemmaVisionAssistant.askWithImage(frame, question, message -> runOnUiThread(() -> {
                if (webView != null) {
                    String safe = org.json.JSONObject.quote(message);
                    webView.evaluateJavascript("window.gemmaVisionResult && window.gemmaVisionResult(" + safe + ")", null);
                }
            }));
        }
        @JavascriptInterface public void setRoster(String rosterJson) {
            try {
                org.json.JSONArray roster = new org.json.JSONArray(rosterJson);
                org.json.JSONObject state = new org.json.JSONObject();
                state.put("roster", roster);
                getSharedPreferences("detective_overlay", MODE_PRIVATE).edit().putString("state", state.toString()).apply();
            } catch (Exception ignored) {}
        }
        @JavascriptInterface public String consumeQuickEntries() {
            android.content.SharedPreferences prefs = getSharedPreferences("detective_overlay", MODE_PRIVATE);
            String entries = prefs.getString("quick_entries", "[]");
            prefs.edit().putString("quick_entries", "[]").apply();
            return entries;
        }
    }

    private void notifyPage(String message) {
        if (webView != null) {
            String safe = message.replace("\\", "\\\\").replace("'", "\\'");
            webView.post(() -> webView.evaluateJavascript("window.nativeStatus && window.nativeStatus('" + safe + "')", null));
        }
    }

    @Override protected void onDestroy() {
        try { unregisterReceiver(visualScanReceiver); } catch (Exception ignored) {}
        GemmaAssistant.close();
        GemmaVisionAssistant.close();
        modelImportExecutor.shutdown();
        super.onDestroy();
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
        } else if (request == REQUEST_VISION_MODEL) {
            if (result == RESULT_OK && data != null && data.getData() != null) {
                Uri selected = data.getData();
                String displayName = selected.getLastPathSegment() == null ? "" : selected.getLastPathSegment().toLowerCase(java.util.Locale.ROOT);
                if (!displayName.endsWith(".tflite")) {
                    notifyPage("Choose a .tflite object-detection model. This file was not imported.");
                    return;
                }
                modelImportExecutor.execute(() -> {
                    File target = new File(getFilesDir(), "among-us-vision-detector.tflite");
                    try (InputStream in = getContentResolver().openInputStream(selected);
                         FileOutputStream out = new FileOutputStream(target)) {
                        if (in == null) throw new IllegalStateException("Could not open model file.");
                        byte[] buffer = new byte[256 * 1024]; int read; long total = 0;
                        while ((read = in.read(buffer)) != -1) {
                            total += read;
                            if (total > 150_000_000L) throw new IllegalStateException("Model exceeds the 150 MB safety limit.");
                            out.write(buffer, 0, read);
                        }
                        out.getFD().sync();
                        if (total < 1_000_000L) throw new IllegalStateException("Model file is too small or incomplete.");
                        getSharedPreferences("detective_vision", MODE_PRIVATE).edit().putString("model_path", target.getAbsolutePath()).apply();
                        runOnUiThread(() -> notifyPage("Vision model imported. Stop and restart screen sharing to load it. It must be trained for Among Us objects and include compatible detection metadata."));
                    } catch (Exception error) {
                        target.delete();
                        runOnUiThread(() -> notifyPage("Vision model import failed: " + error.getMessage()));
                    }
                });
            } else notifyPage("Vision model selection cancelled.");
        } else if (request == REQUEST_VISION_CHAT_MODEL) {
            if (result == RESULT_OK && data != null && data.getData() != null) {
                Uri selected = data.getData();
                notifyPage("Importing the optional visual model into private app storage. This is a large download.");
                modelImportExecutor.execute(() -> {
                    File target = new File(getFilesDir(), "gemma-3n-E2B-it-litert-lm.litertlm");
                    try (InputStream in = getContentResolver().openInputStream(selected);
                         FileOutputStream out = new FileOutputStream(target)) {
                        if (in == null) throw new IllegalStateException("Could not open the selected model file.");
                        byte[] buffer = new byte[1024 * 1024]; int read; long total = 0;
                        while ((read = in.read(buffer)) != -1) {
                            total += read;
                            if (total > 6L * 1024L * 1024L * 1024L) throw new IllegalStateException("Model exceeds the 6 GB import limit.");
                            out.write(buffer, 0, read);
                        }
                        out.getFD().sync();
                        if (total < 500_000_000L) throw new IllegalStateException("Selected file is too small to be the Gemma 3n visual model.");
                        getSharedPreferences("detective_gemma_vision", MODE_PRIVATE).edit().putString("model_path", target.getAbsolutePath()).apply();
                        runOnUiThread(() -> {
                            notifyPage("Visual model imported. Loading on-device image understanding…");
                            GemmaVisionAssistant.initialize(this, target.getAbsolutePath(),
                                message -> runOnUiThread(() -> {
                                    if (webView != null) {
                                        String safe = org.json.JSONObject.quote(message);
                                        webView.evaluateJavascript("window.gemmaVisionResult && window.gemmaVisionResult(" + safe + ")", null);
                                    }
                                }));
                        });
                    } catch (Exception error) {
                        target.delete();
                        runOnUiThread(() -> notifyPage("Visual model import failed: " + error.getMessage()));
                    }
                });
            } else notifyPage("Visual model selection cancelled.");
        } else if (request == REQUEST_GEMMA_MODEL) {
            if (result == RESULT_OK && data != null && data.getData() != null) {
                Uri selected = data.getData();
                notifyPage("Importing model into private app storage. This may take a little while.");
                modelImportExecutor.execute(() -> {
                    File target = new File(getFilesDir(), "gemma3-270m-it-q8.litertlm");
                    try (InputStream in = getContentResolver().openInputStream(selected);
                         FileOutputStream out = new FileOutputStream(target)) {
                        if (in == null) throw new IllegalStateException("Could not open the selected model file.");
                        byte[] buffer = new byte[1024 * 1024]; int read; long total = 0;
                        while ((read = in.read(buffer)) != -1) { out.write(buffer, 0, read); total += read; }
                        out.getFD().sync();
                        if (total < 100_000_000L) throw new IllegalStateException("Selected file is too small to be the Gemma model.");
                        runOnUiThread(() -> {
                            notifyPage("Model imported. Loading Gemma on-device…");
                            GemmaAssistant.initialize(this, target.getAbsolutePath(),
                                message -> runOnUiThread(() -> {
                                    if (webView != null) {
                                        String safe = org.json.JSONObject.quote(message);
                                        webView.evaluateJavascript("window.gemmaResult && window.gemmaResult(" + safe + ")", null);
                                    }
                                }));
                        });
                    } catch (Exception error) {
                        target.delete();
                        runOnUiThread(() -> notifyPage("Model import failed: " + error.getMessage()));
                    }
                });
            } else notifyPage("Model selection cancelled.");
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
}
