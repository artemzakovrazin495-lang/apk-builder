package ru.karman.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.widget.*;
import java.io.File;

public class ViewActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        File file = new File(getFilesDir(), getIntent().getStringExtra("id") + ".mht");
        if (!file.exists()) {
            Toast.makeText(this, "Страница удалена", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        WebView web = new WebView(this);
        web.getSettings().setAllowFileAccess(true);
        web.getSettings().setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
        web.setWebViewClient(new WebViewClient());
        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.addView(web);
        setContentView(root);
        web.loadUrl("file://" + file.getAbsolutePath());
    }
}
