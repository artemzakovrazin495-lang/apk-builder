package com.horic.control;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class MainActivity extends Activity {
    private int bg = Color.rgb(10, 13, 22);
    private int card = Color.rgb(25, 31, 45);
    private TextView rootStatus, lsStatus;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(22, 24, 22, 24);
        page.setBackgroundColor(bg);

        TextView title = new TextView(this);
        title.setText("HORIC CONTROL");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("PRO  •  SYSTEM DASHBOARD");
        subtitle.setTextColor(Color.rgb(145,160,190));
        subtitle.setTextSize(12);
        subtitle.setPadding(0,4,0,20);
        page.addView(subtitle);

        rootStatus = statusCard("KernelSU / Root", "Проверка доступа…");
        page.addView(rootStatus);
        lsStatus = statusCard("LSPosed", "Проверка модулей…");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = 12;
        page.addView(lsStatus, lp);

        TextView section = new TextView(this);
        section.setText("БЫСТРЫЕ НАСТРОЙКИ");
        section.setTextColor(Color.rgb(145,160,190));
        section.setTextSize(12);
        section.setPadding(2,26,0,12);
        page.addView(section);

        addButton(page, "Интернет и Wi-Fi", () -> openPanel(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS));
        addButton(page, "Bluetooth", () -> openPanel(Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_BLUETOOTH_SETTINGS));
        addButton(page, "Звук", () -> openPanel(Settings.Panel.ACTION_VOLUME, Settings.ACTION_SOUND_SETTINGS));
        addButton(page, "Яркость экрана", () -> openPanel(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS));
        addButton(page, "Настройки Android", () -> startActivity(new Intent(Settings.ACTION_SETTINGS)));

        TextView note = new TextView(this);
        note.setText("Horic Control — отдельная панель управления. Системные переключатели открывают штатные панели Android. Для изменения настоящей шторки HyperOS потребуется отдельный совместимый LSPosed-модуль; это приложение не выдаёт себя за такой модуль.");
        note.setTextColor(Color.rgb(150,160,180));
        note.setTextSize(12);
        note.setPadding(4,22,4,8);
        page.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
        refreshStatus();
    }

    private TextView statusCard(String heading, String value) {
        TextView t = new TextView(this);
        t.setText(heading + "\n" + value);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        t.setPadding(18,18,18,18);
        t.setBackgroundColor(card);
        return t;
    }

    private void addButton(LinearLayout parent, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(42,55,78)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.topMargin = 8;
        parent.addView(b,p);
        b.setOnClickListener(v -> action.run());
    }

    private void openPanel(String panel, String fallback) {
        try { startActivity(new Intent(panel)); }
        catch (Exception e) {
            try { startActivity(new Intent(fallback)); }
            catch (Exception ignored) { }
        }
    }

    private void refreshStatus() {
        new Thread(() -> {
            boolean root = false;
            String output = "";
            try {
                Process p = new ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                output = r.readLine();
                root = output != null && output.contains("uid=0");
                p.waitFor();
            } catch (Exception ignored) { }
            final boolean hasRoot = root;
            final String result = output;
            runOnUiThread(() -> {
                rootStatus.setText("KernelSU / Root\n" + (hasRoot ? "✓ Root доступен" : "Root не обнаружен") + (result == null ? "" : "\n" + result));
                lsStatus.setText("LSPosed\nПроверь наличие активного модуля в приложении LSPosed Manager. Автоматическое управление фреймворком не выполняется.");
            });
        }).start();
    }
}
