package io.github.yutobui.lovelamp;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;

/**
 * 想你燈 Android App。
 * 沒設定伺服器：打開內建的畫面（預覽模式，不用網路）。
 * 有設定伺服器：打開伺服器上的同一個畫面，收真的摸燈訊號；連不上就退回內建畫面。
 */
public class MainActivity extends Activity {
    private static final String LOCAL = "https://appassets.androidplatform.net/";
    private static final String CHANNEL = "love";
    private WebView web;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("lamp", MODE_PRIVATE);
        int bg = Color.parseColor("#FFF6F1");
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        NotificationChannel channel = new NotificationChannel(CHANNEL, "他在想你", NotificationManager.IMPORTANCE_HIGH);
        channel.enableVibration(true);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);

        web = new WebView(this);
        web.setBackgroundColor(bg);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "LoveLampApp");
        web.setWebViewClient(new Client());
        setContentView(web);
        open();
    }

    private String server() {
        return prefs.getString("server", "");
    }

    private void open() {
        String server = server();
        web.loadUrl(server.isEmpty() ? LOCAL : server + "/");
    }

    private static boolean sameSite(Uri url, String base) {
        Uri b = Uri.parse(base);
        return b.getScheme() != null && b.getScheme().equals(url.getScheme()) && b.getHost() != null
                && b.getHost().equals(url.getHost()) && b.getPort() == url.getPort();
    }

    private String asset(String name) throws IOException {
        try (InputStream in = getAssets().open(name)) {
            return readText(in);
        }
    }

    private static String readText(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] part = new byte[8192];
        for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private class Client extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            if (!sameSite(url, LOCAL)) return null;
            try {
                if ("/".equals(url.getPath())) {
                    return new WebResourceResponse("text/html", "utf-8", getAssets().open("index.html"));
                }
            } catch (IOException e) {
                // 內建檔案一定在；真的讀不到就當作找不到
            }
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", new HashMap<>(),
                    new ByteArrayInputStream(new byte[0]));
        }

        /** 只在 App 裡開內建畫面和使用者設定的伺服器，其他連結交給瀏覽器。 */
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            if (sameSite(url, LOCAL) || (!server().isEmpty() && sameSite(url, server()))) return false;
            if (request.hasGesture() && ("https".equals(url.getScheme()) || "http".equals(url.getScheme()))) {
                startActivity(new Intent(Intent.ACTION_VIEW, url));
            }
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            try {
                view.evaluateJavascript(asset("bridge.js"), null);
            } catch (IOException e) {
                toast("App 檔案不完整，請重新安裝");
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame() && !sameSite(request.getUrl(), LOCAL)) {
                toast("連不到伺服器，先用預覽模式。請到「我的」檢查伺服器位址");
                view.loadUrl(LOCAL);
            }
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private void showServerDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("http://192.168.1.10:8080");
        input.setText(server());
        new AlertDialog.Builder(this).setTitle("伺服器位址")
                .setMessage("手機和電腦要在同一個 Wi-Fi。留空就用預覽模式。")
                .setView(input)
                .setPositiveButton("儲存", (d, w) -> {
                    String text = input.getText().toString().trim().replaceAll("/+$", "");
                    if (!text.isEmpty()) {
                        if (!text.contains("://")) text = "http://" + text;
                        Uri url = Uri.parse(text);
                        boolean web = "http".equals(url.getScheme()) || "https".equals(url.getScheme());
                        if (!web || url.getHost() == null || url.getHost().isEmpty()) {
                            toast("位址格式不對，例如 http://192.168.1.10:8080");
                            return;
                        }
                    }
                    prefs.edit().putString("server", text).apply();
                    open();
                })
                .setNegativeButton("取消", null).show();
    }

    private boolean notifyAllowed() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        web.evaluateJavascript("window.__onNotify&&window.__onNotify(" + notifyAllowed() + ")", null);
    }

    /** 返回鍵只縮到背景，不關掉，這樣還能繼續收提醒。 */
    @Override
    public void onBackPressed() {
        moveTaskToBack(true);
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    /** 給 bridge.js 用的功能。 */
    private class Bridge {
        @JavascriptInterface
        public String getServer() { return server(); }

        @JavascriptInterface
        public void editServer() { runOnUiThread(MainActivity.this::showServerDialog); }

        // 金鑰和伺服器位址一起記，換伺服器就不會把舊金鑰送過去
        @JavascriptInterface
        public void saveKey(String key) { prefs.edit().putString("key@" + server(), key).apply(); }

        @JavascriptInterface
        public String loadKey() { return prefs.getString("key@" + server(), ""); }

        @JavascriptInterface
        public boolean canNotify() { return notifyAllowed(); }

        @JavascriptInterface
        public void askNotify() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                }
            });
        }

        @JavascriptInterface
        public void notifyLove(String title, String body) {
            if (!notifyAllowed()) return;
            PendingIntent tap = PendingIntent.getActivity(MainActivity.this, 0,
                    new Intent(MainActivity.this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            Notification n = new Notification.Builder(MainActivity.this, CHANNEL)
                    .setSmallIcon(R.drawable.ic_heart).setColor(Color.parseColor("#C43F5D"))
                    .setContentTitle(title).setContentText(body).setContentIntent(tap).setAutoCancel(true).build();
            getSystemService(NotificationManager.class).notify(1, n);
        }
    }
}
