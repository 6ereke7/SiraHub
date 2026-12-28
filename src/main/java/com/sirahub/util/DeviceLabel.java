package com.sirahub.util;

/**
 * A short name for a browser, read from its User-Agent header, for the list of
 * signed-in devices: for example "Chrome on Windows". Only a guess: browsers
 * can send anything, so the list also shows the time and the network address.
 */
public final class DeviceLabel {

    private DeviceLabel() {
    }

    /** The browser, for example "Edge"; "Browser" when it is not recognised. */
    public static String browser(String userAgent) {
        String ua = userAgent == null ? "" : userAgent;
        if (ua.contains("Edg/") || ua.contains("EdgA/") || ua.contains("EdgiOS/")) {
            return "Edge";
        }
        if (ua.contains("OPR/") || ua.contains("Opera")) {
            return "Opera";
        }
        if (ua.contains("SamsungBrowser/")) {
            return "Samsung Internet";
        }
        if (ua.contains("Firefox/") || ua.contains("FxiOS/")) {
            return "Firefox";
        }
        if (ua.contains("Chrome/") || ua.contains("CriOS/")) {
            return "Chrome";
        }
        if (ua.contains("Safari/") && ua.contains("Version/")) {
            return "Safari";
        }
        return "Browser";
    }

    /** The operating system, for example "Android"; "" when it is not recognised. */
    public static String system(String userAgent) {
        String ua = userAgent == null ? "" : userAgent;
        if (ua.contains("Android")) {
            return "Android";
        }
        if (ua.contains("iPhone") || ua.contains("iPad") || ua.contains("iPod")) {
            return "iOS";
        }
        if (ua.contains("Windows")) {
            return "Windows";
        }
        if (ua.contains("Mac OS X") || ua.contains("Macintosh")) {
            return "macOS";
        }
        if (ua.contains("CrOS")) {
            return "ChromeOS";
        }
        if (ua.contains("Linux")) {
            return "Linux";
        }
        return "";
    }
}
