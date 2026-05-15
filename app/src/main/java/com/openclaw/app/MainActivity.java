package com.openclaw.app;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.ClientCertRequest;
import android.webkit.HttpAuthHandler;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebViewAssetLoader;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;
    private TextView statusText;
    private View statusBar;
    private View offlineOverlay;
    private TextView offlineMessage;
    private SharedPreferences prefs;

    private static final String PREFS_NAME = "openclaw_config";
    private static final String KEY_SERVER_URL = "server_url";
    private static final String KEY_PASSWORD = "password";

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        statusText = findViewById(R.id.statusText);
        statusBar = findViewById(R.id.statusBar);
        offlineOverlay = findViewById(R.id.offlineOverlay);
        offlineMessage = findViewById(R.id.offlineMessage);

        setupWebView();

        String serverUrl = prefs.getString(KEY_SERVER_URL, null);
        String password = prefs.getString(KEY_PASSWORD, null);

        if (serverUrl != null && password != null) {
            connectToServer(serverUrl, password);
        } else {
            showSettings();
        }

        findViewById(R.id.btnSettings).setOnClickListener(v -> showSettings());
        findViewById(R.id.btnReload).setOnClickListener(v -> reloadWebView());
        findViewById(R.id.btnRetry).setOnClickListener(v -> retryConnection());
        findViewById(R.id.btnSettingsFromOverlay).setOnClickListener(v -> showSettings());
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowContentAccess(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowFileAccessFromFileURLs(false);
        webView.getSettings().setAllowUniversalAccessFromFileURLs(false);
        webView.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        webView.getSettings().setUserAgentString(
                webView.getSettings().getUserAgentString() + " HaimiOpenClaw/1.0"
        );
        webView.getSettings().setCacheMode(android.webkit.WebSettings.LOAD_DEFAULT);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setSupportZoom(true);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.getSettings().setDisplayZoomControls(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                showStatus("正在加载…", false, false);
                progressBar.setVisibility(View.VISIBLE);
                offlineOverlay.setVisibility(View.GONE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                showStatus("已连接", true, false);
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                // Allow self-signed certs for LAN usage
                handler.proceed();
            }

            @Override
            public void onReceivedHttpAuthRequest(WebView view, HttpAuthHandler handler, String host, String realm) {
                // Not used, we use token-based auth
                super.onReceivedHttpAuthRequest(view, handler, host, realm);
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                progressBar.setVisibility(View.GONE);
                if (!failingUrl.equals(view.getUrl())) {
                    showOffline("加载失败: " + description);
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                // Force all navigation to stay in the WebView
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                super.onReceivedTitle(view, title);
            }
        });
    }

    private void connectToServer(String serverUrl, String password) {
        // Clean up the URL
        if (!serverUrl.startsWith("http://") && !serverUrl.startsWith("https://")) {
            serverUrl = "http://" + serverUrl;
        }
        serverUrl = serverUrl.replaceAll("/+$", "");

        // Save
        prefs.edit()
                .putString(KEY_SERVER_URL, serverUrl)
                .putString(KEY_PASSWORD, password)
                .apply();

        showStatus("正在连接 " + serverUrl, false, false);
        offlineOverlay.setVisibility(View.GONE);

        // Build WebChat URL with token auth
        String webchatUrl = serverUrl + "/openclaw/webchat?token=" + Uri.encode(password);
        webView.loadUrl(webchatUrl);
    }

    private void reloadWebView() {
        if (webView.getUrl() != null) {
            webView.reload();
        } else {
            String serverUrl = prefs.getString(KEY_SERVER_URL, null);
            String password = prefs.getString(KEY_PASSWORD, null);
            if (serverUrl != null && password != null) {
                connectToServer(serverUrl, password);
            }
        }
    }

    private void retryConnection() {
        offlineOverlay.setVisibility(View.GONE);
        String serverUrl = prefs.getString(KEY_SERVER_URL, null);
        String password = prefs.getString(KEY_PASSWORD, null);
        if (serverUrl != null && password != null) {
            connectToServer(serverUrl, password);
        } else {
            showSettings();
        }
    }

    private void showSettings() {
        Intent intent = new Intent(this, SettingsActivity.class);
        startActivityForResult(intent, 1001);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001 && resultCode == RESULT_OK) {
            String serverUrl = prefs.getString(KEY_SERVER_URL, null);
            String password = prefs.getString(KEY_PASSWORD, null);
            if (serverUrl != null && password != null) {
                connectToServer(serverUrl, password);
            }
        }
    }

    private void showStatus(String message, boolean isConnected, boolean isError) {
        statusBar.setVisibility(View.VISIBLE);
        statusText.setText(message);
        statusText.setTextColor(getColor(
                isError ? android.R.color.holo_red_light :
                isConnected ? android.R.color.holo_green_light :
                android.R.color.darker_gray
        ));
    }

    private void showOffline(String message) {
        offlineMessage.setText(message);
        offlineOverlay.setVisibility(View.VISIBLE);
        statusBar.setVisibility(View.GONE);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        webView.restoreState(savedInstanceState);
    }
}
