package com.rustbrowser.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class WotStore {
    public static final String HOME_URL = "https://wot.home/";
    public static final String TEST_URL = "https://adblocktesters.com/";
    public static final String UPDATE_URL =
            "https://github.com/Boboooot/rust-browser/releases/latest/download/WOT.apk";
    public static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    public static final String[][] ENGINES = {
            {"google", "Google", "https://www.google.com/search?q="},
            {"yandex", "Яндекс", "https://ya.ru/search/?text="},
            {"ddg", "DuckDuckGo", "https://duckduckgo.com/?q="},
            {"brave", "Brave", "https://search.brave.com/search?q="},
            {"startpage", "Startpage", "https://www.startpage.com/sp/search?query="}
    };

    public static class Item {
        public final String title;
        public final String url;

        public Item(String title, String url) {
            this.title = title;
            this.url = url;
        }
    }

    private final SharedPreferences prefs;
    public volatile boolean adblock;
    public volatile boolean bgPlay;
    public String engineId;
    public boolean desktop;
    public boolean jsOn;
    public boolean block3p;
    public int zoom;
    public final AtomicInteger totalBlocked = new AtomicInteger(0);

    public WotStore(Context ctx) {
        prefs = ctx.getSharedPreferences("wot_prefs", Context.MODE_PRIVATE);
        adblock = prefs.getBoolean("ab", true);
        bgPlay = prefs.getBoolean("bg", true);
        engineId = prefs.getString("eng", "google");
        desktop = prefs.getBoolean("desk", false);
        jsOn = prefs.getBoolean("js", true);
        block3p = prefs.getBoolean("b3p", true);
        zoom = prefs.getInt("zoom", 100);
        totalBlocked.set(prefs.getInt("tot", 0));
    }

    public void save() {
        prefs.edit()
                .putBoolean("ab", adblock)
                .putBoolean("bg", bgPlay)
                .putString("eng", engineId)
                .putBoolean("desk", desktop)
                .putBoolean("js", jsOn)
                .putBoolean("b3p", block3p)
                .putInt("zoom", zoom)
                .putInt("tot", totalBlocked.get())
                .apply();
    }

    public void setZoom(int value) {
        zoom = Math.max(50, Math.min(200, value));
        save();
    }

    public String engineName() {
        for (String[] e : ENGINES) if (e[0].equals(engineId)) return e[1];
        return "Google";
    }

    public String enginePrefix() {
        for (String[] e : ENGINES) if (e[0].equals(engineId)) return e[2];
        return ENGINES[0][2];
    }

    public static boolean isHome(String url) {
        return url != null && url.startsWith(HOME_URL);
    }

    public List<Item> getHistory() {
        return readList("hist");
    }

    public void addHistory(String title, String url) {
        if (url == null || url.isEmpty() || isHome(url) || url.startsWith("about:")) return;
        String cleanTitle = (title == null || title.trim().isEmpty()) ? url : title.trim();
        addItem("hist", cleanTitle, url, 100);
    }

    public void clearHistory() {
        prefs.edit().remove("hist").apply();
    }

    public List<Item> getDownloads() {
        return readList("dl");
    }

    public void addDownload(String fileName, String url) {
        if (url == null || url.isEmpty()) return;
        String cleanName = (fileName == null || fileName.trim().isEmpty()) ? "Файл" : fileName.trim();
        addItem("dl", cleanName, url, 50);
    }

    public void clearDownloads() {
        prefs.edit().remove("dl").apply();
    }

    private List<Item> readList(String key) {
        List<Item> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(key, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Item(o.optString("t"), o.optString("u")));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private void addItem(String key, String title, String url, int max) {
        List<Item> list = readList(key);
        if (!list.isEmpty() && list.get(0).url.equals(url)) return;
        list.add(0, new Item(title, url));
        JSONArray arr = new JSONArray();
        int limit = Math.min(list.size(), max);
        try {
            for (int i = 0; i < limit; i++) {
                JSONObject o = new JSONObject();
                o.put("t", list.get(i).title);
                o.put("u", list.get(i).url);
                arr.put(o);
            }
            prefs.edit().putString(key, arr.toString()).apply();
        } catch (Exception ignored) {}
    }
}
