package com.rustbrowser.app;

public class RustCore {
    static {
        System.loadLibrary("rust_browser");
    }

    public static native void initAdblock();
    public static native String normalizeUrl(String input);
    public static native boolean isBlockedRequest(String url, String sourceUrl, String acceptHeader, String secFetchDest);
    public static native String getCosmeticCss(String pageUrl, String classesCsv, String idsCsv);
}
