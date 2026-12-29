package com.diamon.pic;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class WebViewProfileTest {
    @Rule public TemporaryFolder files = new TemporaryFolder();

    @Test
    public void overlappingProcessesUseDifferentProfilesAndReuseTheDefault() throws Exception {
        File dir = files.getRoot();
        try (WebViewProfile first = WebViewProfile.reserve(dir, "webview");
             WebViewProfile second = WebViewProfile.reserve(dir, "webview");
             WebViewProfile third = WebViewProfile.reserve(dir, "webview")) {
            assertEquals("webview", first.suffix);
            assertEquals("webview_1", second.suffix);
            assertEquals("webview_2", third.suffix);
            assertThrows(IOException.class, () -> WebViewProfile.reserve(dir, "webview"));
        }
        try (WebViewProfile restarted = WebViewProfile.reserve(dir, "webview")) {
            assertEquals("webview", restarted.suffix);
        }
    }
}
