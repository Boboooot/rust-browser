package com.rustbrowser.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {
    private WebView webView;
    private EditText urlBar;
    private ProgressBar progressBar;
    private Button shieldBtn;

    private volatile boolean adblockEnabled = true;
    private volatile String currentPageUrl = "";
    private final AtomicInteger blockedCount = new AtomicInteger(0);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Загружаем списки фильтров в фоне, чтобы интерфейс открывался мгновенно
        new Thread(RustCore::initAdblock).start();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#16161A"));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setPadding(8, 8, 8, 8);
        topBar.setBackgroundColor(Color.parseColor("#1E1E24"));

        Button backBtn = createNavButton("←");
        Button fwdBtn = createNavButton("→");
        Button reloadBtn = createNavButton("↻");
        shieldBtn = createNavButton("🛡");
        updateShieldButton(0);

        urlBar = new EditText(this);
        urlBar.setHint("URL или запрос");
        urlBar.setTextColor(Color.WHITE);
        urlBar.setHintTextColor(Color.parseColor("#888894"));
        urlBar.setSingleLine(true);
        urlBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        urlBar.setBackgroundColor(Color.parseColor("#2B2B33"));
        urlBar.setPadding(20, 14, 20, 14);
        LinearLayout.LayoutParams urlParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        urlParams.setMargins(6, 0, 6, 0);
        urlBar.setLayoutParams(urlParams);

        topBar.addView(backBtn);
        topBar.addView(fwdBtn);
        topBar.addView(urlBar);
        topBar.addView(shieldBtn);
        topBar.addView(reloadBtn);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 6));
        progressBar.setVisibility(View.GONE);

        webView = new WebView(this);
        webView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                currentPageUrl = url != null ? url : "";
                blockedCount.set(0);
                updateShieldButton(0);
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (!adblockEnabled || request.isForMainFrame()) {
                    return super.shouldInterceptRequest(view, request);
                }

                String reqUrl = request.getUrl().toString();
                Map<String, String> headers = request.getRequestHeaders();
                String referer = headers != null ? headers.get("Referer") : null;
                String sourceUrl = (referer != null && !referer.isEmpty()) ? referer : currentPageUrl;
                String accept = (headers != null && headers.get("Accept") != null) ? headers.get("Accept") : "";

                if (RustCore.isBlockedRequest(reqUrl, sourceUrl, accept)) {
                    int total = blockedCount.incrementAndGet();
                    runOnUiThread(() -> updateShieldButton(total));
                    return new WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            new ByteArrayInputStream(new byte[0])
                    );
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                currentPageUrl = url != null ? url : "";
                urlBar.setText(currentPageUrl);
                if (adblockEnabled && !currentPageUrl.isEmpty()) {
                    injectCosmeticCss(currentPageUrl);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }
        });

        backBtn.setOnClickListener(v -> {
            if (webView.canGoBack()) webView.goBack();
        });
        fwdBtn.setOnClickListener(v -> {
            if (webView.canGoForward()) webView.goForward();
        });
        reloadBtn.setOnClickListener(v -> webView.reload());
        shieldBtn.setOnClickListener(v -> {
            adblockEnabled = !adblockEnabled;
            blockedCount.set(0);
            updateShieldButton(0);
            webView.reload();
        });

        urlBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                loadFromBar();
                return true;
            }
            return false;
        });

        root.addView(topBar);
        root.addView(progressBar);
        root.addView(webView);
        setContentView(root);

        webView.loadUrl(RustCore.normalizeUrl(""));
    }

    private void injectCosmeticCss(String url) {
        String css = RustCore.getCosmeticCss(url);
        if (css == null || css.isEmpty()) {
            return;
        }
        String js = "(function(){"
                + "var s=document.getElementById('rust-adblock-css');"
                + "if(!s){s=document.createElement('style');s.id='rust-adblock-css';"
                + "(document.head||document.documentElement).appendChild(s);}"
                + "s.textContent=" + JSONObject.quote(css) + ";"
                + "})();";
        webView.evaluateJavascript(js, null);
    }

    private void updateShieldButton(int count) {
        if (adblockEnabled) {
            shieldBtn.setText(count > 0 ? "🛡" + count : "🛡");
            shieldBtn.setTextColor(Color.parseColor("#4ADE80"));
        } else {
            shieldBtn.setText("🛡");
            shieldBtn.setTextColor(Color.parseColor("#71717A"));
        }
    }

    private Button createNavButton(String label) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setTextColor(Color.WHITE);
        btn.setBackgroundColor(Color.TRANSPARENT);
        btn.setMinimumWidth(0);
        btn.setMinWidth(0);
        btn.setPadding(16, 8, 16, 8);
        return btn;
    }

    private void loadFromBar() {
        String cleanUrl = RustCore.normalizeUrl(urlBar.getText().toString());
        currentPageUrl = cleanUrl;
        webView.loadUrl(cleanUrl);
        urlBar.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(urlBar.getWindowToken(), 0);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
