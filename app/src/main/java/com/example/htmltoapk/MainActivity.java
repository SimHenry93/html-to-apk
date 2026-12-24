package com.example.htmltoapk;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {

    private static final int FILE_PICKER_REQUEST = 100;
    private static final int STORAGE_PERMISSION_REQUEST = 101;

    private static final String STORAGE_HOST =
        "nmbaxkxotnrionxhkeqr.supabase.co";

    private ValueCallback<Uri[]> filePathCallback;
    private WebView webView;

    private String pendingUrl;
    private String pendingName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);

        webView.setBackgroundColor(0xFF0D1018);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(true);

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request
            ) {

                Uri uri = request.getUrl();

                if (isApkDownload(uri)) {

                    startApkDownload(
                        uri.toString(),
                        uri.getQueryParameter("download")
                    );

                    return true;
                }

                return false;
            }
        });

        webView.setDownloadListener(
            (url, userAgent, disposition, mimeType, length) -> {

                Uri uri = Uri.parse(url);

                if (isApkDownload(uri)) {

                    startApkDownload(
                        url,
                        uri.getQueryParameter("download")
                    );

                } else {

                    Toast.makeText(
                        this,
                        "지원하지 않는 다운로드예요.",
                        Toast.LENGTH_LONG
                    ).show();
                }
            }
        );

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public boolean onShowFileChooser(
                    WebView view,
                    ValueCallback<Uri[]> callback,
                    FileChooserParams params
            ) {

                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }

                filePathCallback = callback;

                try {

                    Intent intent = params.createIntent();

                    startActivityForResult(
                        intent,
                        FILE_PICKER_REQUEST
                    );

                    return true;

                } catch (ActivityNotFoundException exception) {

                    filePathCallback.onReceiveValue(null);
                    filePathCallback = null;

                    return true;
                }
            }
        });

        setContentView(webView);

        webView.loadUrl(
            "file:///android_asset/index.html"
        );
    }

    private boolean isApkDownload(Uri uri) {

        return "https".equalsIgnoreCase(uri.getScheme())
            && STORAGE_HOST.equalsIgnoreCase(uri.getHost())
            && uri.getPath() != null
            && uri.getPath().startsWith("/storage/v1/object/")
            && uri.getQueryParameter("download") != null;
    }

    private void startApkDownload(
            String url,
            String name
    ) {

        if (
            Build.VERSION.SDK_INT <= 28 &&
            checkSelfPermission(
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            pendingUrl = url;
            pendingName = name;

            requestPermissions(
                new String[]{
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                },
                STORAGE_PERMISSION_REQUEST
            );

            return;
        }

        enqueueApk(url, name);
    }

    private void enqueueApk(
            String url,
            String name
    ) {

        try {

            String safeName;

            if (name == null || name.trim().isEmpty()) {

                safeName = "app.apk";

            } else {

                safeName = name.trim();

                StringBuilder cleaned = new StringBuilder();

                for (char character : safeName.toCharArray()) {

                    if (
                        "\\\\/:*?\"<>|".indexOf(character) >= 0 ||
                        Character.isISOControl(character)
                    ) {

                        cleaned.append('_');

                    } else {

                        cleaned.append(character);
                    }
                }

                safeName = cleaned.toString();
            }

            if (
                !safeName.toLowerCase(Locale.ROOT).endsWith(".apk")
            ) {

                safeName += ".apk";
            }

            DownloadManager.Request request =
                new DownloadManager.Request(
                    Uri.parse(url)
                );

            request.setTitle(safeName);

            request.setMimeType(
                "application/vnd.android.package-archive"
            );

            request.setNotificationVisibility(
                DownloadManager.Request
                    .VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );

            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                safeName
            );

            DownloadManager manager =
                (DownloadManager) getSystemService(
                    Context.DOWNLOAD_SERVICE
                );

            if (manager == null) {
                throw new IllegalStateException();
            }

            manager.enqueue(request);

            Toast.makeText(
                this,
                "APK 다운로드를 시작했어요.",
                Toast.LENGTH_SHORT
            ).show();

        } catch (Exception exception) {

            Toast.makeText(
                this,
                "다운로드를 시작하지 못했어요.",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] results
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            results
        );

        if (
            requestCode == STORAGE_PERMISSION_REQUEST
        ) {

            if (
                results.length > 0 &&
                results[0] == PackageManager.PERMISSION_GRANTED &&
                pendingUrl != null
            ) {

                enqueueApk(
                    pendingUrl,
                    pendingName
                );

            } else {

                Toast.makeText(
                    this,
                    "저장 권한이 필요해요.",
                    Toast.LENGTH_LONG
                ).show();
            }

            pendingUrl = null;
            pendingName = null;
        }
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

        if (
            requestCode == FILE_PICKER_REQUEST &&
            filePathCallback != null
        ) {

            Uri[] results =
                WebChromeClient.FileChooserParams.parseResult(
                    resultCode,
                    data
                );

            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    @Override
    public void onBackPressed() {

        if (
            webView != null &&
            webView.canGoBack()
        ) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }
}
