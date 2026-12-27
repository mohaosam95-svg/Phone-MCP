package fr.phonemcp;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.SslErrorHandler;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.util.Locale;

/** Opens OpenUltron Studio inside the same Open-sky APK. */
public final class StudioActivity extends Activity {
    private AgentSettings settings;
    private WebView webView;
    private String trustedAuthority;
    private String trustedPathPrefix;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        settings = new AgentSettings(this);
        if (!settings.configured()) {
            Toast.makeText(this, "Configura OpenUltron en Ajustes primero.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        final String endpoint = settings.endpoint();
        final String suffix = "/v1/chat/completions";
        final int marker = endpoint.lastIndexOf(suffix);
        if (marker <= 0) {
            Toast.makeText(this, "El endpoint de OpenUltron no es válido.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        final String serverRoot = endpoint.substring(0, marker);
        final Uri root = Uri.parse(serverRoot);
        if (!"https".equalsIgnoreCase(root.getScheme()) || root.getAuthority() == null) {
            Toast.makeText(this, "Studio requiere un servidor HTTPS.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        trustedAuthority = root.getAuthority().toLowerCase(Locale.ROOT);
        trustedPathPrefix = root.getPath() == null ? "" : root.getPath();

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(0xFF101820);

        Button back = new Button(this);
        back.setText("← Volver a ULTRON PRO MAX");
        back.setOnClickListener(view -> finish());
        layout.addView(back, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        webView = new WebView(this);
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setAllowFileAccess(false);
        webSettings.setAllowContentAccess(false);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        webSettings.setJavaScriptCanOpenWindowsAutomatically(false);
        webSettings.setSupportMultipleWindows(false);
        webView.addJavascriptInterface(new NativeBridge(), "OpenSkyNative");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri target = request.getUrl();
                if (isTrusted(target)) return false;
                if ("https".equalsIgnoreCase(target.getScheme())) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, target));
                    } catch (Exception ignored) {
                        Toast.makeText(StudioActivity.this, "No se pudo abrir la autorización externa.", Toast.LENGTH_SHORT).show();
                    }
                }
                return true;
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler,
                                           android.net.http.SslError error) {
                handler.cancel();
            }
        });
        layout.addView(webView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1
        ));
        setContentView(layout);
        webView.loadUrl(serverRoot + "/studio");
    }

    private boolean isTrusted(Uri uri) {
        if (uri == null || !"https".equalsIgnoreCase(uri.getScheme())
            || uri.getAuthority() == null
            || !trustedAuthority.equals(uri.getAuthority().toLowerCase(Locale.ROOT))) {
            return false;
        }
        String path = uri.getPath() == null ? "" : uri.getPath();
        return trustedPathPrefix.isEmpty()
            || path.equals(trustedPathPrefix)
            || path.startsWith(trustedPathPrefix + "/");
    }

    private final class NativeBridge {
        @JavascriptInterface
        public String getApiKey() {
            if (webView == null) return "";
            String currentUrl = webView.getUrl();
            if (currentUrl == null || !isTrusted(Uri.parse(currentUrl))) return "";
            try {
                return settings.apiKey();
            } catch (Exception ignored) {
                return "";
            }
        }

        @JavascriptInterface
        public String getModel() {
            if (webView == null) return "";
            String currentUrl = webView.getUrl();
            if (currentUrl == null || !isTrusted(Uri.parse(currentUrl))) return "";
            return settings.model();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("OpenSkyNative");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
