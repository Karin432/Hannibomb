package com.hannibomb;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.net.wifi.WifiNetworkSuggestion;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.MimeTypeMap;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reconstructed host Activity. The source APK contains a WebView-based manager,
 * a KSU-compatible exec bridge, a root gate, and a local hannibomb.local origin.
 */
public class MainActivity extends Activity {
    private static final String HOST = "hannibomb.local";
    private static final String MANAGER_URL = "https://hannibomb.local/index.html";
    private static final String GATE_URL = "https://hannibomb.local/gate.html";
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private boolean gatePage = false;
    private static final int REQ_POST_NOTIFICATIONS = 7421;
    private static final int REQ_WIFI_BACKUP_FILE = 4108;
    private static final int REQ_WIFI_ADD_NETWORKS = 4109;
    private volatile boolean managerReady = false;
    private String wifiRestorePassphrase;
    private String wifiRestoreCallback;
    private final ArrayList<WifiNetworkSuggestion> wifiRestoreQueue = new ArrayList<>();
    private int wifiRestoreCursor = 0;
    private int wifiRestoreSkipped = 0;
    private int wifiRestoreAdded = 0;
    private int wifiRestoreFailed = 0;
    private int wifiRestoreBatchCount = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.setStatusBarColor(0xFF050505);
        w.setNavigationBarColor(0xFF050505);
        w.getDecorView().setSystemUiVisibility(0);

        web = new WebView(this);
        web.setBackgroundColor(0xFF050505);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(true);
        web.addJavascriptInterface(new JsBridge(), "ksu");
        web.addJavascriptInterface(new GateBridge(), "Gate");
        web.setWebViewClient(new LocalWebViewClient());
        web.setWebChromeClient(new LocalChromeClient());
        setContentView(web, new FrameLayout.LayoutParams(-1, -1));

        // Root probe runs off the UI thread and may trigger the KSU/Magisk grant prompt.
        pool.execute(() -> {
            boolean root = Root.hasRoot();
            boolean module = root && Root.moduleAvailable();
            if (root && module) cacheEventToken();
            main.post(() -> {
                if (isFinishing()) return;
                if (root && module) openManager();
                else openGate(root ? "nomod" : "denied");
            });
        });
    }

    private void openManager() {
        gatePage = false;
        managerReady = false;
        web.loadUrl(MANAGER_URL);
        ensureStatusNotificationPermission();
    }

    private void ensureStatusNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIFICATIONS);
            return;
        }
        startStatusService();
    }

    private void startStatusService() {
        try {
            Intent status = new Intent(this, StatusService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(status);
            else startService(status);
        } catch (Exception ignored) {
            // Android may block the service if the user or ROM has disabled app notifications.
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_POST_NOTIFICATIONS && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startStatusService();
        }
    }

    private void openGate(String state) {
        gatePage = true;
        web.loadUrl(GATE_URL + "?state=" + state);
    }

    private void cacheEventToken() {
        Root.Result token = Root.exec("cat /data/adb/hannibomb/event.token", 5000L, 256);
        String value = token.out == null ? "" : token.out.trim();
        if (token.code == 0 && value.matches("[0-9a-f]{64}")) {
            getSharedPreferences("hannibomb_secure", MODE_PRIVATE).edit().putString("event_token", value).apply();
        }
    }

    private void sendWifiCallback(String callbackName, JSONObject payload) {
        if (callbackName == null || !callbackName.matches("cb_[0-9]+")) return;
        String js = "window[" + JSONObject.quote(callbackName) + "] && window[" + JSONObject.quote(callbackName)
                + "](" + JSONObject.quote(payload.toString()) + ");";
        main.post(() -> { if (web != null && managerReady) web.evaluateJavascript(js, null); });
    }

    private void finishWifiRestore(boolean accepted, String message) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("ok", accepted).put("added", wifiRestoreAdded).put("failed", wifiRestoreFailed)
                    .put("skipped", wifiRestoreSkipped).put("total", wifiRestoreQueue.size())
                    .put("message", message == null ? "" : message);
        } catch (Exception ignored) { }
        String callback = wifiRestoreCallback;
        wifiRestorePassphrase = null;
        wifiRestoreCallback = null;
        wifiRestoreQueue.clear();
        wifiRestoreCursor = wifiRestoreSkipped = wifiRestoreAdded = wifiRestoreFailed = wifiRestoreBatchCount = 0;
        sendWifiCallback(callback, payload);
    }

    private void startNextWifiRestoreBatch() {
        if (Build.VERSION.SDK_INT < 30) {
            finishWifiRestore(false, "Restore langsung memerlukan Android 11 atau lebih baru; backup tetap dapat dibuat pada Android versi lama.");
            return;
        }
        if (wifiRestoreCursor >= wifiRestoreQueue.size()) {
            finishWifiRestore(wifiRestoreAdded > 0 || wifiRestoreFailed == 0,
                    "Selesai. Jaringan ditambahkan atau sudah ada: " + wifiRestoreAdded + ", gagal: " + wifiRestoreFailed + ", dilewati: " + wifiRestoreSkipped + ".");
            return;
        }
        ArrayList<WifiNetworkSuggestion> batch = new ArrayList<>();
        int end = Math.min(wifiRestoreCursor + 5, wifiRestoreQueue.size());
        for (int i = wifiRestoreCursor; i < end; i++) batch.add(wifiRestoreQueue.get(i));
        wifiRestoreBatchCount = batch.size();
        try {
            Intent add = new Intent(Settings.ACTION_WIFI_ADD_NETWORKS);
            add.putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, batch);
            startActivityForResult(add, REQ_WIFI_ADD_NETWORKS);
        } catch (Exception e) {
            wifiRestoreFailed += batch.size();
            wifiRestoreCursor = end;
            startNextWifiRestoreBatch();
        }
    }

    private void openWifiRestorePicker(String passphrase, String callbackName) {
        if (!managerReady || Build.VERSION.SDK_INT < 30) {
            JSONObject err = new JSONObject();
            try { err.put("ok", false).put("error", "Restore Wi-Fi memakai dialog sistem Android 11+."); } catch (Exception ignored) { }
            sendWifiCallback(callbackName, err);
            return;
        }
        if (wifiRestoreCallback != null) {
            JSONObject err = new JSONObject();
            try { err.put("ok", false).put("error", "Proses restore Wi-Fi lain masih berjalan."); } catch (Exception ignored) { }
            sendWifiCallback(callbackName, err);
            return;
        }
        wifiRestorePassphrase = passphrase;
        wifiRestoreCallback = callbackName;
        try {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("*/*");
            pick.putExtra(Intent.EXTRA_TITLE, "Pilih backup HanniBomb Wi-Fi (.hbwifi)");
            startActivityForResult(pick, REQ_WIFI_BACKUP_FILE);
        } catch (Exception e) {
            finishWifiRestore(false, "Pemilih file tidak tersedia: " + e.getClass().getSimpleName());
        }
    }

    private void retryRootCheck() {
        pool.execute(() -> {
            boolean root = Root.hasRoot();
            boolean module = root && Root.moduleAvailable();
            if (root && module) cacheEventToken();
            main.post(() -> {
                if (root && module) openManager();
                else {
                    String st = root ? "nomod" : "denied";
                    web.evaluateJavascript("if(typeof setState==='function')setState(" + JSONObject.quote(st) + ")", null);
                }
            });
        });
    }


    @Override protected void onResume() {
        super.onResume();
        if (web != null) {
            web.postDelayed(() -> {
                if (web != null) web.evaluateJavascript("if(typeof refreshOverlayPermissionStatus==='function')refreshOverlayPermissionStatus();if(typeof refreshBackgroundStatus==='function')refreshBackgroundStatus();if(typeof refreshLiveStatus==='function')refreshLiveStatus();if(typeof load==='function')load();", null);
            }, 180);
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack() && !gatePage) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 4107 && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                Uri u = data.getData();
                if (u != null) result = new Uri[]{u};
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
            return;
        }
        if (requestCode == REQ_WIFI_BACKUP_FILE) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) {
                finishWifiRestore(false, "Pemilihan file backup dibatalkan.");
                return;
            }
            Uri uri = data.getData();
            final String passphrase = wifiRestorePassphrase;
            pool.execute(() -> {
                try {
                    WifiBackup.RestoreData restored = WifiBackup.decryptForRestore(MainActivity.this, uri, passphrase);
                    main.post(() -> {
                        if (isFinishing() || wifiRestoreCallback == null) return;
                        wifiRestoreQueue.clear();
                        wifiRestoreQueue.addAll(restored.suggestions);
                        wifiRestoreSkipped = restored.skipped;
                        wifiRestoreCursor = wifiRestoreAdded = wifiRestoreFailed = 0;
                        startNextWifiRestoreBatch();
                    });
                } catch (Exception e) {
                    JSONObject err = new JSONObject();
                    try { err.put("ok", false).put("error", e.getMessage() == null ? "Backup tidak valid atau password salah." : e.getMessage()); } catch (Exception ignored) { }
                    String callback = wifiRestoreCallback;
                    wifiRestorePassphrase = null;
                    wifiRestoreCallback = null;
                    wifiRestoreQueue.clear();
                    wifiRestoreCursor = wifiRestoreSkipped = wifiRestoreAdded = wifiRestoreFailed = wifiRestoreBatchCount = 0;
                    sendWifiCallback(callback, err);
                }
            });
            return;
        }
        if (requestCode == REQ_WIFI_ADD_NETWORKS) {
            if (resultCode != RESULT_OK || data == null) {
                finishWifiRestore(wifiRestoreAdded > 0, "Restore dihentikan oleh pengguna. Jaringan yang sudah tersimpan tetap dipertahankan.");
                return;
            }
            ArrayList<Integer> statuses = data.getIntegerArrayListExtra(Settings.EXTRA_WIFI_NETWORK_RESULT_LIST);
            if (statuses == null) {
                wifiRestoreFailed += wifiRestoreBatchCount;
            } else {
                for (Integer status : statuses) {
                    if (status == null) { wifiRestoreFailed++; continue; }
                    if (status == Settings.ADD_WIFI_RESULT_SUCCESS || status == Settings.ADD_WIFI_RESULT_ALREADY_EXISTS) wifiRestoreAdded++;
                    else wifiRestoreFailed++;
                }
            }
            wifiRestoreCursor += wifiRestoreBatchCount;
            startNextWifiRestoreBatch();
        }
    }

    @Override protected void onDestroy() {
        managerReady = false;
        wifiRestorePassphrase = null;
        wifiRestoreCallback = null;
        if (web != null) {
            web.removeJavascriptInterface("ksu");
            web.removeJavascriptInterface("Gate");
            web.stopLoading();
            web.destroy();
            web = null;
        }
        pool.shutdownNow();
        super.onDestroy();
    }

    private final class LocalWebViewClient extends WebViewClient {
        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (HOST.equalsIgnoreCase(uri.getHost()) && "https".equalsIgnoreCase(uri.getScheme())) {
                String path = uri.getPath() == null ? "/index.html" : uri.getPath();
                if (path.equals("/") || path.equals("/index.html")) return asset("index.html", "text/html");
                if (path.equals("/gate.html")) return asset("gate.html", "text/html");
                if (path.equals("/banner.png")) return asset("banner.png", "image/png");
                if (path.equals("/hanni-banner-mascot.png")) return asset("hanni-banner-mascot.png", "image/png");
                if (path.equals("/launcher_icon.png")) return asset("launcher_icon.png", "image/png");
                return blockedResource();
            }
            if ("ksu".equalsIgnoreCase(uri.getScheme()) && "icon".equalsIgnoreCase(uri.getHost())) {
                return appIcon(uri.getLastPathSegment());
            }
            // The manager is offline-first; block remote HTTP(S), file and content resources.
            return blockedResource();
        }

        private WebResourceResponse blockedResource() {
            return new WebResourceResponse("text/plain", "utf-8", 403, "Blocked", null,
                    new java.io.ByteArrayInputStream(new byte[0]));
        }

        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            boolean local = "https".equalsIgnoreCase(uri.getScheme()) && HOST.equalsIgnoreCase(uri.getHost());
            boolean icon = "ksu".equalsIgnoreCase(uri.getScheme()) && "icon".equalsIgnoreCase(uri.getHost());
            return !(local || icon);
        }

        @Override public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            managerReady = url != null && (MANAGER_URL.equals(url) || (url.startsWith(MANAGER_URL + "#")));
            if (url != null && url.startsWith(GATE_URL)) {
                String state = Uri.parse(url).getQueryParameter("state");
                if (state == null) state = "wait";
                view.evaluateJavascript("if(typeof setState==='function')setState(" + JSONObject.quote(state) + ")", null);
            }
        }
    }

    private WebResourceResponse asset(String name, String mime) {
        try {
            InputStream in = getAssets().open(name);
            return new WebResourceResponse(mime, "utf-8", in);
        } catch (Exception e) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null,
                    new java.io.ByteArrayInputStream("Asset not found".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        }
    }

    private static String mime(String path) {
        String ext = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        switch (ext) {
            case "html": return "text/html";
            case "js": return "application/javascript";
            case "css": return "text/css";
            case "json": return "application/json";
            case "svg": return "image/svg+xml";
            case "png": return "image/png";
            case "jpg": case "jpeg": return "image/jpeg";
            default: return "application/octet-stream";
        }
    }

    private WebResourceResponse appIcon(String packageName) {
        if (packageName == null || !packageName.matches("[A-Za-z0-9_.]+"))
            return new WebResourceResponse("image/png", null, new java.io.ByteArrayInputStream(new byte[0]));
        try {
            Drawable d = getPackageManager().getApplicationIcon(packageName);
            int width = Math.max(1, d.getIntrinsicWidth());
            int height = Math.max(1, d.getIntrinsicHeight());
            Bitmap bm = Bitmap.createBitmap(Math.min(width, 512), Math.min(height, 512), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bm);
            d.setBounds(0, 0, c.getWidth(), c.getHeight());
            d.draw(c);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bm.compress(Bitmap.CompressFormat.PNG, 100, out);
            bm.recycle();
            return new WebResourceResponse("image/png", null,
                    new java.io.ByteArrayInputStream(out.toByteArray()));
        } catch (Exception e) {
            return new WebResourceResponse("image/png", null, new java.io.ByteArrayInputStream(new byte[0]));
        }
    }

    private final class LocalChromeClient extends WebChromeClient {
        @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
            if (fileCallback != null) fileCallback.onReceiveValue(null);
            fileCallback = callback;
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("image/*");
            try { startActivityForResult(Intent.createChooser(pick, "Pilih gambar"), 4107); }
            catch (Exception e) { fileCallback = null; callback.onReceiveValue(null); return false; }
            return true;
        }
    }

    /** Minimal KernelSU WebUI-compatible JavaScript bridge used by index.html. */
    public final class JsBridge {
        @JavascriptInterface public void exec(String command, String options, String callbackName) {
            if (callbackName == null || !callbackName.matches("cb_[0-9]+")) return;
            if (!managerReady || !Root.isAllowedManagerCommand(command)) {
                Root.Result denied = new Root.Result(126, "BLOCKED: only HanniBomb module commands are accepted");
                String js = "window[" + JSONObject.quote(callbackName) + "] && window[" + JSONObject.quote(callbackName)
                        + "](" + denied.code + "," + JSONObject.quote(denied.out) + ");";
                main.post(() -> { if (web != null && managerReady) web.evaluateJavascript(js, null); });
                return;
            }
            pool.execute(() -> {
                int outputLimit = command.contains(" hannibomb wifi_read </dev/null") ? (8 * 1024 * 1024 + 4096) : 1024 * 1024;
                Root.Result r = Root.exec(command, 25000, outputLimit);
                String out = r.out.length() > 1024 * 1024 ? r.out.substring(0, 1024 * 1024) : r.out;
                String js = "window[" + JSONObject.quote(callbackName) + "] && window[" + JSONObject.quote(callbackName)
                        + "](" + r.code + "," + JSONObject.quote(out) + ");";
                main.post(() -> { if (web != null && managerReady) web.evaluateJavascript(js, null); });
            });
        }

        @JavascriptInterface public void getSavedWifi(String callbackName) {
            if (!managerReady || callbackName == null || !callbackName.matches("cb_[0-9]+")) return;
            pool.execute(() -> sendWifiCallback(callbackName, WifiBackup.readSavedNetworks()));
        }

        @JavascriptInterface public void getSavedWifiSecret(String indexValue, String expectedSsid, String callbackName) {
            if (!managerReady || callbackName == null || !callbackName.matches("cb_[0-9]+") ||
                    indexValue == null || !indexValue.matches("[0-9]{1,4}") || expectedSsid == null ||
                    expectedSsid.isEmpty() || expectedSsid.length() > 32) return;
            int index;
            try { index = Integer.parseInt(indexValue); } catch (NumberFormatException e) { return; }
            pool.execute(() -> sendWifiCallback(callbackName, WifiBackup.readSavedNetworkSecret(index, expectedSsid)));
        }

        @JavascriptInterface public void backupSavedWifi(String passphrase, String callbackName) {
            if (!managerReady || passphrase == null || passphrase.length() < 12 || passphrase.length() > 256 || callbackName == null || !callbackName.matches("cb_[0-9]+")) return;
            pool.execute(() -> {
                JSONObject result = WifiBackup.createEncryptedBackup(MainActivity.this, passphrase);
                sendWifiCallback(callbackName, result);
            });
        }

        @JavascriptInterface public void restoreWifiBackup(String passphrase, String callbackName) {
            if (!managerReady || passphrase == null || passphrase.length() < 12 || passphrase.length() > 256 || callbackName == null || !callbackName.matches("cb_[0-9]+")) return;
            main.post(() -> openWifiRestorePicker(passphrase, callbackName));
        }

        @JavascriptInterface public boolean hasOverlayPermission() {
            return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(MainActivity.this);
        }

        @JavascriptInterface public void requestOverlayPermission() {
            main.post(() -> {
                if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(MainActivity.this)) {
                    if (web != null) web.evaluateJavascript("if(typeof refreshOverlayPermissionStatus==='function')refreshOverlayPermissionStatus();", null);
                    return;
                }
                try {
                    Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(permission);
                } catch (Exception ignored) { }
            });
        }

        @JavascriptInterface public boolean isBackgroundUnrestricted() {
            if (Build.VERSION.SDK_INT < 23) return true;
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        }

        @JavascriptInterface public void requestBackgroundUnrestricted() {
            main.post(() -> {
                try {
                    if (Build.VERSION.SDK_INT >= 23 && !isBackgroundUnrestricted()) {
                        Intent request = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(request);
                    } else {
                        Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(details);
                    }
                } catch (Exception ignored) {
                    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName()))); } catch (Exception ignoredAgain) { }
                }
            });
        }

        @JavascriptInterface public String getPackagesInfo(String packagesJson) {
            JSONArray result = new JSONArray();
            try {
                if (packagesJson != null && packagesJson.length() > 65536) return result.toString();
                JSONArray packages = new JSONArray(packagesJson == null ? "[]" : packagesJson);
                if (packages.length() > 250) return result.toString();
                PackageManager pm = getPackageManager();
                for (int i = 0; i < packages.length(); i++) {
                    String pkg = packages.optString(i, "");
                    if (!pkg.matches("[A-Za-z0-9_.]+")) continue;
                    try {
                        ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
                        JSONObject item = new JSONObject();
                        item.put("packageName", pkg);
                        item.put("appLabel", pm.getApplicationLabel(info).toString());
                        result.put(item);
                    } catch (PackageManager.NameNotFoundException ignored) { }
                }
            } catch (JSONException ignored) { }
            return result.toString();
        }
    }

    /** Root-check bridge consumed by assets/gate.html. */
    public final class GateBridge {
        @JavascriptInterface public void retry() { retryRootCheck(); }
    }
}
