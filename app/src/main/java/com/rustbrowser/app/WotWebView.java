package com.rustbrowser.app;

import android.content.Context;
import android.view.View;
import android.webkit.WebView;
import java.util.concurrent.atomic.AtomicInteger;

public class WotWebView extends WebView {
    public volatile boolean allowBackground = true;
    public volatile String currentUrl = WotStore.HOME_URL;
    public volatile String pageTitle = "WOT";
    public final AtomicInteger pageBlocked = new AtomicInteger(0);

    public WotWebView(Context context) {
        super(context);
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        if (allowBackground && visibility != View.VISIBLE) {
            super.onWindowVisibilityChanged(View.VISIBLE);
        } else {
            super.onWindowVisibilityChanged(visibility);
        }
    }
}
