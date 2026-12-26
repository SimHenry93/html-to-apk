package com.example.htmltoapk;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.ValueCallback;
import android.webkit.ConsoleMessage;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;

public class MainActivity extends Activity {

    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;

    private static final int FILE_REQUEST = 1001;

    private static final String HOST =
        "appassets.androidplatform.net";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);

        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);

        settings.setMixedContentMode(
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        );

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public WebResourceResponse shouldInterceptRequest(
                WebView view,
                WebResourceRequest request
            ) {
                Uri uri = request.getUrl();

                if (!"https".equals(uri.getScheme())
                    || !HOST.equals(uri.getHost())) {
                    return null;
                }

                String path = uri.getPath();

                if (path == null || !path.startsWith("/assets/")) {
                    return null;
                }

                String assetPath = path.substring(8);

                if (assetPath.contains("..")) {
                    return null;
                }

                try {
                    InputStream stream =
                        getAssets().open(assetPath);

                    String mime = getMimeType(assetPath);

                    return new WebResourceResponse(
                        mime,
                        mime.startsWith("text/") ? "UTF-8" : null,
                        stream
                    );

                } catch (Exception e) {
                    android.util.Log.e(
                        "HTML_TO_APK",
                        "Asset load failed",
                        e
                    );

                    return null;
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                WebResourceRequest request
            ) {
                Uri uri = request.getUrl();

                if ("https".equals(uri.getScheme())
                    && HOST.equals(uri.getHost())) {
                    return false;
                }

                if (request.isForMainFrame()) {
                    if ("https".equals(uri.getScheme())
                        || "http".equals(uri.getScheme())) {
                        try {
                            startActivity(
                                new Intent(Intent.ACTION_VIEW, uri)
                            );
                        } catch (Exception ignored) {
                        }
                    }

                    return true;
                }

                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params
            ) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }

                fileCallback = callback;

                try {
                    Intent intent = params.createIntent();
                    startActivityForResult(intent, FILE_REQUEST);
                    return true;

                } catch (Exception e) {
                    fileCallback.onReceiveValue(null);
                    fileCallback = null;
                    return false;
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                android.util.Log.d(
                    "HTML_TO_APK_JS",
                    message.message()
                );

                return true;
            }
        });

        webView.loadUrl(
            "https://" + HOST + "/assets/index.html"
        );
    }

    private String getMimeType(String path) {
        String p = path.toLowerCase(Locale.ROOT);

        if (p.endsWith(".html") || p.endsWith(".htm"))
            return "text/html";

        if (p.endsWith(".js") || p.endsWith(".mjs"))
            return "application/javascript";

        if (p.endsWith(".css"))
            return "text/css";

        if (p.endsWith(".json"))
            return "application/json";

        if (p.endsWith(".png"))
            return "image/png";

        if (p.endsWith(".jpg") || p.endsWith(".jpeg"))
            return "image/jpeg";

        if (p.endsWith(".webp"))
            return "image/webp";

        if (p.endsWith(".svg"))
            return "image/svg+xml";

        if (p.endsWith(".gif"))
            return "image/gif";

        if (p.endsWith(".woff2"))
            return "font/woff2";

        if (p.endsWith(".zip"))
            return "application/zip";

        return "application/octet-stream";
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        );

        if (requestCode == FILE_REQUEST
            && fileCallback != null) {

            Uri[] result = null;

            try {
                result = WebChromeClient.FileChooserParams
                    .parseResult(resultCode, data);
            } catch (Exception ignored) {
            }

            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (fileCallback != null) {
            fileCallback.onReceiveValue(null);
            fileCallback = null;
        }

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
