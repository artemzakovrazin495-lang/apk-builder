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
    static final String HOME = "about:home";
    static final String[] ADS = {"doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "an.yandex.ru", "adfox.ru", "adriver.ru", "adnxs.com",
        "taboola.com", "outbrain.com", "criteo.com", "mgid.com"};

    final List<WebView> tabs = new ArrayList<>();
    WebView web;
    FrameLayout holder, root;
    AutoCompleteTextView url;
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
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        prefs = getSharedPreferences("data", MODE_PRIVATE);
        block = prefs.getBoolean("block", true);

        root = new FrameLayout(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        url = new AutoCompleteTextView(this);
        url.setThreshold(2);
        url.setOnItemClickListener((a, v, i, id) -> go(url.getText().toString()));
        url.setSingleLine();
        url.setHint("Поиск или адрес");
        url.setSelectAllOnFocus(true);
        url.setInputType(0x11);
        url.setImeOptions(EditorInfo.IME_ACTION_GO);
        url.setOnEditorActionListener((v, id, e) -> { go(url.getText().toString()); return true; });
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
        pill.setColor(0x22888888);
        pill.setCornerRadius(100);
        url.setBackground(pill);
        url.setPadding(40, 24, 40, 24);
        url.setTextSize(16);
        suggest();

        button(top, "⌂", () -> load(web, home()));
        top.addView(url, new LinearLayout.LayoutParams(0, -2, 1));
        tabsButton = button(top, "1", this::showTabs);
        button(top, "⋮", this::showMenu);
        page.addView(top);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        page.addView(progress, new LinearLayout.LayoutParams(-1, 8));

        holder = new FrameLayout(this);
        page.addView(holder, new LinearLayout.LayoutParams(-1, 0, 1));

        root.addView(page);
        setContentView(root);

        Uri data = getIntent().getData();
        newTab(data != null ? data.toString() : home());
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
        bar.addView(b, new LinearLayout.LayoutParams((int) (48 * getResources().getDisplayMetrics().density), -2));
        return b;
    }

    void go(String text) {
        String q = text.trim();
        if (q.isEmpty()) return;
        if (!q.startsWith("http://") && !q.startsWith("https://")) {
            q = !q.contains(" ") && q.contains(".")
                ? "https://" + q
                : engine() + Uri.encode(q);
        }
        web.loadUrl(q);
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(url.getWindowToken(), 0);
        url.clearFocus();
    }

    void newTab(String address) { newTab(address, false); }

    void newTab(String address, boolean hidden) {
        WebView w = new WebView(this);
        w.setTag(hidden);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        if (hidden) s.setCacheMode(WebSettings.LOAD_NO_CACHE);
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
            public void onPageFinished(WebView v, String u) {
                if (prefs.getBoolean("night", false) && !"about:blank".equals(u))
                    v.evaluateJavascript("(function(){var s=document.createElement('style');"
                        + "s.textContent='html{filter:invert(1) hue-rotate(180deg);background:#fff}"
                        + "img,video,iframe{filter:invert(1) hue-rotate(180deg)}';"
                        + "document.head.appendChild(s)})()", null);
            }
            @Override
            public void onPageStarted(WebView v, String u, Bitmap icon) { if (v == web) url.setText(u.startsWith("about:") || u.startsWith("data:") ? "" : u, false); }
            @Override
            public void doUpdateVisitedHistory(WebView v, String u, boolean reload) {
                if (v == web && !url.hasFocus()) url.setText(u.startsWith("about:") || u.startsWith("data:") ? "" : u, false);
                if (!(Boolean) v.getTag() && u.startsWith("http")) remember(u);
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
                getWindow().getDecorView().setSystemUiVisibility(5894);
            }
            @Override
            public void onHideCustomView() { exitFullscreen(); }
        });

        w.setDownloadListener((link, agent, disposition, mime, size) -> {
            if (Build.VERSION.SDK_INT < 29 && checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {
                requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 2);
                toast("Разрешите доступ и скачайте ещё раз");
                return;
            }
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
        load(w, address);
    }

    void show(WebView w) {
        web = w;
        holder.removeAllViews();
        holder.addView(w);
        url.setText("about:blank".equals(w.getUrl()) ? "" : w.getUrl(), false);
        progress.setVisibility(View.INVISIBLE);
        tabsButton.setText("[" + tabs.size() + "]");
    }

    void showTabs() {
        String[] names = new String[tabs.size()];
        for (int i = 0; i < names.length; i++) {
            String t = tabs.get(i).getTitle();
            names[i] = (tabs.get(i) == web ? "● " : "") + ((Boolean) tabs.get(i).getTag() ? "[приват] " : "") + (t == null || t.isEmpty() ? "Новая вкладка" : t);
        }
        new AlertDialog.Builder(this).setTitle("Вкладки")
            .setItems(names, (d, i) -> show(tabs.get(i)))
            .setPositiveButton("Новая", (d, i) -> newTab(home()))
            .setNegativeButton("Закрыть текущую", (d, i) -> closeTab())
            .show();
    }

    void closeTab() {
        WebView old = web;
        int i = tabs.indexOf(old);
        tabs.remove(old);
        holder.removeAllViews();
        old.destroy();
        if (tabs.isEmpty()) newTab(home());
        else show(tabs.get(Math.max(0, i - 1)));
    }

    void showMenu() {
        String[] items = {"Добавить в закладки", "Закладки", "Поделиться", "Найти на странице",
            "Версия для ПК", block ? "Блокировка рекламы: вкл" : "Блокировка рекламы: выкл",
            "Приватная вкладка", "История", "Настройки",
            "Вперёд →", "Обновить ⟳", "Тёмный режим сайтов", "Перевести на русский", "Размер текста"};
        new AlertDialog.Builder(this).setItems(items, (d, i) -> {
            if (i == 6) { newTab(home(), true); return; }
            if (i == 7) { showHistory(); return; }
            if (i == 8) { settings(); return; }
            if (i == 9) { if (web.canGoForward()) web.goForward(); return; }
            if (i == 11) {
                prefs.edit().putBoolean("night", !prefs.getBoolean("night", false)).apply();
                web.reload();
                return;
            }
            if (i == 13) {
                WebSettings t = web.getSettings();
                t.setTextZoom(t.getTextZoom() >= 160 ? 100 : t.getTextZoom() + 20);
                toast("Текст: " + t.getTextZoom() + "%");
                return;
            }
            if (web.getUrl() == null) return;
            if (i == 10) { web.reload(); return; }
            if (i == 12) {
                if (web.getUrl().startsWith("http"))
                    web.loadUrl("https://translate.google.com/translate?sl=auto&tl=ru&u=" + Uri.encode(web.getUrl()));
                return;
            }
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

    void load(WebView w, String address) {
        if (!HOME.equals(address)) { w.loadUrl(address); return; }
        String[][] sites = {{"YouTube", "m.youtube.com"}, {"Википедия", "ru.m.wikipedia.org"},
            {"VK", "m.vk.com"}, {"Telegram", "web.telegram.org"}, {"Яндекс", "ya.ru"},
            {"GitHub", "github.com"}, {"Почта", "mail.google.com"}, {"Карты", "maps.google.com"}};
        String[] action = {"https://www.google.com/search", "https://yandex.ru/search/", "https://duckduckgo.com/"};
        int e = prefs.getInt("engine", 0);
        StringBuilder h = new StringBuilder("<meta charset=utf-8><meta name=viewport content='width=device-width'>"
            + "<style>:root{color-scheme:light dark}body{font-family:sans-serif;text-align:center;padding:12vh 16px}"
            + "input{width:90%;padding:14px 20px;border-radius:30px;border:1px solid #888;font-size:16px}"
            + "div{display:grid;grid-template-columns:repeat(4,1fr);gap:20px;margin-top:32px}"
            + "a{text-decoration:none;color:inherit;font-size:12px}b{display:block;width:52px;height:52px;line-height:52px;"
            + "margin:0 auto 8px;border-radius:50%;background:#8883;font-size:22px}</style>");
        h.append("<h1>Браузер</h1><form action='").append(action[e]).append("'><input name=")
            .append(e == 1 ? "text" : "q").append(" placeholder='Поиск'></form><div>");
        for (String[] x : sites)
            h.append("<a href='https://").append(x[1]).append("'><b>").append(x[0].charAt(0))
                .append("</b>").append(x[0]).append("</a>");
        w.loadDataWithBaseURL(null, h.append("</div>").toString(), "text/html", "utf-8", null);
    }

    String home() { return prefs.getString("home", HOME); }

    String engine() {
        String[] e = {"https://www.google.com/search?q=", "https://yandex.ru/search/?text=",
            "https://duckduckgo.com/?q="};
        return e[prefs.getInt("engine", 0)];
    }

    List<String> history() {
        List<String> list = new ArrayList<>(Arrays.asList(prefs.getString("history", "").split("\n")));
        list.remove("");
        return list;
    }

    void remember(String u) {
        List<String> list = history();
        list.remove(u);
        list.add(0, u);
        if (list.size() > 200) list.remove(200);
        prefs.edit().putString("history", String.join("\n", list)).apply();
        suggest();
    }

    void suggest() {
        Set<String> all = new LinkedHashSet<>(marks());
        all.addAll(history());
        List<String> shorter = new ArrayList<>();
        for (String u : all) shorter.add(u.replaceFirst("^https://(www\\.)?", ""));
        url.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, shorter));
    }

    void showHistory() {
        String[] list = history().toArray(new String[0]);
        if (list.length == 0) { toast("История пуста"); return; }
        new AlertDialog.Builder(this).setTitle("История")
            .setItems(list, (d, i) -> web.loadUrl(list[i])).show();
    }

    void settings() {
        String[] items = {"Домашняя страница", "Поисковая система", "Очистить историю, кэш и cookies"};
        new AlertDialog.Builder(this).setTitle("Настройки").setItems(items, (d, i) -> {
            if (i == 0) {
                EditText field = new EditText(this);
                field.setSingleLine();
                field.setText(home());
                new AlertDialog.Builder(this).setView(field).setPositiveButton("Сохранить", (a, b) -> {
                    String h = field.getText().toString().trim();
                    if (!h.equals(HOME) && !h.startsWith("http")) h = "https://" + h;
                    prefs.edit().putString("home", h).apply();
                }).show();
            } else if (i == 1) {
                new AlertDialog.Builder(this).setSingleChoiceItems(
                    new String[]{"Google", "Яндекс", "DuckDuckGo"}, prefs.getInt("engine", 0), (a, n) -> {
                        prefs.edit().putInt("engine", n).apply();
                        a.dismiss();
                    }).show();
            } else {
                prefs.edit().remove("history").apply();
                for (WebView w : tabs) w.clearHistory();
                web.clearCache(true);
                CookieManager.getInstance().removeAllCookies(null);
                WebStorage.getInstance().deleteAllData();
                suggest();
                toast("Очищено");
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
        getWindow().getDecorView().setSystemUiVisibility(0);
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
