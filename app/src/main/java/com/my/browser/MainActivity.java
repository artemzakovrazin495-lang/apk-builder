package com.my.browser;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static final String HOME = "https://www.google.com";
    static final String[] ADS = {"doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "an.yandex.ru", "adfox.ru", "adriver.ru", "adnxs.com",
        "taboola.com", "outbrain.com", "criteo.com", "mgid.com"};

    final List<WebView> tabs = new ArrayList<>();
    WebView web;
    FrameLayout holder, root;
    EditText url;
    ProgressBar progress;
    Button tabsButton;
    SharedPreferences prefs;
    volatile boolean block;
    ValueCallback<Uri[]> fileCallback;
    View fullView;
    WebChromeClient.CustomViewCallback fullCallback;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("data", MODE_PRIVATE);
        block = prefs.getBoolean("block", true);

        root = new FrameLayout(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        url = new EditText(this);
        url.setSingleLine();
        url.setHint("Поиск или адрес");
        url.setSelectAllOnFocus(true);
        url.setInputType(0x11);
        url.setImeOptions(EditorInfo.IME_ACTION_GO);
        url.setOnEditorActionListener((v, id, e) -> { go(url.getText().toString()); return true; });
        page.addView(url);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        page.addView(progress, new LinearLayout.LayoutParams(-1, 8));

        holder = new FrameLayout(this);
        page.addView(holder, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        button(bar, "←", () -> { if (web.canGoBack()) web.goBack(); });
        button(bar, "→", () -> { if (web.canGoForward()) web.goForward(); });
        button(bar, "⟳", () -> web.reload());
        button(bar, "⌂", () -> web.loadUrl(HOME));
        tabsButton = button(bar, "1", this::showTabs);
        button(bar, "⋮", this::showMenu);
        page.addView(bar);

        root.addView(page);
        setContentView(root);

        Uri data = getIntent().getData();
        newTab(data != null ? data.toString() : HOME);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i.getData() != null) newTab(i.getData().toString());
    }

    Button button(LinearLayout bar, String text, Runnable action) {
        Button b = new Button(this, null, android.R.attr.borderlessButtonStyle);
        b.setText(text);
        b.setTextSize(20);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(v -> action.run());
        bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        return b;
    }

    void go(String text) {
        String q = text.trim();
        if (q.isEmpty()) return;
        if (!q.startsWith("http://") && !q.startsWith("https://")) {
            q = !q.contains(" ") && q.contains(".")
                ? "https://" + q
                : "https://www.google.com/search?q=" + Uri.encode(q);
        }
        web.loadUrl(q);
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(url.getWindowToken(), 0);
        url.clearFocus();
    }

    void newTab(String address) {
        WebView w = new WebView(this);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);

        w.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String host = r.getUrl().getHost();
                if (block && !r.isForMainFrame() && host != null)
                    for (String ad : ADS)
                        if (host.equals(ad) || host.endsWith("." + ad))
                            return new WebResourceResponse("text/plain", "utf-8",
                                new java.io.ByteArrayInputStream(new byte[0]));
                return null;
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) return false;
                if (r.hasGesture() && ("tel".equals(scheme) || "mailto".equals(scheme) || "tg".equals(scheme))) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); }
                    catch (ActivityNotFoundException e) { toast("Нет приложения для ссылки"); }
                }
                return true;
            }
            @Override
            public void onPageStarted(WebView v, String u, Bitmap icon) { if (v == web) url.setText(u); }
            @Override
            public void doUpdateVisitedHistory(WebView v, String u, boolean reload) {
                if (v == web && !url.hasFocus()) url.setText(u);
            }
        });

        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                if (v != web) return;
                progress.setProgress(p);
                progress.setVisibility(p < 100 ? View.VISIBLE : View.INVISIBLE);
            }
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try { startActivityForResult(params.createIntent(), 1); }
                catch (ActivityNotFoundException e) { fileCallback = null; return false; }
                return true;
            }
            @Override
            public void onShowCustomView(View v, CustomViewCallback cb) {
                fullView = v;
                fullCallback = cb;
                v.setBackgroundColor(0xFF000000);
                root.addView(v);
                getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
            }
            @Override
            public void onHideCustomView() { exitFullscreen(); }
        });

        w.setDownloadListener((link, agent, disposition, mime, size) -> {
            try {
                String name = URLUtil.guessFileName(link, disposition, mime);
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(link));
                String cookie = CookieManager.getInstance().getCookie(link);
                if (cookie != null) r.addRequestHeader("Cookie", cookie);
                r.addRequestHeader("User-Agent", agent);
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                getSystemService(DownloadManager.class).enqueue(r);
                toast("Загрузка: " + name);
            } catch (Exception e) { toast("Не удалось скачать файл"); }
        });

        tabs.add(w);
        show(w);
        w.loadUrl(address);
    }

    void show(WebView w) {
        web = w;
        holder.removeAllViews();
        holder.addView(w);
        url.setText(w.getUrl());
        progress.setVisibility(View.INVISIBLE);
        tabsButton.setText("[" + tabs.size() + "]");
    }

    void showTabs() {
        String[] names = new String[tabs.size()];
        for (int i = 0; i < names.length; i++) {
            String t = tabs.get(i).getTitle();
            names[i] = (tabs.get(i) == web ? "● " : "") + (t == null || t.isEmpty() ? "Новая вкладка" : t);
        }
        new AlertDialog.Builder(this).setTitle("Вкладки")
            .setItems(names, (d, i) -> show(tabs.get(i)))
            .setPositiveButton("Новая", (d, i) -> newTab(HOME))
            .setNegativeButton("Закрыть текущую", (d, i) -> closeTab())
            .show();
    }

    void closeTab() {
        WebView old = web;
        int i = tabs.indexOf(old);
        tabs.remove(old);
        holder.removeAllViews();
        old.destroy();
        if (tabs.isEmpty()) newTab(HOME);
        else show(tabs.get(Math.max(0, i - 1)));
    }

    void showMenu() {
        String[] items = {"Добавить в закладки", "Закладки", "Поделиться", "Найти на странице",
            "Версия для ПК", block ? "Блокировка рекламы: вкл" : "Блокировка рекламы: выкл"};
        new AlertDialog.Builder(this).setItems(items, (d, i) -> {
            if (web.getUrl() == null) return;
            if (i == 0) {
                Set<String> set = marks();
                set.add(web.getUrl());
                prefs.edit().putStringSet("marks", set).apply();
                toast("Сохранено");
            } else if (i == 1) showMarks();
            else if (i == 2) {
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, web.getUrl());
                startActivity(Intent.createChooser(send, "Поделиться"));
            } else if (i == 3) find();
            else if (i == 4) {
                WebSettings s = web.getSettings();
                boolean desktop = s.getUserAgentString().contains("X11");
                s.setUserAgentString(desktop ? null
                    : "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0 Safari/537.36");
                web.reload();
            } else {
                block = !block;
                prefs.edit().putBoolean("block", block).apply();
                web.reload();
            }
        }).show();
    }

    Set<String> marks() {
        return new TreeSet<>(prefs.getStringSet("marks", new TreeSet<>()));
    }

    void showMarks() {
        String[] list = marks().toArray(new String[0]);
        if (list.length == 0) { toast("Закладок пока нет"); return; }
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Закладки (долгое нажатие удаляет)")
            .setItems(list, (d, i) -> web.loadUrl(list[i])).create();
        dialog.show();
        dialog.getListView().setOnItemLongClickListener((p, v, i, id) -> {
            Set<String> set = marks();
            set.remove(list[i]);
            prefs.edit().putStringSet("marks", set).apply();
            dialog.dismiss();
            toast("Удалено");
            return true;
        });
    }

    void find() {
        EditText field = new EditText(this);
        field.setSingleLine();
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Найти").setView(field)
            .setPositiveButton("Дальше", null)
            .setNegativeButton("Закрыть", null).create();
        dialog.setOnDismissListener(d -> web.clearMatches());
        dialog.show();
        String[] last = {""};
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String q = field.getText().toString();
            if (q.equals(last[0])) web.findNext(true);
            else web.findAllAsync(last[0] = q);
        });
    }

    void exitFullscreen() {
        if (fullView == null) return;
        root.removeView(fullView);
        fullView = null;
        fullCallback.onCustomViewHidden();
        getWindow().getInsetsController().show(WindowInsets.Type.systemBars());
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        if (code == 1 && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (fullView != null) exitFullscreen();
        else if (web.canGoBack()) web.goBack();
        else if (tabs.size() > 1) closeTab();
        else super.onBackPressed();
    }
}
