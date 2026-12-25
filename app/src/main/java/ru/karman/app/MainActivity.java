package ru.karman.app;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {
    private EditText url, name;
    private WebView web;
    private Button save;
    private LinearLayout list;
    private boolean failed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setPadding(32, 32, 32, 32);

        url = field(root, "Ссылка https://…");
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        name = field(root, "Название ярлыка");
        button(root, "1. Открыть ссылку", v -> open());
        save = button(root, "2. Создать ярлык", v -> save());
        save.setEnabled(false);

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView w, String u, android.graphics.Bitmap icon) {
                failed = false;
                save.setEnabled(false);
            }
            @Override public void onReceivedError(WebView w, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) { failed = true; toast("Не удалось открыть: " + e.getDescription()); }
            }
            @Override public void onPageFinished(WebView w, String u) {
                save.setEnabled(!failed && u.startsWith("http"));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) {
                return !r.getUrl().toString().startsWith("http");
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 2));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        render();
    }

    private EditText field(LinearLayout parent, String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        parent.addView(e);
        return e;
    }

    private Button button(LinearLayout parent, String text, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(action);
        parent.addView(b);
        return b;
    }

    private void toast(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }

    private SharedPreferences pages() { return getSharedPreferences("pages", MODE_PRIVATE); }

    private void open() {
        String u = url.getText().toString().trim();
        if (u.isEmpty()) { toast("Вставьте ссылку"); return; }
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
        web.loadUrl(u);
    }

    private void save() {
        String id = "p" + System.currentTimeMillis();
        String typed = name.getText().toString().trim();
        String title = !typed.isEmpty() ? typed
                : web.getTitle() != null && !web.getTitle().isEmpty() ? web.getTitle() : "Страница";
        File file = new File(getFilesDir(), id + ".mht");
        web.saveWebArchive(file.getAbsolutePath(), false, result -> {
            if (result == null) { toast("Не удалось сохранить страницу"); return; }
            pages().edit().putString(id, title).apply();
            render();
            pin(id, title);
        });
    }

    private void pin(String id, String title) {
        ShortcutManager manager = getSystemService(ShortcutManager.class);
        if (!manager.isRequestPinShortcutSupported()) {
            toast("Страница сохранена, но лаунчер не поддерживает ярлыки");
            return;
        }
        Intent intent = new Intent(this, ViewActivity.class).setAction(Intent.ACTION_VIEW).putExtra("id", id);
        ShortcutInfo info = new ShortcutInfo.Builder(this, id)
                .setShortLabel(title)
                .setIcon(Icon.createWithResource(this, R.drawable.icon))
                .setIntent(intent)
                .build();
        manager.requestPinShortcut(info, null);
        toast("Страница сохранена. Подтвердите добавление ярлыка");
    }

    private void render() {
        list.removeAllViews();
        for (Map.Entry<String, ?> page : new TreeMap<>(pages().getAll()).entrySet()) {
            String id = page.getKey();
            String title = String.valueOf(page.getValue());
            Button b = button(list, title, v ->
                    startActivity(new Intent(this, ViewActivity.class).putExtra("id", id)));
            b.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this).setTitle(title)
                        .setPositiveButton("Добавить ярлык", (d, w) -> pin(id, title))
                        .setNegativeButton("Удалить", (d, w) -> {
                            new File(getFilesDir(), id + ".mht").delete();
                            pages().edit().remove(id).apply();
                            getSystemService(ShortcutManager.class)
                                    .disableShortcuts(Collections.singletonList(id), "Страница удалена");
                            render();
                        }).show();
                return true;
            });
        }
    }
}
