package com.example.utils;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final SharedPreferences prefs = getSharedPreferences("utils", MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(48), dp(20), dp(20));

        TextView title = new TextView(this);
        title.setText("Утилиты");
        title.setTextSize(28);
        title.setTextColor(Color.BLACK);
        root.addView(title);

        Button converter = new Button(this);
        converter.setText("💱  Конвертер валют (без интернета)");
        converter.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
        lp.topMargin = dp(24);
        root.addView(converter, lp);
        converter.setOnClickListener(v -> {
            Intent i = new Intent(this, WebActivity.class);
            i.putExtra("url", "file:///android_asset/converter.html");
            startActivity(i);
        });

        TextView label = new TextView(this);
        label.setText("Передача файлов с ПК\nЗапустите FileDrop на ПК и введите адрес, который он показал (телефон и ПК в одной Wi‑Fi сети):");
        label.setTextColor(Color.DKGRAY);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = dp(32);
        root.addView(label, lp2);

        final EditText addr = new EditText(this);
        addr.setHint("192.168.1.25:8080");
        addr.setSingleLine(true);
        addr.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        addr.setText(prefs.getString("addr", ""));
        root.addView(addr, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Button files = new Button(this);
        files.setText("📂  Открыть передачу файлов");
        files.setAllCaps(false);
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
        lp3.topMargin = dp(12);
        root.addView(files, lp3);
        files.setOnClickListener(v -> {
            String a = addr.getText().toString().trim();
            if (a.isEmpty()) {
                addr.setError("Введите адрес");
                return;
            }
            prefs.edit().putString("addr", a).apply();
            if (!a.startsWith("http://") && !a.startsWith("https://")) {
                a = "http://" + a;
            }
            Intent i = new Intent(this, WebActivity.class);
            i.putExtra("url", a);
            startActivity(i);
        });

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root);
        setContentView(sv);
    }
}
