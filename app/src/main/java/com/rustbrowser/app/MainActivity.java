package com.rustbrowser.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.net.URLEncoder;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {
    private static final String HOME = "https://rustbrowser.home/";
    private static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static final String[][] ENGINES = {
            {"google", "Google", "https://www.google.com/search?q="},
            {"yandex", "Яндекс", "https://ya.ru/search/?text="},
            {"ddg", "DuckDuckGo", "https://duckduckgo.com/?q="},
            {"brave", "Brave", "https://search.brave.com/search?q="},
            {"startpage", "Startpage", "https://www.startpage.com/sp/search?query="}
    };

    private static final String COSMETIC_JS =
            "(function(){if(!window.RustAdblock)return;function a(){var c={},i={};"
            + "document.querySelectorAll('[class],[id]').forEach(function(e){if(e.id)i[e.id]=1;"
            + "if(typeof e.className==='string'&&e.className)e.className.split(/\\s+/).forEach(function(x){if(x)c[x]=1;});});"
            + "var css=window.RustAdblock.getCosmeticCss(location.href,Object.keys(c).join(','),Object.keys(i).join(','));"
            + "if(location.hostname.indexOf('duckduckgo.com')!==-1)"
            + "css+='\\n[data-testid=\"mobile-app-banner\"],.js-badge-link,.badge-link,.ddg-extension-hide,.header--aside__msg,.onboarding-ed,.js-serp-bottom-right,.atb-banner,.js-side-promo{display:none!important}\\n';"
            + "if(!css)return;var s=document.getElementById('rust-adblock-css');"
            + "if(!s){s=document.createElement('style');s.id='rust-adblock-css';(document.head||document.documentElement).appendChild(s);}"
            + "if(s.textContent!==css)s.textContent=css;}a();"
            + "if(!window.__rObs&&window.MutationObserver&&document.documentElement){window.__rObs=1;var t=null;"
            + "new MutationObserver(function(){if(t)return;t=setTimeout(function(){t=null;a();},150);})"
            + ".observe(document.documentElement,{childList:true,subtree:true});}})();";

    private static final String HOME_HTML =
            "<!DOCTYPE html><html lang='ru'><head><meta charset='UTF-8'>"
            + "<meta name='viewport' content='width=device-width,initial-scale=1,maximum-scale=1'><style>"
            + "*{box-sizing:border-box;margin:0;padding:0;-webkit-tap-highlight-color:transparent}"
            + "body{min-height:100vh;font-family:-apple-system,Roboto,sans-serif;color:#F8FAFC;background:#070A12;"
            + "overflow-x:hidden;display:flex;align-items:center;justify-content:center;padding:24px 18px;position:relative}"
            + ".o{position:fixed;border-radius:50%;filter:blur(70px);opacity:.55;z-index:0;animation:f 12s ease-in-out infinite alternate}"
            + ".o1{width:260px;height:260px;background:radial-gradient(circle,#38BDF8,#2563EB);top:-70px;left:-60px}"
            + ".o2{width:280px;height:280px;background:radial-gradient(circle,#A855F7,#4F46E5);bottom:-80px;right:-70px;animation-delay:-4s}"
            + ".o3{width:190px;height:190px;background:radial-gradient(circle,#2DD4BF,#0EA5E9);top:42%;left:55%;opacity:.32;animation-delay:-8s}"
            + "@keyframes f{0%{transform:translate(0,0) scale(1)}100%{transform:translate(18px,-22px) scale(1.08)}}"
            + ".g{position:relative;z-index:1;width:100%;max-width:440px;padding:26px 20px 22px;border-radius:30px;"
            + "background:linear-gradient(155deg,rgba(255,255,255,.16),rgba(255,255,255,.04));"
            + "backdrop-filter:blur(28px) saturate(180%);-webkit-backdrop-filter:blur(28px) saturate(180%);"
            + "border:1px solid rgba(255,255,255,.24);box-shadow:0 24px 54px rgba(0,0,0,.52),inset 0 1px 0 rgba(255,255,255,.35)}"
            + ".b{display:flex;flex-direction:column;align-items:center;text-align:center;margin-bottom:20px}"
            + ".l{width:54px;height:54px;border-radius:18px;display:flex;align-items:center;justify-content:center;font-size:26px;margin-bottom:12px;"
            + "background:linear-gradient(145deg,rgba(255,255,255,.26),rgba(56,189,248,.18));border:1px solid rgba(255,255,255,.35)}"
            + "h1{font-size:23px;font-weight:700;background:linear-gradient(180deg,#FFF,#CBD5E1);-webkit-background-clip:text;-webkit-text-fill-color:transparent}"
            + ".p{margin-top:8px;display:inline-flex;align-items:center;gap:6px;padding:5px 12px;border-radius:999px;font-size:12px;color:#E2E8F0;"
            + "background:rgba(255,255,255,.09);border:1px solid rgba(255,255,255,.16)}"
            + ".d{width:7px;height:7px;border-radius:50%;background:__D__;box-shadow:0 0 8px __D__}"
            + ".s{display:flex;align-items:center;gap:8px;padding:6px 6px 6px 16px;border-radius:20px;background:rgba(10,14,26,.48);border:1px solid rgba(255,255,255,.2)}"
            + ".s input{flex:1;min-width:0;border:none;outline:none;background:transparent;color:#FFF;font-size:15px;padding:8px 0}"
            + ".s input::placeholder{color:rgba(226,232,240,.55)}"
            + ".s button{border:none;border-radius:15px;padding:10px 16px;font-size:14px;font-weight:600;color:#FFF;"
            + "background:linear-gradient(135deg,rgba(56,189,248,.85),rgba(129,140,248,.85));border:1px solid rgba(255,255,255,.32)}"
            + ".gr{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;margin-top:18px}"
            + ".t{display:flex;flex-direction:column;align-items:center;gap:6px;padding:12px 4px;border-radius:18px;text-decoration:none;color:#E2E8F0;font-size:11px;"
            + "background:linear-gradient(160deg,rgba(255,255,255,.13),rgba(255,255,255,.04));border:1px solid rgba(255,255,255,.16)}"
            + ".t:active{transform:scale(.95);background:rgba(255,255,255,.2)}.i{font-size:19px}"
            + ".ft{margin-top:16px;display:flex;justify-content:space-between;font-size:12px;color:rgba(226,232,240,.68);padding:0 4px}"
            + ".cf{color:#7DD3FC;text-decoration:none;font-weight:500}</style></head><body>"
            + "<div class='o o1'></div><div class='o o2'></div><div class='o o3'></div><div class='g'>"
            + "<div class='b'><div class='l'>🦀</div><h1>RustBrowser</h1><div class='p'><span class='d'></span>__S__ · __E__</div></div>"
            + "<form class='s' onsubmit='go(event)'><input id='q' placeholder='Поиск или адрес' autocomplete='off'><button>Найти</button></form>"
            + "<div class='gr'>"
            + "<a class='t' href='#' onclick=\"u('https://ru.wikipedia.org');return false\"><span class='i'>📚</span>Wiki</a>"
            + "<a class='t' href='#' onclick=\"u('https://github.com');return false\"><span class='i'>💻</span>GitHub</a>"
            + "<a class='t' href='#' onclick=\"u('https://habr.com');return false\"><span class='i'>⚡</span>Habr</a>"
            + "<a class='t' href='#' onclick=\"u('https://adblock-tester.com');return false\"><span class='i'>🛡</span>Тест</a>"
            + "</div><div class='ft'><span>Заблокировано: __T__</span><a class='cf' href='#' onclick='cfg();return false'>Настройки ⚙</a></div></div>"
            + "<script>function go(e){e.preventDefault();var v=document.getElementById('q').value.trim();if(v&&window.RustAdblock)RustAdblock.openFromHome(v);}"
            + "function u(x){if(window.RustAdblock)RustAdblock.openFromHome(x);}function cfg(){if(window.RustAdblock)RustAdblock.openSettings();}</script></body></html>";

    private SharedPreferences prefs;
    private String defaultUa = "";
    private LinearLayout mainBox, engineRow;
    private FrameLayout settingsOverlay;
    private WebView web;
    private EditText urlBar;
    private ProgressBar progress;
    private Button shieldBtn, backBtn, fwdBtn;
    private TextView totalTxt;
    private Switch adblockSw;

    private volatile boolean adblock = true;
    private volatile String curUrl = HOME;
    private String engineId = "google";
    private boolean desktop = false, jsOn = true, block3p = true;
    private final AtomicInteger pageBlocked = new AtomicInteger(0), allBlocked = new AtomicInteger(0);

    private class Bridge {
        @JavascriptInterface
        public String getCosmeticCss(String p, String c, String i) {
            return (!adblock || isHome(p)) ? "" : RustCore.getCosmeticCss(p != null ? p : "", c != null ? c : "", i != null ? i : "");
        }
        @JavascriptInterface
        public void openFromHome(String s) { if (isHome(curUrl)) runOnUiThread(() -> loadInput(s)); }
        @JavascriptInterface
        public void openSettings() { if (isHome(curUrl)) runOnUiThread(() -> showSettings(true)); }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("rb_prefs", MODE_PRIVATE);
        adblock = prefs.getBoolean("ab", true);
        engineId = prefs.getString("eng", "google");
        desktop = prefs.getBoolean("desk", false);
        jsOn = prefs.getBoolean("js", true);
        block3p = prefs.getBoolean("b3p", true);
        allBlocked.set(prefs.getInt("tot", 0));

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
        topBar.setBackground(glass(24, 0xCC1A2236, 0xB80E1424, 0x3DFFFFFF));
        topBar.setElevation(dp(8));
        topBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.setMargins(dp(10), dp(8), dp(10), dp(6));
        topBar.setLayoutParams(tp);

        urlBar = new EditText(this);
        urlBar.setHint("Поиск или адрес");
        urlBar.setTextColor(Color.WHITE);
        urlBar.setHintTextColor(0xFF94A3B8);
        urlBar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        urlBar.setSingleLine(true);
        urlBar.setSelectAllOnFocus(true);
        urlBar.setEllipsize(TextUtils.TruncateAt.END);
        urlBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBar.setBackground(glass(18, 0x66060A14, 0x7A090F1E, 0x26FFFFFF));
        urlBar.setPadding(dp(14), dp(9), dp(14), dp(9));
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(0, -2, 1f);
        up.setMargins(dp(2), 0, dp(6), 0);
        urlBar.setLayoutParams(up);

        Button reloadBtn = iconBtn("↻", 18);
        topBar.addView(urlBar);
        topBar.addView(reloadBtn);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(ColorStateList.valueOf(0xFF38BDF8));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(0));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(3));
        pp.setMargins(dp(18), 0, dp(18), dp(4));
        progress.setLayoutParams(pp);
        progress.setVisibility(View.INVISIBLE);

        web = new WebView(this);
        web.setBackgroundColor(0xFF070A12);
        web.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        WebSettings ws = web.getSettings();
        defaultUa = ws.getUserAgentString();
        ws.setDomStorageEnabled(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        applySettings();
        web.addJavascriptInterface(new Bridge(), "RustAdblock");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (isHome(u)) { loadHome(); return true; }
                return !(u.startsWith("http://") || u.startsWith("https://"));
            }
            @Override
            public void onPageStarted(WebView v, String u, Bitmap f) {
                curUrl = u != null ? u : "";
                pageBlocked.set(0);
                updateShield(0);
                updateNav();
                urlBar.setText(isHome(curUrl) ? "" : curUrl);
            }
            @Override
            public void onPageCommitVisible(WebView v, String u) {
                if (adblock && !isHome(u)) v.evaluateJavascript(COSMETIC_JS, null);
            }
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (!adblock || r.isForMainFrame() || isHome(u)) return super.shouldInterceptRequest(v, r);
                Map<String, String> h = r.getRequestHeaders();
                String ref = hdr(h, "Referer");
                String src = !ref.isEmpty() ? ref : curUrl;
                if (RustCore.isBlockedRequest(u, src, hdr(h, "Accept"), hdr(h, "Sec-Fetch-Dest"))) {
                    int n = pageBlocked.incrementAndGet();
                    allBlocked.incrementAndGet();
                    runOnUiThread(() -> updateShield(n));
                    return new WebResourceResponse(null, null, null);
                }
                return super.shouldInterceptRequest(v, r);
            }
            @Override
            public void onPageFinished(WebView v, String u) {
                curUrl = u != null ? u : "";
                urlBar.setText(isHome(curUrl) ? "" : curUrl);
                updateNav();
                if (adblock && !isHome(curUrl)) v.evaluateJavascript(COSMETIC_JS, null);
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                progress.setVisibility(p < 100 && !isHome(curUrl) ? View.VISIBLE : View.INVISIBLE);
                progress.setProgress(p);
            }
        });

        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setBackground(glass(26, 0xD41B2438, 0xC80D1322, 0x42FFFFFF));
        dock.setElevation(dp(10));
        dock.setPadding(dp(8), dp(5), dp(8), dp(5));
        LinearLayout.LayoutParams dkp = new LinearLayout.LayoutParams(-1, -2);
        dkp.setMargins(dp(14), dp(6), dp(14), dp(10));
        dock.setLayoutParams(dkp);

        backBtn = dockBtn("‹", 22);
        fwdBtn = dockBtn("›", 22);
        Button homeBtn = dockBtn("⌂", 21);
        shieldBtn = dockBtn("🛡", 15);
        Button cfgBtn = dockBtn("⚙", 19);
        dock.addView(backBtn); dock.addView(fwdBtn); dock.addView(homeBtn); dock.addView(shieldBtn); dock.addView(cfgBtn);

        backBtn.setOnClickListener(v -> { if (web.canGoBack()) web.goBack(); });
        fwdBtn.setOnClickListener(v -> { if (web.canGoForward()) web.goForward(); });
        homeBtn.setOnClickListener(v -> loadHome());
        reloadBtn.setOnClickListener(v -> { if (isHome(curUrl)) loadHome(); else web.reload(); });
        shieldBtn.setOnClickListener(v -> setAdblock(!adblock));
        cfgBtn.setOnClickListener(v -> showSettings(true));
        urlBar.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_GO || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                loadInput(urlBar.getText().toString()); return true;
            }
            return false;
        });

        mainBox.addView(topBar); mainBox.addView(progress); mainBox.addView(web); mainBox.addView(dock);
        settingsOverlay = buildSettings();
        root.addView(mainBox, new FrameLayout.LayoutParams(-1, -1));
        root.addView(settingsOverlay, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        updateShield(0); updateNav(); loadHome();
    }

    @Override
    protected void onPause() {
        super.onPause();
        prefs.edit().putInt("tot", allBlocked.get()).apply();
    }

    private FrameLayout buildSettings() {
        FrameLayout ov = new FrameLayout(this);
        ov.setBackgroundColor(0x99040710);
        ov.setVisibility(View.GONE);
        ov.setAlpha(0f);
        ov.setClickable(true);
        ov.setOnClickListener(v -> showSettings(false));

        ScrollView sc = new ScrollView(this);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        sp.setMargins(dp(16), dp(28), dp(16), dp(28));
        sc.setLayoutParams(sp);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(28, 0xEA1B243B, 0xEB0E1426, 0x4DFFFFFF));
        card.setElevation(dp(16));
        card.setPadding(dp(20), dp(18), dp(20), dp(20));
        card.setClickable(true);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView ttl = new TextView(this);
        ttl.setText("Настройки"); ttl.setTextColor(Color.WHITE);
        ttl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20); ttl.setTypeface(Typeface.DEFAULT_BOLD);
        ttl.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        Button close = iconBtn("✕", 16);
        close.setOnClickListener(v -> showSettings(false));
        head.addView(ttl); head.addView(close); card.addView(head);

        card.addView(secLabel("ПОИСКОВАЯ СИСТЕМА"));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        engineRow = new LinearLayout(this);
        hs.addView(engineRow);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.setMargins(0, dp(8), 0, dp(14));
        hs.setLayoutParams(hp);
        card.addView(hs);
        rebuildEngines();

        card.addView(secLabel("ЗАЩИТА И ОТОБРАЖЕНИЕ"));
        adblockSw = addSwitch(card, "Блокировщик рекламы (uBlock)", "Реклама, трекеры и майнеры", adblock, v -> { if (v != adblock) setAdblock(v); });
        addSwitch(card, "Версия для ПК", "Открывать сайты как на компьютере", desktop, v -> { desktop = v; prefs.edit().putBoolean("desk", v).apply(); applySettings(); if (!isHome(curUrl)) web.reload(); });
        addSwitch(card, "JavaScript", "Нужен для работы большинства сайтов", jsOn, v -> { jsOn = v; prefs.edit().putBoolean("js", v).apply(); applySettings(); if (!isHome(curUrl)) web.reload(); });
        addSwitch(card, "Блокировать сторонние cookie", "Защита от отслеживания", block3p, v -> { block3p = v; prefs.edit().putBoolean("b3p", v).apply(); applySettings(); });

        totalTxt = new TextView(this);
        totalTxt.setTextColor(0xFF94A3B8); totalTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.setMargins(dp(4), dp(12), dp(4), dp(14));
        totalTxt.setLayoutParams(stp);
        card.addView(totalTxt);

        Button clr = new Button(this);
        clr.setText("Очистить кэш, куки и историю"); clr.setAllCaps(false);
        clr.setTextColor(0xFFFCA5A5); clr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        clr.setBackground(glass(18, 0x40EF4444, 0x26DC2626, 0x55FCA5A5));
        clr.setPadding(dp(16), dp(12), dp(16), dp(12));
        clr.setOnClickListener(v -> clearData());
        card.addView(clr, new LinearLayout.LayoutParams(-1, -2));

        sc.addView(card); ov.addView(sc);
                return ov;
    }

    private void rebuildEngines() {
        engineRow.removeAllViews();
        for (String[] e : ENGINES) {
            boolean sel = e[0].equals(engineId);
            Button p = new Button(this);
            p.setText(e[1]); p.setAllCaps(false); p.setMinWidth(0); p.setMinimumWidth(0); p.setMinHeight(0); p.setMinimumHeight(0);
            p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            p.setTextColor(sel ? Color.WHITE : 0xFFCBD5E1);
            p.setPadding(dp(14), dp(8), dp(14), dp(8));
            p.setBackground(sel ? glass(16, 0xCC38BDF8, 0xCC6366F1, 0x80FFFFFF) : glass(16, 0x26FFFFFF, 0x12FFFFFF, 0x30FFFFFF));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, dp(8), 0);
            p.setLayoutParams(lp);
            p.setOnClickListener(v -> { engineId = e[0]; prefs.edit().putString("eng", engineId).apply(); rebuildEngines(); if (isHome(curUrl)) loadHome(); });
            engineRow.addView(p);
        }
    }

    private interface BoolCb { void on(boolean v); }

    private Switch addSwitch(LinearLayout p, String t, String sub, boolean init, BoolCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(glass(18, 0x1FFFFFFF, 0x0FFFFFFF, 0x24FFFFFF));
        row.setPadding(dp(14), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.setMargins(0, dp(8), 0, 0);
        row.setLayoutParams(rp);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        TextView a = new TextView(this); a.setText(t); a.setTextColor(Color.WHITE); a.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        TextView b = new TextView(this); b.setText(sub); b.setTextColor(0xFF94A3B8); b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tx.addView(a); tx.addView(b);
        Switch sw = new Switch(this);
        sw.setChecked(init);
        sw.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        sw.setTrackTintList(ColorStateList.valueOf(0xFF38BDF8));
        sw.setOnCheckedChangeListener((btn, v) -> cb.on(v));
        row.setOnClickListener(v -> sw.toggle());
        row.addView(tx); row.addView(sw); p.addView(row);
        return sw;
    }

    private TextView secLabel(String s) {
        TextView tv = new TextView(this);
        tv.setText(s); tv.setTextColor(0xFF7DD3FC); tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD); tv.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(4), dp(14), dp(4), dp(2));
        tv.setLayoutParams(lp);
        return tv;
    }

    private void showSettings(boolean show) {
        if (show) {
            hideKb(); urlBar.clearFocus();
            if (adblockSw != null && adblockSw.isChecked() != adblock) adblockSw.setChecked(adblock);
            if (totalTxt != null) totalTxt.setText("Всего заблокировано угроз и рекламы: " + allBlocked.get());
            prefs.edit().putInt("tot", allBlocked.get()).apply();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) mainBox.setRenderEffect(RenderEffect.createBlurEffect(20f, 20f, Shader.TileMode.CLAMP));
            settingsOverlay.setVisibility(View.VISIBLE);
            settingsOverlay.animate().alpha(1f).setDuration(170).start();
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) mainBox.setRenderEffect(null);
            settingsOverlay.animate().alpha(0f).setDuration(140).withEndAction(() -> settingsOverlay.setVisibility(View.GONE)).start();
        }
    }

    private void setAdblock(boolean on) {
        adblock = on; prefs.edit().putBoolean("ab", on).apply();
        pageBlocked.set(0); updateShield(0);
        if (adblockSw != null && adblockSw.isChecked() != on) adblockSw.setChecked(on);
        if (isHome(curUrl)) loadHome(); else web.reload();
    }

    private void applySettings() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(jsOn);
        s.setUserAgentString(desktop ? DESKTOP_UA : defaultUa);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(desktop);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, !block3p);
    }

    private void clearData() {
        web.clearCache(true); web.clearHistory(); web.clearFormData();
        CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        Toast.makeText(this, "Кэш, куки и история очищены", Toast.LENGTH_SHORT).show();
        showSettings(false); loadHome();
    }

    private void loadHome() {
        curUrl = HOME; pageBlocked.set(0); updateShield(0); urlBar.setText("");
        String html = HOME_HTML
                .replace("__E__", engineName(engineId))
                .replace("__S__", adblock ? "Защита активна" : "Защита выключена")
                .replace("__D__", adblock ? "#4ADE80" : "#64748B")
                .replace("__T__", String.valueOf(allBlocked.get()));
        web.loadDataWithBaseURL(HOME, html, "text/html", "UTF-8", null);
        updateNav();
    }

    private void loadInput(String raw) {
        String t = raw != null ? raw.trim() : "";
        if (t.isEmpty()) { loadHome(); return; }
        String u = RustCore.normalizeUrl(t);
        if (u.startsWith("https://duckduckgo.com/?q=") && !t.toLowerCase().contains("duckduckgo.com")) {
            try { u = enginePrefix(engineId) + URLEncoder.encode(t, "UTF-8"); } catch (Exception ignored) {}
        }
        curUrl = u; web.loadUrl(u); urlBar.clearFocus(); hideKb();
    }

    private String engineName(String id) { for (String[] e : ENGINES) if (e[0].equals(id)) return e[1]; return "Google"; }
    private String enginePrefix(String id) { for (String[] e : ENGINES) if (e[0].equals(id)) return e[2]; return ENGINES[0][2]; }
    private boolean isHome(String u) { return u != null && u.startsWith(HOME); }
    private void updateNav() { backBtn.setAlpha(web.canGoBack() ? 1f : 0.35f); fwdBtn.setAlpha(web.canGoForward() ? 1f : 0.35f); }

    private void updateShield(int n) {
        shieldBtn.setText(adblock && n > 0 ? "🛡 " + n : "🛡");
        shieldBtn.setTextColor(adblock ? 0xFF4ADE80 : 0xFF64748B);
    }

    private Button iconBtn(String t, int sp) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); b.setAllCaps(false);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        b.setBackground(glass(16, 0x28FFFFFF, 0x12FFFFFF, 0x33FFFFFF));
        return b;
    }

    private Button dockBtn(String t, int sp) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); b.setAllCaps(false);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setBackgroundColor(0); b.setPadding(dp(6), dp(8), dp(6), dp(8));
        b.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return b;
    }

    private GradientDrawable glass(int r, int c1, int c2, int st) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{c1, c2});
        d.setCornerRadius(dp(r)); d.setStroke(dp(1), st);
        return d;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private void hideKb() { InputMethodManager i = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE); if (i != null) i.hideSoftInputFromWindow(urlBar.getWindowToken(), 0); }

    private static String hdr(Map<String, String> h, String k) {
        if (h == null) return "";
        for (Map.Entry<String, String> e : h.entrySet())
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(k)) return e.getValue() != null ? e.getValue() : "";
        return "";
    }

    @Override
    public void onBackPressed() {
        if (settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE) showSettings(false);
        else if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
    }
        
