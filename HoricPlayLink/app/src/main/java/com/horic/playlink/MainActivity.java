package com.horic.playlink;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.TextUtils;
import android.content.Intent;
import android.net.Uri;
import java.net.*;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.*;

public class MainActivity extends Activity {
    private EditText link;
    private TextView status, appName, packageId;
    private String playUrl = "";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private int bg = Color.rgb(10,14,25), panel = Color.rgb(22,29,47), accent = Color.rgb(133,105,255);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1); root.setPadding(22,28,22,22); root.setBackgroundColor(bg);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(1); content.setPadding(0,0,0,20);
        TextView logo = text("HORIC", 15, accent, true);
        content.addView(logo);
        TextView title = text("APK Downloader", 30, Color.WHITE, true);
        LinearLayout.LayoutParams tp = params(); tp.topMargin=8; content.addView(title,tp);
        TextView sub = text("Проверка ссылок Google Play",14,0xFF9AA7C2,false);
        LinearLayout.LayoutParams sp=params(); sp.topMargin=5; content.addView(sub,sp);

        LinearLayout card = card();
        TextView label=text("ССЫЛКА НА GOOGLE PLAY",11,0xFF9AA7C2,true); card.addView(label);
        link = new EditText(this);
        link.setSingleLine(true); link.setTextColor(Color.WHITE); link.setHintTextColor(0xFF74819B);
        link.setHint("https://play.google.com/store/apps/details?id=...");
        link.setTextSize(14); link.setPadding(14,12,14,12);
        link.setBackground(draw(0xFF111827,14,0xFF303B55));
        LinearLayout.LayoutParams ip=params(); ip.topMargin=12; card.addView(link,ip);
        Button check=button("Проверить ссылку");
        LinearLayout.LayoutParams bp=params(); bp.topMargin=12; card.addView(check,bp);
        check.setOnClickListener(v -> inspect());
        LinearLayout.LayoutParams cp=params(); cp.topMargin=18; root.addView(card,cp);

        LinearLayout info=card();
        info.addView(text("НАЙДЕННОЕ ПРИЛОЖЕНИЕ",11,0xFF9AA7C2,true));
        appName=text("Пока ничего не проверено",18,Color.WHITE,true);
        LinearLayout.LayoutParams ap=params(); ap.topMargin=12; info.addView(appName,ap);
        packageId=text("Package ID: —",13,0xFF9AA7C2,false);
        LinearLayout.LayoutParams pp=params(); pp.topMargin=7; info.addView(packageId,pp);
        LinearLayout.LayoutParams infop=params(); infop.topMargin=14; root.addView(info,infop);

        Button open=button("Открыть в Google Play");
        LinearLayout.LayoutParams op=params(); op.topMargin=14; root.addView(open,op);
        open.setOnClickListener(v -> {
            if(playUrl.isEmpty()){ message("Сначала проверь ссылку."); return; }
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(playUrl))); }
            catch(Exception e){ message("Не удалось открыть ссылку."); }
        });

        status=text("APK не загружается напрямую из Google Play. Приложение проверяет ссылку и открывает официальный источник.",13,0xFFFFC978,false);
        status.setPadding(15,14,15,14); status.setBackground(draw(0xFF302719,14,0xFF5A482B));
        LinearLayout.LayoutParams st=params(); st.topMargin=16; root.addView(status,st);

        TextView footer=text("HORIC • безопасная проверка ссылок",11,0xFF68758F,false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp=params(); fp.topMargin=24; root.addView(footer,fp);
        scroll.addView(root); setContentView(scroll);
    }

    private void inspect() {
        String raw=link.getText().toString().trim();
        Matcher m=Pattern.compile("(?:https?://)?(?:www\\.)?play\\.google\\.com/store/apps/details\\?[^#]*?\\bid=([A-Za-z0-9._]+)").matcher(raw);
        if(!m.find()){ message("Ссылка не распознана. Нужна ссылка на страницу приложения Google Play."); return; }
        String id=m.group(1);
        playUrl="https://play.google.com/store/apps/details?id="+id;
        packageId.setText("Package ID: "+id);
        appName.setText("Загружаем название…");
        status.setText("Проверяем страницу Google Play…");
        executor.execute(() -> {
            String name=null;
            HttpURLConnection c=null;
            try {
                c=(HttpURLConnection)new URL(playUrl).openConnection();
                c.setRequestProperty("User-Agent","Mozilla/5.0 (Android) HORIC");
                c.setConnectTimeout(8000); c.setReadTimeout(8000);
                BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
                StringBuilder html=new StringBuilder(); String line;
                while((line=r.readLine())!=null && html.length()<700000) html.append(line);
                r.close();
                Matcher title=Pattern.compile("<meta[^>]+property=[\\\"]og:title[\\\"][^>]+content=[\\\"]([^\\\"]+)",Pattern.CASE_INSENSITIVE).matcher(html);
                if(title.find()) name=title.group(1).replace("&amp;","&").replace("&#39;","'");
            } catch(Exception ignored) { } finally { if(c!=null)c.disconnect(); }
            final String result=name;
            runOnUiThread(() -> {
                appName.setText(result==null ? id : result);
                status.setText("Ссылка распознана. APK-файл не извлекается из Google Play: проверьте официальный сайт разработчика или установите приложение через Google Play.");
            });
        });
    }

    private LinearLayout card(){ LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(17,17,17,17); l.setBackground(draw(panel,18,0xFF303B55)); return l; }
    private TextView text(String s,int size,int color,boolean bold){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
    private Button button(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setTextSize(15); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD); b.setBackground(draw(accent,15,accent)); return b; }
    private GradientDrawable draw(int color,int radius,int stroke){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); d.setStroke(1,stroke); return d; }
    private LinearLayout.LayoutParams params(){ return new LinearLayout.LayoutParams(-1,-2); }
    private void message(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    @Override protected void onDestroy(){ super.onDestroy(); executor.shutdownNow(); }
}
