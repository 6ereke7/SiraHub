package com.sirahub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DeviceLabelTest {

    private static final String CHROME_WINDOWS = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
            + " (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final String EDGE_WINDOWS = CHROME_WINDOWS + " Edg/131.0.0.0";
    private static final String FIREFOX_LINUX = "Mozilla/5.0 (X11; Linux x86_64; rv:133.0) Gecko/20100101 Firefox/133.0";
    private static final String SAFARI_IPHONE = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X)"
            + " AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1";
    private static final String CHROME_ANDROID = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36"
            + " (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    @Test
    void browsers() {
        assertEquals("Chrome", DeviceLabel.browser(CHROME_WINDOWS));
        assertEquals("Edge", DeviceLabel.browser(EDGE_WINDOWS));
        assertEquals("Firefox", DeviceLabel.browser(FIREFOX_LINUX));
        assertEquals("Safari", DeviceLabel.browser(SAFARI_IPHONE));
        assertEquals("Browser", DeviceLabel.browser(null));
        assertEquals("Browser", DeviceLabel.browser("curl/8.0"));
    }

    @Test
    void systems() {
        assertEquals("Windows", DeviceLabel.system(CHROME_WINDOWS));
        assertEquals("Linux", DeviceLabel.system(FIREFOX_LINUX));
        assertEquals("iOS", DeviceLabel.system(SAFARI_IPHONE));
        assertEquals("Android", DeviceLabel.system(CHROME_ANDROID));
        assertEquals("", DeviceLabel.system(null));
    }
}
