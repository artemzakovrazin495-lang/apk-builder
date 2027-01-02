package com.horic.playlink;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.net.Uri;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.Gravity;
import android.widget.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String GAME_URL = "https://play.google.com/store/apps/details?id=com.originstudios.magandasimulator";
    private static final String PACKAGE_ID = "com.originstudios.magandasimulator";
    private TextView status;
    private Button checkButton;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final int bg = Color.rgb(9,13,24), panel = Color.rgb(20,27,44), accent = Color.rgb(139,112,255);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(24));
        root.setBackgroundColor(bg);

        TextView brand = text("HORIC", 14, accent, true);
        root.addView(brand);
        TextView heading = text("Game Access", 31, Color.WHITE, true);
        LinearLayout.LayoutParams hp = lp(); hp.topMargin=dp(8); root.addView(heading,hp);
        TextView subtitle = text("Помощник для Maganda Simulator", 14, 0xFF9AA7C2, false);
        LinearLayout.LayoutParams sp=lp(); sp.topMargin=dp(4); root.addView(subtitle,sp);

        LinearLayout game = card();
        TextView eyebrow=text("ИГРА ВЫБРАНА",11,0xFF9AA7C2,true); game.addView(eyebrow);
        TextView name=text("Maganda Simülatör: Multiplayer",22,Color.WHITE,true);
        LinearLayout.LayoutParams np=lp(); np.topMargin=dp(12); game.addView(name,np);
        TextView studio=text("Origin Studios • Ранний доступ",14,0xFFB7A9FF,false);
        LinearLayout.LayoutParams stp=lp(); stp.topMargin=dp(5); game.addView(studio,stp);
        TextView pkg=text("Package ID",11,0xFF8491AC,true);
        LinearLayout.LayoutParams p1=lp(); p1.topMargin=dp(20); game.addView(pkg,p1);
        TextView id=text(PACKAGE_ID,13,0xFFDCE3F5,false);
        LinearLayout.LayoutParams p2=lp(); p2.topMargin=dp(5); game.addView(id,p2);
        Button copy=button("Скопировать ID");
        LinearLayout.LayoutParams cp=lp(); cp.topMargin=dp(14); game.addView(copy,cp);
        copy.setOnClickListener(v -> {
            ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Package ID",PACKAGE_ID));
            Toast.makeText(this,"ID скопирован",Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams gp=lp(); gp.topMargin=dp(20); root.addView(game,gp);

        Button open=button("Открыть страницу в Google Play");
        LinearLayout.LayoutParams op=lp(); op.topMargin=dp(16); root.addView(open,op);
        open.setOnClickListener(v -> openUrl(GAME_URL));

        checkButton=button("Проверить доступность страницы");
        LinearLayout.LayoutParams chp=lp(); chp.topMargin=dp(10); root.addView(checkButton,chp);
        checkButton.setOnClickListener(v -> checkPage());

        LinearLayout note=card();
        TextView nt=text("ВАЖНО",11,0xFFFFC978,true); note.addView(nt);
        status=text("Прямой официальный APK-файл пока не подтверждён. Приложение не скачивает случайные APK и не обходит ограничения Google Play. Если разработчик опубликует APK официально, сюда можно будет добавить безопасную загрузку.",13,0xFFE2E8F5,false);
        LinearLayout.LayoutParams nsp=lp(); nsp.topMargin=dp(9); note.addView(status,nsp);
        LinearLayout.LayoutParams notep=lp(); notep.topMargin=dp(16); root.addView(note,notep);

        TextView footer=text("HORIC • только официальные источники",11,0xFF68758F,false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp=lp(); fp.topMargin=dp(24); root.addView(footer,fp);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void checkPage() {
        checkButton.setEnabled(false);
        status.setText("Проверяем ответ страницы Google Play…");
        executor.execute(() -> {
            int code=-1;
            HttpURLConnection c=null;
            try {
                c=(HttpURLConnection)new URL(GAME_URL).openConnection();
                c.setRequestMethod("GET");
                c.setInstanceFollowRedirects(true);
                c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                c.setConnectTimeout(10000); c.setReadTimeout(10000);
                code=c.getResponseCode();
                try { c.getInputStream().close(); } catch(Exception ignored) {}
            } catch(Exception ignored) {
            } finally { if(c!=null)c.disconnect(); }
            final int result=code;
            runOnUiThread(() -> {
                checkButton.setEnabled(true);
                if(result>=200 && result<400) {
                    status.setText("Google Play ответил кодом HTTP "+result+". Это подтверждает доступность веб-страницы, но не гарантирует, что установка разрешена для вашего аккаунта или региона. Откройте страницу в Google Play для проверки.");
                } else if(result!=-1) {
                    status.setText("Google Play ответил кодом HTTP "+result+". Это не показывает точную причину ограничения. Попробуйте открыть страницу непосредственно в приложении Google Play.");
                } else {
                    status.setText("Не удалось проверить страницу через сеть приложения. Это не означает, что игра удалена. Откройте Google Play напрямую.");
                }
            });
        });
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch(Exception e) { Toast.makeText(this,"Не удалось открыть ссылку",Toast.LENGTH_LONG).show(); }
    }
    private LinearLayout card() {
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(17),dp(17),dp(17),dp(17)); l.setBackground(draw(panel,dp(19),0xFF303B55)); return l;
    }
    private TextView text(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private Button button(String s) {
        Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setTextSize(14); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setBackground(draw(accent,dp(15),accent)); return b;
    }
    private GradientDrawable draw(int color,int radius,int stroke) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); d.setStroke(dp(1),stroke); return d;
    }
    private LinearLayout.LayoutParams lp(){ return new LinearLayout.LayoutParams(-1,-2); }
    private int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density+0.5f); }
    @Override protected void onDestroy(){ super.onDestroy(); executor.shutdownNow(); }
}
