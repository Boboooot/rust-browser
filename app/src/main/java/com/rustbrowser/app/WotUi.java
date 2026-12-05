package com.rustbrowser.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.List;

public class WotUi {
    public interface Callback {
        void onClose();
        void onSwitchTab(int index);
        void onCloseTab(int index);
        void onNewTab();
        void onOpenUrl(String url);
        void onSettingsChanged(boolean reloadCurrent);
        void onAdblockChanged(boolean enabled);
        void onClearAll();
        void onClearHistory();
        void onClearDownloads();
        void onOpenSystemDownloads();
    }

    private interface BoolCb { void on(boolean v); }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable glass(Context c, int r, int c1, int c2, int st) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{c1, c2});
        d.setCornerRadius(dp(c, r));
        d.setStroke(dp(c, 1), st);
        return d;
    }

    public static Button iconBtn(Context c, String t, int sp) {
        Button b = new Button(c);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); b.setAllCaps(false);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        b.setBackground(glass(c, 16, 0x28FFFFFF, 0x12FFFFFF, 0x33FFFFFF));
        return b;
    }

    public static Button dockBtn(Context c, String t, int sp) {
        Button b = new Button(c);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); b.setAllCaps(false);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setBackgroundColor(0); b.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
        b.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return b;
    }

    public static View buildTabsCard(Context c, List<WotWebView> tabs, int activeIdx, Callback cb) {
        ScrollView sc = makeScroll(c);
        LinearLayout card = makeCard(c);
        card.addView(makeHeader(c, "Вкладки (" + tabs.size() + ")", cb));

        for (int i = 0; i < tabs.size(); i++) {
            final int idx = i;
            WotWebView tab = tabs.get(i);
            boolean active = (i == activeIdx);
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(active
                    ? glass(c, 18, 0x5538BDF8, 0x336366F1, 0x80FFFFFF)
                    : glass(c, 18, 0x1FFFFFFF, 0x0FFFFFFF, 0x24FFFFFF));
            row.setPadding(dp(c, 14), dp(c, 10), dp(c, 10), dp(c, 10));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.setMargins(0, dp(c, 8), 0, 0);
            row.setLayoutParams(rp);

            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            TextView t1 = makeLine(c, tab.pageTitle, 14, Color.WHITE);
            TextView t2 = makeLine(c, WotStore.isHome(tab.currentUrl) ? "Главный экран WOT" : tab.currentUrl, 11, 0xFF94A3B8);
            tx.addView(t1); tx.addView(t2);
            row.setOnClickListener(v -> cb.onSwitchTab(idx));

            Button close = iconBtn(c, "✕", 13);
            close.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
            close.setOnClickListener(v -> cb.onCloseTab(idx));
            row.addView(tx); row.addView(close);
            card.addView(row);
        }

        Button addBtn = new Button(c);
        addBtn.setText("+ Новая вкладка"); addBtn.setAllCaps(false);
        addBtn.setTextColor(Color.WHITE); addBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        addBtn.setBackground(glass(c, 18, 0xCC38BDF8, 0xCC6366F1, 0x80FFFFFF));
        addBtn.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.setMargins(0, dp(c, 14), 0, 0);
        addBtn.setLayoutParams(ap);
        addBtn.setOnClickListener(v -> cb.onNewTab());
        card.addView(addBtn);

        sc.addView(card);
        return sc;
    }

    public static View buildMenuCard(Context c, WotStore store, int initialTab, Callback cb) {
        ScrollView sc = makeScroll(c);
        LinearLayout card = makeCard(c);
        card.addView(makeHeader(c, "Меню WOT", cb));

        LinearLayout nav = new LinearLayout(c);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.setMargins(0, dp(c, 12), 0, dp(c, 8));
        nav.setLayoutParams(np);

        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);

        final Button[] segBtns = new Button[3];
        String[] labels = {"Настройки", "История", "Загрузки"};
        for (int i = 0; i < 3; i++) {
            final int sec = i;
            Button b = new Button(c);
            b.setText(labels[i]); b.setAllCaps(false);
            b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            b.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 8));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i < 2) bp.setMargins(0, 0, dp(c, 6), 0);
            b.setLayoutParams(bp);
            b.setOnClickListener(v -> fillMenuSection(c, store, sec, segBtns, body, cb));
            segBtns[i] = b;
            nav.addView(b);
        }

        card.addView(nav);
        card.addView(body);
        fillMenuSection(c, store, initialTab, segBtns, body, cb);

        sc.addView(card);
        return sc;
    }

    private static void fillMenuSection(Context c, WotStore store, int sec, Button[] segBtns, LinearLayout body, Callback cb) {
        for (int i = 0; i < 3; i++) {
            boolean sel = (i == sec);
            segBtns[i].setTextColor(sel ? Color.WHITE : 0xFFCBD5E1);
            segBtns[i].setBackground(sel
                    ? glass(c, 14, 0xCC38BDF8, 0xCC6366F1, 0x80FFFFFF)
                    : glass(c, 14, 0x22FFFFFF, 0x10FFFFFF, 0x26FFFFFF));
        }
        body.removeAllViews();
        if (sec == 0) buildSettingsBody(c, store, body, cb);
        else if (sec == 1) buildItemsBody(c, store.getHistory(), "История пуста", "Очистить историю", false, cb, body);
        else buildItemsBody(c, store.getDownloads(), "Загрузок пока нет", "Очистить список", true, cb, body);
    }

    private static void buildSettingsBody(Context c, WotStore store, LinearLayout body, Callback cb) {
        body.addView(secLabel(c, "ПОИСКОВАЯ СИСТЕМА"));
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout er = new LinearLayout(c);
        hs.addView(er);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.setMargins(0, dp(c, 6), 0, dp(c, 6));
        hs.setLayoutParams(hp);
        body.addView(hs);
        rebuildEnginePills(c, store, er, cb);

        body.addView(secLabel(c, "МАСШТАБ СТРАНИЦЫ"));
        LinearLayout zRow = new LinearLayout(c);
        zRow.setGravity(Gravity.CENTER_VERTICAL);
        zRow.setBackground(glass(c, 18, 0x1FFFFFFF, 0x0FFFFFFF, 0x24FFFFFF));
        zRow.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        LinearLayout.LayoutParams zp = new LinearLayout.LayoutParams(-1, -2);
        zp.setMargins(0, dp(c, 6), 0, dp(c, 6));
        zRow.setLayoutParams(zp);

        TextView zVal = new TextView(c);
        zVal.setText(store.zoom + "%"); zVal.setTextColor(Color.WHITE);
        zVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15); zVal.setGravity(Gravity.CENTER);
        zVal.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        Button minus = iconBtn(c, "−", 16);
        Button reset = iconBtn(c, "100%", 12);
        Button plus = iconBtn(c, "+", 16);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-2, -2);
        mp.setMargins(dp(c, 6), 0, dp(c, 6), 0);
        reset.setLayoutParams(mp);

        minus.setOnClickListener(v -> { store.setZoom(store.zoom - 10); zVal.setText(store.zoom + "%"); cb.onSettingsChanged(false); });
        reset.setOnClickListener(v -> { store.setZoom(100); zVal.setText("100%"); cb.onSettingsChanged(false); });
        plus.setOnClickListener(v -> { store.setZoom(store.zoom + 10); zVal.setText(store.zoom + "%"); cb.onSettingsChanged(false); });
        zRow.addView(minus); zRow.addView(zVal); zRow.addView(reset); zRow.addView(plus);
        body.addView(zRow);

        body.addView(secLabel(c, "ЗАЩИТА И ВОСПРОИЗВЕДЕНИЕ"));
        addSwitch(c, body, "Защита от рекламы и слежки", "uBlock + YouTube AdSkip", store.adblock, v -> cb.onAdblockChanged(v));
        addSwitch(c, body, "Фоновый режим YouTube", "Не ставить видео на паузу", store.bgPlay, v -> { store.bgPlay = v; store.save(); cb.onSettingsChanged(false); });
        addSwitch(c, body, "Версия для ПК", "Открывать сайты как на ПК", store.desktop, v -> { store.desktop = v; store.save(); cb.onSettingsChanged(true); });
        addSwitch(c, body, "JavaScript", "Нужен для работы сайтов", store.jsOn, v -> { store.jsOn = v; store.save(); cb.onSettingsChanged(true); });
        addSwitch(c, body, "Блокировать сторонние cookie", "Защита от отслеживания", store.block3p, v -> { store.block3p = v; store.save(); cb.onSettingsChanged(false); });

        TextView stat = new TextView(c);
        stat.setText("Заблокировано всего: " + store.totalBlocked.get());
        stat.setTextColor(0xFF94A3B8); stat.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(dp(c, 4), dp(c, 12), dp(c, 4), dp(c, 10));
        stat.setLayoutParams(sp);
        body.addView(stat);

        Button clr = makeDangerBtn(c, "Очистить кэш, куки и историю");
        clr.setOnClickListener(v -> cb.onClearAll());
        body.addView(clr);
    }

    private static void rebuildEnginePills(Context c, WotStore store, LinearLayout row, Callback cb) {
        row.removeAllViews();
        for (String[] e : WotStore.ENGINES) {
            boolean sel = e[0].equals(store.engineId);
            Button p = new Button(c);
            p.setText(e[1]); p.setAllCaps(false); p.setMinWidth(0); p.setMinimumWidth(0); p.setMinHeight(0); p.setMinimumHeight(0);
            p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12); p.setTextColor(sel ? Color.WHITE : 0xFFCBD5E1);
            p.setPadding(dp(c, 12), dp(c, 7), dp(c, 12), dp(c, 7));
            p.setBackground(sel ? glass(c, 14, 0xCC38BDF8, 0xCC6366F1, 0x80FFFFFF) : glass(c, 14, 0x26FFFFFF, 0x12FFFFFF, 0x30FFFFFF));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 0, dp(c, 7), 0);
            p.setLayoutParams(lp);
            p.setOnClickListener(v -> { store.engineId = e[0]; store.save(); rebuildEnginePills(c, store, row, cb); cb.onSettingsChanged(false); });
            row.addView(p);
        }
    }

    private static void buildItemsBody(Context c, List<WotStore.Item> items, String emptyMsg,
                                       String clearText, boolean isDownloads, Callback cb, LinearLayout body) {
        if (isDownloads) {
            Button openSys = new Button(c);
            openSys.setText("Открыть папку Загрузки"); openSys.setAllCaps(false);
            openSys.setTextColor(Color.WHITE); openSys.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            openSys.setBackground(glass(c, 16, 0xCC38BDF8, 0xCC6366F1, 0x80FFFFFF));
            openSys.setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10));
            LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-1, -2);
            op.setMargins(0, dp(c, 6), 0, dp(c, 8));
            openSys.setLayoutParams(op);
            openSys.setOnClickListener(v -> cb.onOpenSystemDownloads());
            body.addView(openSys);
        }
        if (items.isEmpty()) {
            TextView tv = new TextView(c);
            tv.setText(emptyMsg); tv.setTextColor(0xFF94A3B8); tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, dp(c, 22), 0, dp(c, 22));
            body.addView(tv);
            return;
        }
        for (WotStore.Item item : items) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(glass(c, 16, 0x1FFFFFFF, 0x0FFFFFFF, 0x24FFFFFF));
            row.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.setMargins(0, dp(c, 6), 0, 0);
            row.setLayoutParams(rp);
            row.addView(makeLine(c, item.title, 13, Color.WHITE));
            row.addView(makeLine(c, item.url, 11, 0xFF94A3B8));
            row.setOnClickListener(v -> { if (isDownloads) cb.onOpenSystemDownloads(); else cb.onOpenUrl(item.url); });
            body.addView(row);
        }
        Button clr = makeDangerBtn(c, clearText);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.setMargins(0, dp(c, 12), 0, 0);
        clr.setLayoutParams(cp);
        clr.setOnClickListener(v -> { if (isDownloads) cb.onClearDownloads(); else cb.onClearHistory(); });
        body.addView(clr);
    }

    private static ScrollView makeScroll(Context c) {
        ScrollView sc = new ScrollView(c);
        sc.setVerticalScrollBarEnabled(false);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        sp.setMargins(dp(c, 14), dp(c, 24), dp(c, 14), dp(c, 24));
        sc.setLayoutParams(sp);
        return sc;
    }

    private static LinearLayout makeCard(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(c, 28, 0xEA1B243B, 0xEB0E1426, 0x4DFFFFFF));
        card.setElevation(dp(c, 16));
        card.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 18));
        card.setClickable(true);
        return card;
    }

    private static LinearLayout makeHeader(Context c, String title, Callback cb) {
        LinearLayout h = new LinearLayout(c);
        h.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = new TextView(c);
        tv.setText(title); tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19); tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        Button x = iconBtn(c, "✕", 15);
        x.setOnClickListener(v -> cb.onClose());
        h.addView(tv); h.addView(x);
        return h;
    }

    private static void addSwitch(Context c, LinearLayout p, String t, String sub, boolean init, BoolCb cb) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(glass(c, 18, 0x1FFFFFFF, 0x0FFFFFFF, 0x24FFFFFF));
        row.setPadding(dp(c, 13), dp(c, 9), dp(c, 10), dp(c, 9));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.setMargins(0, dp(c, 7), 0, 0);
        row.setLayoutParams(rp);
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        tx.addView(makeLine(c, t, 13, Color.WHITE));
        tx.addView(makeLine(c, sub, 11, 0xFF94A3B8));
        Switch sw = new Switch(c);
        sw.setChecked(init);
        sw.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        sw.setTrackTintList(ColorStateList.valueOf(0xFF38BDF8));
        sw.setOnCheckedChangeListener((b, v) -> cb.on(v));
        row.setOnClickListener(v -> sw.toggle());
        row.addView(tx); row.addView(sw); p.addView(row);
    }

    private static TextView secLabel(Context c, String s) {
        TextView tv = new TextView(c);
        tv.setText(s); tv.setTextColor(0xFF7DD3FC); tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD); tv.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(c, 4), dp(c, 12), dp(c, 4), dp(c, 2));
        tv.setLayoutParams(lp);
        return tv;
    }

    private static TextView makeLine(Context c, String text, int sp, int color) {
        TextView tv = new TextView(c);
        tv.setText(text); tv.setTextColor(color); tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setSingleLine(true); tv.setEllipsize(TextUtils.TruncateAt.END);
        return tv;
    }

    private static Button makeDangerBtn(Context c, String text) {
        Button b = new Button(c);
        b.setText(text); b.setAllCaps(false);
        b.setTextColor(0xFFFCA5A5); b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setBackground(glass(c, 16, 0x40EF4444, 0x26DC2626, 0x55FCA5A5));
        b.setPadding(dp(c, 14), dp(c, 11), dp(c, 14), dp(c, 11));
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return b;
    }
                                                                                      }
                                       
