package com.ski.alpine3d;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;

public class MainActivity extends Activity {
    private WebView web;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (!"app.local".equals(r.getUrl().getHost())) return null;
                String p = r.getUrl().getPath().substring(1);
                try {
                    String type = p.endsWith(".js") ? "text/javascript" : "text/html";
                    return new WebResourceResponse(type, "UTF-8", getAssets().open(p));
                } catch (java.io.IOException e) { return null; }
            }
        });
        setContentView(web);
        web.loadUrl("https://app.local/index.html");
    }
    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) getWindow().getDecorView().setSystemUiVisibility(5894);
    }
    @Override protected void onPause() { super.onPause(); web.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
}
