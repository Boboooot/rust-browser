package com.rustbrowser.app;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity implements WotUi.Callback {
    private WotStore store;
    private String defaultUa = "";

    private LinearLayout mainBox;
    private FrameLayout webContainer, overlayBox, fullscreenBox;
    private EditText urlBar;
    private ProgressBar progress;
    private Button backBtn, fwdBtn, tabsBtn;

    private final List<WotWebView> tabs = new ArrayList<>();
    private int activeIdx = 0;

    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;

    private class Bridge {
        private final WotWebView tab;
        Bridge(WotWebView tab) { this.tab = tab; }

        @JavascriptInterface
        public String getCosmeticCss(String p, String c, String i) {
            return (!store.adblock || WotStore.isHome(p)) ? ""
                    : RustCore.getCosmeticCss(p != null ? p : "", c != null ? c : "", i != null ? i : "");
        }

        @JavascriptInterface
        public void openFromHome(String input) {
            if (!WotStore.isHome(tab.currentUrl)) return;
            runOnUiThread(() -> loadInput(tab, input));
        }

        @JavascriptInterface
        public void setEngine(String id) {
            if (!WotStore.isHome(tab.currentUrl) || id == null) return;
            runOnUiThread(() -> {
                store.engineId = id;
                store.save();
                loadHome(tab);
            });
        }

        @JavascriptInterface
        public void toggleAdblock() {
            if (!WotStore.isHome(tab.currentUrl)) return;
            runOnUiThread(() -> onAdblockChanged(!store.adblock));
        }

        @JavascriptInterface
        public void downloadUpdate() {
            if (!WotStore.isHome(tab.currentUrl)) return;
            runOnUiThread(() -> startDownload(WotStore.UPDATE_URL, defaultUa,
                    "attachment; filename=\"WOT.apk\"", "application/vnd.android.package-archive"));
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new WotStore(this);
        getWindow().setStatusBarColor(0xFF070A12);
        getWindow().setNavigationBarColor(0xFF070A12);
        new Thread(RustCore::initAdblock).start();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF070A12);

        mainBox = new LinearLayout(this);
        mainBox.setOrientation(LinearLayout.VERTICAL);
        mainBox.setBackgroundColor(0xFF070A12);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackground(WotUi.glass(this, 24, 0xCC1A2236, 0xB80E1424, 0x3DFFFFFF));
        topBar.setElevation(WotUi.dp(this, 8));
        topBar.setPadding(WotUi.dp(this, 8), WotUi.dp(this, 6), WotUi.dp(this, 8), WotUi.dp(this, 6));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.setMargins(WotUi.dp(this, 10), WotUi.dp(this, 8), WotUi.dp(this, 10), WotUi.dp(this, 6));
        topBar.setLayoutParams(tp);

        urlBar = new EditText(this);
        urlBar.setHint("WOT · поиск или адрес");
        urlBar.setTextColor(Color.WHITE);
        urlBar.setHintTextColor(0xFF94A3B8);
        urlBar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        urlBar.setSingleLine(true);
        urlBar.setSelectAllOnFocus(true);
        urlBar.setEllipsize(TextUtils.TruncateAt.END);
        urlBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBar.setBackground(WotUi.glass(this, 18, 0x66060A14, 0x7A090F1E, 0x26FFFFFF));
        urlBar.setPadding(WotUi.dp(this, 14), WotUi.dp(this, 9), WotUi.dp(this, 14), WotUi.dp(this, 9));
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(0, -2, 1f);
        up.setMargins(WotUi.dp(this, 2), 0, WotUi.dp(this, 6), 0);
        urlBar.setLayoutParams(up);

        Button reloadBtn = WotUi.iconBtn(this, "↻", 18);
        topBar.addView(urlBar);
        topBar.addView(reloadBtn);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(ColorStateList.valueOf(0xFF38BDF8));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(0));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, WotUi.dp(this, 3));
        pp.setMargins(WotUi.dp(this, 18), 0, WotUi.dp(this, 18), WotUi.dp(this, 4));
        progress.setLayoutParams(pp);
        progress.setVisibility(View.INVISIBLE);

        webContainer = new FrameLayout(this);
        webContainer.setBackgroundColor(0xFF070A12);
        webContainer.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));

        // Нижняя панель: Назад · Вперёд · Домой (по центру) · Вкладки · Меню
        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setBackground(WotUi.glass(this, 26, 0xD41B2438, 0xC80D1322, 0x42FFFFFF));
        dock.setElevation(WotUi.dp(this, 10));
        dock.setPadding(WotUi.dp(this, 8), WotUi.dp(this, 5), WotUi.dp(this, 8), WotUi.dp(this, 5));
        LinearLayout.LayoutParams dkp = new LinearLayout.LayoutParams(-1, -2);
        dkp.setMargins(WotUi.dp(this, 14), WotUi.dp(this, 6), WotUi.dp(this, 14), WotUi.dp(this, 10));
        dock.setLayoutParams(dkp);

        backBtn = WotUi.dockBtn(this, "‹", 23);
        fwdBtn = WotUi.dockBtn(this, "›", 23);
        Button homeBtn = WotUi.dockBtn(this, "⌂", 22);
        homeBtn.setTextColor(0xFF7DD3FC);
        tabsBtn = WotUi.dockBtn(this, "❐ 1", 15);
        Button menuBtn = WotUi.dockBtn(this, "⚙", 19);

        dock.addView(backBtn);
        dock.addView(fwdBtn);
        dock.addView(homeBtn);
        dock.addView(tabsBtn);
        dock.addView(menuBtn);

        backBtn.setOnClickListener(v -> { WotWebView t = activeTab(); if (t != null && t.canGoBack()) t.goBack(); });
        fwdBtn.setOnClickListener(v -> { WotWebView t = activeTab(); if (t != null && t.canGoForward()) t.goForward(); });
        homeBtn.setOnClickListener(v -> { WotWebView t = activeTab(); if (t != null) loadHome(t); });
        tabsBtn.setOnClickListener(v -> openOverlay(WotUi.buildTabsCard(this, tabs, activeIdx, this)));
        menuBtn.setOnClickListener(v -> openOverlay(WotUi.buildMenuCard(this, store, 0, this)));
        reloadBtn.setOnClickListener(v -> {
            WotWebView t = activeTab();
            if (t == null) return;
            if (WotStore.isHome(t.currentUrl)) loadHome(t); else t.reload();
        });
        urlBar.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_GO || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                WotWebView t = activeTab();
                if (t != null) loadInput(t, urlBar.getText().toString());
                return true;
            }
            return false;
        });

        mainBox.addView(topBar);
        mainBox.addView(progress);
        mainBox.addView(webContainer);
        mainBox.addView(dock);

        overlayBox = new FrameLayout(this);
        overlayBox.setBackgroundColor(0x99040710);
        overlayBox.setVisibility(View.GONE);
        overlayBox.setClickable(true);
        overlayBox.setOnClickListener(v -> onClose());

        fullscreenBox = new FrameLayout(this);
        fullscreenBox.setBackgroundColor(Color.BLACK);
        fullscreenBox.setVisibility(View.GONE);

        root.addView(mainBox, new FrameLayout.LayoutParams(-1, -1));
        root.addView(overlayBox, new FrameLayout.LayoutParams(-1, -1));
        root.addView(fullscreenBox, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        createTab(null);
    }

    private WotWebView activeTab() {
        return (activeIdx >= 0 && activeIdx < tabs.size()) ? tabs.get(activeIdx) : null;
    }

    private void createTab(String url) {
        WotWebView tab = new WotWebView(this);
        tab.setBackgroundColor(0xFF070A12);
        tab.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        WebSettings ws = tab.getSettings();
        if (defaultUa.isEmpty()) defaultUa = ws.getUserAgentString();
        ws.setDomStorageEnabled(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        ws.setMediaPlaybackRequiresUserGesture(false);
        applySettingsToTab(tab);

        tab.addJavascriptInterface(new Bridge(tab), "WotBridge");
        tab.setDownloadListener(this::startDownload);

        tab.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (WotStore.isHome(u)) { loadHome(tab); return true; }
                if (u.equals(WotStore.UPDATE_URL)) {
                    startDownload(u, v.getSettings().getUserAgentString(), null, "application/vnd.android.package-archive");
                    return true;
                }
                if (u.startsWith("http://") || u.startsWith("https://")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception ignored) {}
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String u, Bitmap f) {
                tab.currentUrl = u != null ? u : "";
                tab.getSettings().setJavaScriptEnabled(WotStore.isHome(tab.currentUrl) || store.jsOn);
                tab.pageBlocked.set(0);
                if (tab == activeTab()) syncUiFromActiveTab();
            }

            @Override
            public void onPageCommitVisible(WebView v, String u) {
                injectScripts(tab, u);
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (!store.adblock || r.isForMainFrame() || WotStore.isHome(u)) {
                    return super.shouldInterceptRequest(v, r);
                }
                Map<String, String> h = r.getRequestHeaders();
                String ref = hdr(h, "Referer");
                String src = !ref.isEmpty() ? ref : tab.currentUrl;
                if (RustCore.isBlockedRequest(u, src, hdr(h, "Accept"), hdr(h, "Sec-Fetch-Dest"))) {
                    tab.pageBlocked.incrementAndGet();
                    store.totalBlocked.incrementAndGet();
                    return new WebResourceResponse(null, null, null);
                }
                return super.shouldInterceptRequest(v, r);
            }

            @Override
            public void onPageFinished(WebView v, String u) {
                tab.currentUrl = u != null ? u : "";
                if (!WotStore.isHome(tab.currentUrl)) {
                    String title = v.getTitle();
                    if (title != null && !title.isEmpty()) tab.pageTitle = title;
                    store.addHistory(tab.pageTitle, tab.currentUrl);
                } else {
                    tab.pageTitle = "WOT";
                }
                if (tab == activeTab()) syncUiFromActiveTab();
                injectScripts(tab, tab.currentUrl);
            }
        });

        tab.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                if (tab == activeTab()) {
                    progress.setVisibility(p < 100 && !WotStore.isHome(tab.currentUrl) ? View.VISIBLE : View.INVISIBLE);
                    progress.setProgress(p);
                }
            }

            @Override
            public void onReceivedTitle(WebView v, String title) {
                if (title != null && !title.isEmpty() && !WotStore.isHome(tab.currentUrl)) tab.pageTitle = title;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                enterFullscreen(view, callback);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }
        });

        tabs.add(tab);
        webContainer.addView(tab);
        switchToTab(tabs.size() - 1);
        if (url == null || url.isEmpty()) loadHome(tab); else loadInput(tab, url);
    }

    private void injectScripts(WotWebView tab, String url) {
        if (url == null || WotStore.isHome(url)) return;
        if (store.bgPlay) tab.evaluateJavascript(WotScripts.YT_BG_JS, null);
        if (store.adblock) {
            tab.evaluateJavascript(WotScripts.COSMETIC_JS, null);
            tab.evaluateJavascript(WotScripts.YT_AD_JS, null);
        }
    }

    private void switchToTab(int idx) {
        if (idx < 0 || idx >= tabs.size()) return;
        activeIdx = idx;
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setVisibility(i == activeIdx ? View.VISIBLE : View.GONE);
        }
        syncUiFromActiveTab();
    }

    private void syncUiFromActiveTab() {
        WotWebView t = activeTab();
        if (t == null) return;
        urlBar.setText(WotStore.isHome(t.currentUrl) ? "" : t.currentUrl);
        backBtn.setAlpha(t.canGoBack() ? 1f : 0.35f);
        fwdBtn.setAlpha(t.canGoForward() ? 1f : 0.35f);
        tabsBtn.setText("❐ " + tabs.size());
    }

    private void applySettingsToTab(WotWebView tab) {
        tab.allowBackground = store.bgPlay;
        WebSettings s = tab.getSettings();
        s.setJavaScriptEnabled(WotStore.isHome(tab.currentUrl) || store.jsOn);
        s.setUserAgentString(store.desktop ? WotStore.DESKTOP_UA : defaultUa);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(store.desktop);
        s.setTextZoom(store.zoom);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(tab, !store.block3p);
    }

    private void loadHome(WotWebView tab) {
        tab.currentUrl = WotStore.HOME_URL;
        tab.pageTitle = "WOT";
        tab.pageBlocked.set(0);
        tab.getSettings().setJavaScriptEnabled(true);
        tab.loadDataWithBaseURL(WotStore.HOME_URL, WotScripts.buildHomeHtml(store), "text/html", "UTF-8", null);
        if (tab == activeTab()) syncUiFromActiveTab();
    }

    private void loadInput(WotWebView tab, String raw) {
        String t = raw != null ? raw.trim() : "";
        if (t.isEmpty()) { loadHome(tab); return; }
        String u = RustCore.normalizeUrl(t);
        if (u.startsWith("https://duckduckgo.com/?q=") && !t.toLowerCase().contains("duckduckgo.com")) {
            try { u = store.enginePrefix() + URLEncoder.encode(t, "UTF-8"); } catch (Exception ignored) {}
        }
        tab.currentUrl = u;
        tab.getSettings().setJavaScriptEnabled(store.jsOn);
        tab.loadUrl(u);
        urlBar.clearFocus();
        hideKb();
    }

    private void startDownload(String url, String ua, String cd, String mime) {
        String fileName = URLUtil.guessFileName(url, cd, mime);
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            String cookies = CookieManager.getInstance().getCookie(url);
            if (cookies != null) req.addRequestHeader("Cookie", cookies);
            if (ua != null && !ua.isEmpty()) req.addRequestHeader("User-Agent", ua);
            req.setTitle(fileName);
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm != null) {
                dm.enqueue(req);
                store.addDownload(fileName, url);
                Toast.makeText(this, "Скачивание: " + fileName, Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (Exception ignored) {}
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
    }

    private void enterFullscreen(View view, WebChromeClient.CustomViewCallback cb) {
        if (customView != null) { cb.onCustomViewHidden(); return; }
        customView = view;
        customCallback = cb;
        fullscreenBox.removeAllViews();
        fullscreenBox.addView(view, new FrameLayout.LayoutParams(-1, -1));
        fullscreenBox.setVisibility(View.VISIBLE);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
        setSystemBarsVisible(false);
    }

    private void exitFullscreen() {
        if (customView == null) return;
        fullscreenBox.removeAllViews();
        fullscreenBox.setVisibility(View.GONE);
        customView = null;
        if (customCallback != null) { customCallback.onCustomViewHidden(); customCallback = null; }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        setSystemBarsVisible(true);
    }

    private void setSystemBarsVisible(boolean visible) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                if (visible) c.show(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                else {
                    c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(visible ? View.SYSTEM_UI_FLAG_VISIBLE
                    : (View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY));
        }
    }

    private void openOverlay(View content) {
        hideKb(); urlBar.clearFocus(); store.save();
        overlayBox.removeAllViews();
        overlayBox.addView(content);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            mainBox.setRenderEffect(RenderEffect.createBlurEffect(20f, 20f, Shader.TileMode.CLAMP));
        }
        overlayBox.setVisibility(View.VISIBLE);
    }

    @Override
    public void onClose() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) mainBox.setRenderEffect(null);
        overlayBox.setVisibility(View.GONE);
        overlayBox.removeAllViews();
    }
 @Override
    public void onCloseTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        WotWebView dead = tabs.remove(index);
        webContainer.removeView(dead);
        dead.stopLoading(); dead.loadUrl("about:blank"); dead.destroy();
        if (tabs.isEmpty()) { createTab(null); onClose(); return; }
        switchToTab(Math.min(activeIdx, tabs.size() - 1));
        openOverlay(WotUi.buildTabsCard(this, tabs, activeIdx, this));
    }

    @Override
    public void onNewTab() {
        createTab(null);
        onClose();
    }

    @Override
    public void onOpenUrl(String url) {
        WotWebView t = activeTab();
        if (t != null) loadInput(t, url);
        onClose();
    }

    @Override
    public void onSettingsChanged(boolean reloadCurrent) {
        for (WotWebView t : tabs) applySettingsToTab(t);
        WotWebView cur = activeTab();
        if (cur != null) {
            if (WotStore.isHome(cur.currentUrl)) loadHome(cur);
            else if (reloadCurrent) cur.reload();
        }
    }

    @Override
    public void onAdblockChanged(boolean enabled) {
        store.adblock = enabled; store.save();
        WotWebView cur = activeTab();
        if (cur != null) {
            if (WotStore.isHome(cur.currentUrl)) loadHome(cur); else cur.reload();
        }
    }

    @Override
    public void onClearAll() {
        for (WotWebView t : tabs) { t.clearCache(true); t.clearHistory(); t.clearFormData(); }
        CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        store.clearHistory();
        Toast.makeText(this, "Кэш, куки и история очищены", Toast.LENGTH_SHORT).show();
        onClose();
        WotWebView cur = activeTab();
        if (cur != null) loadHome(cur);
    }

    @Override
    public void onClearHistory() {
        store.clearHistory();
        openOverlay(WotUi.buildMenuCard(this, store, 1, this));
    }

    @Override
    public void onClearDownloads() {
        store.clearDownloads();
        openOverlay(WotUi.buildMenuCard(this, store, 2, this));
    }

    @Override
    public void onOpenSystemDownloads() {
        try { startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)); }
        catch (Exception e) { Toast.makeText(this, "Папка Загрузки недоступна", Toast.LENGTH_SHORT).show(); }
    }

    @Override
    protected void onPause() {
        super.onPause();
        store.save();
    }

    @Override
    protected void onDestroy() {
        for (WotWebView t : tabs) { t.stopLoading(); t.destroy(); }
        tabs.clear();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (customView != null) exitFullscreen();
        else if (overlayBox.getVisibility() == View.VISIBLE) onClose();
        else {
            WotWebView t = activeTab();
            if (t != null && t.canGoBack()) t.goBack();
            else super.onBackPressed();
        }
    }

    private void hideKb() {
        InputMethodManager i = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (i != null) i.hideSoftInputFromWindow(urlBar.getWindowToken(), 0);
    }

    private static String hdr(Map<String, String> h, String k) {
        if (h == null) return "";
        for (Map.Entry<String, String> e : h.entrySet())
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(k)) return e.getValue() != null ? e.getValue() : "";
        return "";
    }
}
