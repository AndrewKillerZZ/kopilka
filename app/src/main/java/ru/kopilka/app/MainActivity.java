package ru.kopilka.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private WebView web;
    private FrameLayout splash;
    private boolean pageReady;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setBackgroundColor(0xFF151852);

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.getSettings().setSupportZoom(false);
        web.setBackgroundColor(0xFF151852);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) {
                pageReady = true;
                h.postDelayed(new Runnable() { @Override public void run() { hideSplash(); } }, 420);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return handle(req.getUrl());
            }
            @SuppressWarnings("deprecation")
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handle(Uri.parse(url));
            }
        });
        column.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));

        FrameLayout frame = new FrameLayout(this);
        frame.addView(column, new FrameLayout.LayoutParams(-1, -1));
        splash = buildSplash();
        frame.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frame);

        web.loadUrl("file:///android_asset/www/kopilka.html");
        h.postDelayed(new Runnable() { @Override public void run() { hideSplash(); } }, 3000);
    }

    private boolean handle(Uri uri) {
        String s = uri.getScheme();
        if (s == null || s.equals("file") || s.equals("about") || s.equals("data")) return false;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, uri);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            js("toast('Не нашёл приложение для этой ссылки')");
        }
        return true;
    }

    private FrameLayout buildSplash() {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(0xFFF0E3C8);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        int res = getResources().getIdentifier("app_icon", "drawable", getPackageName());
        if (res == 0) res = getResources().getIdentifier("ic_launcher_foreground", "drawable", getPackageName());
        if (res != 0) {
            ImageView logo = new ImageView(this);
            logo.setImageResource(res);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(150), dp(150));
            ip.gravity = Gravity.CENTER;
            box.addView(logo, ip);
        } else {
            TextView pig = new TextView(this);
            pig.setText("🐷");
            pig.setTextSize(52);
            pig.setGravity(Gravity.CENTER);
            box.addView(pig);
        }
        TextView name = new TextView(this);
        name.setText("Копилка-Хрюндель");
        name.setTextSize(22);
        name.setTextColor(0xFF8A5A2B);
        name.setGravity(Gravity.CENTER);
        box.addView(name);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
        lp.gravity = Gravity.CENTER;
        f.addView(box, lp);
        return f;
    }
    private void hideSplash() {
        if (splash == null || splash.getVisibility() != View.VISIBLE) return;
        splash.animate().alpha(0f).setDuration(320).withEndAction(new Runnable() {
            @Override public void run() { splash.setVisibility(View.GONE); }
        }).start();
    }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    private void js(String s) { if (pageReady) web.evaluateJavascript(s, null); }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }

    public class Bridge {
        @JavascriptInterface public void copy(String text) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Хрюндель", text));
        }
        @JavascriptInterface public void open(String url) {
            h.post(new Runnable() { @Override public void run() { handle(Uri.parse(url)); } });
        }
        @JavascriptInterface public void share(final String text) {
            h.post(new Runnable() { @Override public void run() {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(i, "Поделиться"));
            } });
        }
    }
}
