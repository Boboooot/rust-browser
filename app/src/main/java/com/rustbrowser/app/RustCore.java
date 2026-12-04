package com.rustbrowser.app;

public class RustCore {
    static {
        System.loadLibrary("rust_browser");
    }

    public static native String normalizeUrl(String input);
    public static native boolean isBlockedUrl(String url);
}
