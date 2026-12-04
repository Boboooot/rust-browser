package com.rustbrowser.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {
    private static final String HOME_URL = "https://rustbrowser.home/";
    private static final String PREFS_NAME = "rust_browser_prefs";

    private static final String KEY_ADBLOCK = "adblock_enabled";
    private static final String KEY_ENGINE = "search_engine";
    private static final String KEY_DESKTOP = "desktop_mode";
    private static final String KEY_JS = "js_enabled";
    private static final String KEY_BLOCK_3P_COOKIES = "block_3p_cookies";
    private static final String KEY_TOTAL_BLOCKED = "total_blocked";

    private static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static final String[][] SEARCH_ENGINES = {
            {"google", "Google", "https://www.google.com/search?q="},
            {"yandex", "Яндекс", "https://ya.ru/search/?text="},
            {"ddg", "DuckDuckGo", "https://duckduckgo.com/?q="},
            {"brave", "Brave", "https://search.brave.com/search?q="},
            {"startpage", "Startpage", "https://www.startpage.com/sp/search?query="}
    };

    private static final String COSMETIC_JS =
            "(function(){"
            + "if(!window.RustAdblock)return;"
            + "function applyCosmetic(){"
            + "var cls={},ids={};"
            + "var els=document.querySelectorAll('[class],[id]');"
            + "for(var i=0;i<els.length;i++){"
            + "var e=els[i];"
            + "if(e.id)ids[e.id]=1;"
            + "if(typeof e.className==='string'&&e.className){"
            + "var parts=e.className.split(/\\s+/);"
            + "for(var j=0;j<parts.length;j++){if(parts[j])cls[parts[j]]=1;}"
            + "}"
            + "}"
            + "var css=window.RustAdblock.getCosmeticCss("
            + "location.href,Object.keys(cls).join(','),Object.keys(ids).join(','));"
            + "if(location.hostname.indexOf('duckduckgo.com')!==-1){"
            + "css+='\\n[data-testid=\"mobile-app-banner\"],.js-badge-link,.badge-link,"
            + ".ddg-extension-hide,.header--aside__msg,.onboarding-ed,.js-serp-bottom-right,"
            + ".atb-banner,.js-side-promo{display:none!important}\\n';"
            + "}"
            + "if(!css)return;"
            + "var s=document.getElementById('rust-adblock-css');"
            + "if(!s){s=document.createElement('style');s.id='rust-adblock-css';"
            + "(document.head||document.documentElement).appendChild(s);}"
            + "if(s.textContent!==css)s.textContent=css;"
            + "}"
            + "applyCosmetic();"
            + "if(!window.__rustAdblockObs&&window.MutationObserver&&document.documentElement){"
            + "window.__rustAdblockObs=true;"
            + "var timer=null;"
            + "new MutationObserver(function(){"
            + "if(timer)return;"
            + "timer=setTimeout(function(){timer=null;applyCosmetic();},150);"
            + "}).observe(document.documentElement,{childList:true,subtree:true});"
            + "}"
            + "})();";

    private static final String HOME_HTML_TEMPLATE =
            "<!DOCTYPE html><html lang='ru'><head><meta charset='UTF-8'>"
            + "<meta name='viewport' content='width=device-width,initial-scale=1,maximum-scale=1'>"
            + "<style>"
            + "*{box-sizing:border-box;margin:0;padding:0;-webkit-tap-highlight-color:transparent}"
            + "body{min-height:100vh;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;"
            + "color:#F8FAFC;background:#070A12;overflow-x:hidden;display:flex;flex-direction:column;"
            + "align-items:center;justify-content:center;padding:24px 18px 36px;position:relative}"
            + ".orb{position:fixed;border-radius:50%;filter:blur(70px);opacity:0.55;z-index:0;"
            + "animation:float 12s ease-in-out infinite alternate}"
            + ".o1{width:260px;height:260px;background:radial-gradient(circle,#38BDF8,#2563EB);top:-70px;left:-60px}"
            + ".o2{width:280px;height:280px;background:radial-gradient(circle,#A855F7,#4F46E5);bottom:-80px;right:-70px;animation-delay:-4s}"
            + ".o3{width:190px;height:190px;background:radial-gradient(circle,#2DD4BF,#0EA5E9);top:42%;left:55%;opacity:0.32;animation-delay:-8s}"
            + "@keyframes float{0%{transform:translate(0,0) scale(1)}100%{transform:translate(18px,-22px) scale(1.08)}}"
            + ".glass{position:relative;z-index:1;width:100%;max-width:440px;padding:26px 20px 22px;"
            + "border-radius:30px;background:linear-gradient(155deg,rgba(255,255,255,0.16),rgba(255,255,255,0.04));"
            + "backdrop-filter:blur(28px) saturate(180%);-webkit-backdrop-filter:blur(28px) saturate(180%);"
            + "border:1px solid rgba(255,255,255,0.24);"
            + "box-shadow:0 24px 54px rgba(0,0,0,0.52),inset 0 1px 0 rgba(255,255,255,0.35)}"
            + ".brand{display:flex;flex-direction:column;align-items:center;text-align:center;margin-bottom:20px}"
            + ".logo{width:54px;height:54px;border-radius:18px;display:flex;align-items:center;justify-content:center;"
            + "font-size:26px;margin-bottom:12px;"
            + "background:linear-gradient(145deg,rgba(255,255,255,0.26),rgba(56,189,248,0.18));"
            + "border:1px solid rgba(255,255,255,0.35);box-shadow:inset 0 1px 1px rgba(255,255,255,0.5)}"
            + "h1{font-size:23px;font-weight:700;letter-spacing:-0.3px;"
            + "background:linear-gradient(180deg,#FFFFFF,#CBD5E1);-webkit-background-clip:text;-webkit-text-fill-color:transparent}"
            + ".pill{margin-top:8px;display:inline-flex;align-items:center;gap:6px;padding:5px 12px;border-radius:999px;"
            + "font-size:12px;color:#E2E8F0;background:rgba(255,255,255,0.09);border:1px solid rgba(255,255,255,0.16)}"
            + ".dot{width:7px;height:7px;border-radius:50%;background:__DOT_COLOR__;box-shadow:0 0 8px __DOT_COLOR__}"
            + ".search{display:flex;align-items:center;gap:8px;padding:6px 6px 6px 16px;border-radius:20px;"
            + "background:rgba(10,14,26,0.48);border:1px solid rgba(255,255,255,0.2);"
            + "box-shadow:inset 0 2px 6px rgba(0,0,0,0.35)}"
            + ".search input{flex:1;min-width:0;border:none;outline:none;background:transparent;color:#FFF;font-size:15px;padding:8px 0}"
            + ".search input::placeholder{color:rgba(226,232,240,0.55)}"
            + ".search button{border:none;border-radius:15px;padding:10px 16px;font-size:14px;font-weight:600;color:#FFF;"
            + "background:linear-gradient(135deg,rgba(56,189,248,0.85),rgba(129,140,248,0.85));"
            + "border:1px solid rgba(255,255,255,0.32);cursor:pointer}"
            + ".search button:active{transform:scale(0.96)}"
            + ".grid{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;margin-top:18px}"
            + ".tile{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px;"
            + "padding:12px 4px;border-radius:18px;text-decoration:none;color:#E2E8F0;font-size:11px;"
            + "background:linear-gradient(160deg,rgba(255,255,255,0.13),rgba(255,255,255,0.04));"
            + "border:1px solid rgba(255,255,255,0.16);box-shadow:inset 0 1px 0 rgba(255,255,255,0.2)}"
            + ".tile:active{transform:scale(0.95);background:rgba(255,255,255,0.2)}"
            + ".ico{font-size:19px}"
            + ".foot{margin-top:16px;display:flex;justify-content:space-between;align-items:center;"
            + "font-size:12px;color:rgba(226,232,240,0.68);padding:0 4px}"
            + ".cfg{color:#7DD3FC;text-decoration:none;font-weight:500}"
            + "</style></head><body>"
            + "<div class='orb o1'></div><div class='orb o2'></div><div class='orb o3'></div>"
            + "<div class='glass'>"
            + "<div class='brand'>"
            + "<div class='logo'>🦀</div>"
            + "<h1>RustBrowser</h1>"
            + "<div class='pill'><span class='dot'></span>__STATUS__ · Поиск: __ENGINE__</div>"
            + "</div>"
            + "<form class='search' onsubmit='go(event)'>"
            + "<input id='q' type='text' placeholder='Поиск или адрес сайта' autocomplete='off'>"
            + "<button type='submit'>Найти</button>"
            + "</form>"
            + "<div class='grid'>"
            + "<a class='tile' href='#' onclick=\"openUrl('https://ru.wikipedia.org');return false\"><span class='ico'>📚</span>Wiki</a>"
            + "<a class='tile' href='#' onclick=\"openUrl('https://github.com');return false\"><span class='ico'>💻</span>GitHub</a>"
            + "<a class='tile' href='#' onclick=\"openUrl('https://habr.com');return false\"><span class='ico'>⚡</span>Habr</a>"
            + "<a class='tile' href='#' onclick=\"openUrl('https://adblock-tester.com');return false\"><span class='ico'>🛡</span>Тест</a>"
            + "</div>"
            + "<div class='foot'>"
            + "<span>Заблокировано всего: __TOTAL__</span>"
            + "<a class='cfg' href='#' onclick='openCfg();return false'>Настройки ⚙</a>"
            + "</div>"
            + "</div>"
            + "<script>"
            + "function go(e){e.preventDefault();var v=document.getElementById('q').value.trim();"
            + "if(v&&window.RustAdblock){window.RustAdblock.openFromHome(v);}}"
            + "function openUrl(u){if(window.RustAdblock){window.RustAdblock.openFromHome(u);}}"
            + "function openCfg(){if(window.RustAdblock){window.RustAdblock.openSettings();}}"
            + "</script></body></html>";

    private SharedPreferences prefs;
    private String defaultUserAgent = "";

    private LinearLayout mainContainer;
    private FrameLayout settingsOverlay;
    private WebView webView;
    private EditText urlBar;
    private ProgressBar progressBar;
    private Button shieldBtn;
    private Button backBtn;
    private Button fwdBtn;

    private TextView settingsTotalBlockedText;
    private Switch settingsAdblockSwitch;
    private LinearLayout engineRow;

    private volatile boolean adblockEnabled = true;
    private volatile String currentPageUrl = HOME_URL;
    private String searchEngineId = "google";
    private boolean desktopMode = false;
    private boolean jsEnabled = true;
    private boolean blockThirdPartyCookies = true;

    private final AtomicInteger blockedCount = new AtomicInteger(0);
    private final AtomicInteger totalBlockedAllTime = new AtomicInteger(0);

    private class RustBridge {
        @JavascriptInterface
        public String getCosmeticCss(String pageUrl, String classesCsv, String idsCsv) {
            if (!adblockEnabled || isHomeUrl(pageUrl)) {
                return "";
            }
            return RustCore.getCosmeticCss(
                    pageUrl != null ? pageUrl : "",
                    classesCsv != null ? classesCsv : "",
                    idsCsv != null ? idsCsv : ""
            );
        }

        @JavascriptInterface
        public void openFromHome(String input) {
            if (!isHomeUrl(currentPageUrl)) {
                return;
            }
            runOnUiThread(() -> loadInput(input));
        }

        @JavascriptInterface
        public void openSettings() {
            if (!isHomeUrl(currentPageUrl)) {
                return;
            }
            runOnUiThread(() -> setSettingsVisible(true));
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        adblockEnabled = prefs.getBoolean(KEY_ADBLOCK, true);
        searchEngineId = prefs.getString(KEY_ENGINE, "google");
        desktopMode = prefs.getBoolean(KEY_DESKTOP, false);
        jsEnabled = prefs.getBoolean(KEY_JS, true);
        blockThirdPartyCookies = prefs.getBoolean(KEY_BLOCK_3P_COOKIES, true);
        totalBlockedAllTime.set(prefs.getInt(KEY_TOTAL_BLOCKED, 0));

        getWindow().setStatusBarColor(Color.parseColor("#070A12"));
        getWindow().setNavigationBarColor(Color.parseColor("#070A12"));

        new Thread(RustCore::initAdblock).start();

        FrameLayout rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(Color.parseColor("#070A12"));

        mainContainer = new LinearLayout(this);
        mainContainer.setOrientation(LinearLayout.VERTICAL);
        mainContainer.setBackgroundColor(Color.parseColor("#070A12"));

        LinearLayout topGlassBar = new LinearLayout(this);
        topGlassBar.setOrientation(LinearLayout.HORIZONTAL);
        topGlassBar.setGravity(Gravity.CENTER_VERTICAL);
        topGlassBar.setBackground(createGlassDrawable(24, 0xCC1A2236, 0xB80E1424, 0x3DFFFFFF));
        topGlassBar.setElevation(dp(8));
        topGlassBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        LinearLayout.LayoutParams topBarParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        topBarParams.setMargins(dp(10), dp(8), dp(10), dp(6));
        topGlassBar.setLayoutParams(topBarParams);

        urlBar = new EditText(this);
        urlBar.setHint("Поиск или адрес");
        urlBar.setTextColor(Color.WHITE);
        urlBar.setHintTextColor(Color.parseColor("#94A3B8"));
        urlBar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        urlBar.setSingleLine(true);
        urlBar.setSelectAllOnFocus(true);
        urlBar.setEllipsize(TextUtils.TruncateAt.END);
        urlBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBar.setBackground(createGlassDrawable(18, 0x66060A14, 0x7A090F1E, 0x26FFFFFF));
        urlBar.setPadding(dp(14), dp(9), dp(14), dp(9));
        LinearLayout.LayoutParams urlParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        urlParams.setMargins(dp(2), 0, dp(6), 0);
        urlBar.setLayoutParams(urlParams);

        Button reloadBtn = createGlassIconButton("↻", 18);

        topGlassBar.addView(urlBar);
        topGlassBar.addView(reloadBtn);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#38BDF8")));
        progressBar.setProgressBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
        LinearLayout.LayoutParams progParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(3));
        progParams.setMargins(dp(18), 0, dp(18), dp(4));
        progressBar.setLayoutParams(progParams);
        progressBar.setVisibility(View.INVISIBLE);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#070A12"));
        webView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        WebSettings settings = webView.getSettings();
        defaultUserAgent = settings.getUserAgentString();
        settings.setDomStorageEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        applyWebSettings();

        webView.addJavascriptInterface(new RustBridge(), "RustAdblock");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (isHomeUrl(url)) {
                    loadHomePage();
                    return true;
                }
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    return false;
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                currentPageUrl = url != null ? url : "";
                blockedCount.set(0);
                updateShieldButton(0);
                updateNavState();
                if (isHomeUrl(currentPageUrl)) {
                    urlBar.setText("");
                } else {
                    urlBar.setText(currentPageUrl);
                }
            }

            @Override
            public void onPageCommitVisible(WebView view, String url) {
                if (adblockEnabled && !isHomeUrl(url)) {
                    view.evaluateJavascript(COSMETIC_JS, null);
                }
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String reqUrl = request.getUrl().toString();
                if (!adblockEnabled || request.isForMainFrame() || isHomeUrl(reqUrl)) {
                    return super.shouldInterceptRequest(view, request);
                }

                Map<String, String> headers = request.getRequestHeaders();
                String referer = getHeaderIgnoreCase(headers, "Referer");
                String sourceUrl = !referer.isEmpty() ? referer : currentPageUrl;
                String accept = getHeaderIgnoreCase(headers, "Accept");
                String secFetchDest = getHeaderIgnoreCase(headers, "Sec-Fetch-Dest");

                if (RustCore.isBlockedRequest(reqUrl, sourceUrl, accept, secFetchDest)) {
                    int pageTotal = blockedCount.incrementAndGet();
                    totalBlockedAllTime.incrementAndGet();
                    runOnUiThread(() -> updateShieldButton(pageTotal));
                    return new WebResourceResponse(null, null, null);
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                currentPageUrl = url != null ? url : "";
                if (isHomeUrl(currentPageUrl)) {
                    urlBar.setText("");
                } else {
                    urlBar.setText(currentPageUrl);
                }
                updateNavState();
                if (adblockEnabled && !isHomeUrl(currentPageUrl)) {
                    view.evaluateJavascript(COSMETIC_JS, null);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChan
