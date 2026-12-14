package com.example.appstore;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.text.*;
import java.util.*;

public class MainActivity extends Activity {
    final int BG=Color.rgb(5,5,7), PANEL=Color.rgb(24,24,27), MUTED=Color.rgb(145,145,152), BLUE=Color.rgb(10,132,255), GREEN=Color.rgb(48,209,88);
    LinearLayout root, content, nav;
    EditText search;
    String page="Сегодня";
    final ArrayList<AppInfo> apps=new ArrayList<>();
    final String[] sources={"Автоматически","Google Play","APKPure","Uptodown","APKCombo","Aptoide"};
    static class AppInfo {
        String name, subtitle, category, rating, age, icon, description, url;
        AppInfo(String n,String s,String c,String r,String a,String i,String d,String u){name=n;subtitle=s;category=c;rating=r;age=a;icon=i;description=d;url=u;}
    }
    @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        seed(); buildShell(); showHome();}
    void seed(){
        apps.add(new AppInfo("Spotify: музыка и подкасты","Музыка для каждого момента","Музыка","4,3","12+","♫","Слушайте музыку, открывайте новых исполнителей, собирайте плейлисты и находите подкасты.","https://play.google.com/store/search?q=Spotify&c=apps"));
        apps.add(new AppInfo("PUBG MOBILE","Королевская битва","Игры","4,2","16+","◉","Сражайтесь на большой карте, играйте с друзьями и исследуйте игровые режимы.","https://play.google.com/store/search?q=PUBG%20MOBILE&c=apps"));
        apps.add(new AppInfo("Clash of Clans","Стратегия и строительство","Игры","4,5","7+","⚔","Создавайте деревню, тренируйте войска и участвуйте в клановых сражениях.","https://play.google.com/store/search?q=Clash%20of%20Clans&c=apps"));
        apps.add(new AppInfo("Telegram","Общение и сообщения","Социальные сети","4,4","12+","➤","Общайтесь, отправляйте файлы и создавайте группы и каналы.","https://play.google.com/store/search?q=Telegram&c=apps"));
        apps.add(new AppInfo("YouTube","Видео и развлечения","Видео","4,1","12+","▶","Смотрите видео, подписывайтесь на каналы и открывайте новые темы.","https://play.google.com/store/search?q=YouTube&c=apps"));
        apps.add(new AppInfo("CapCut","Редактор видео","Фото и видео","4,2","12+","✂","Создавайте и редактируйте видео с инструментами монтажа и эффектами.","https://play.google.com/store/search?q=CapCut&c=apps"));
        apps.add(new AppInfo("Minecraft","Строй, исследуй, выживай","Игры","4,4","7+","▦","Исследуйте миры, стройте и играйте в творческом режиме или режиме выживания.","https://play.google.com/store/search?q=Minecraft&c=apps"));
        apps.add(new AppInfo("Pinterest","Идеи и вдохновение","Стиль жизни","4,5","12+","P","Сохраняйте идеи, изображения и вдохновение в тематические коллекции.","https://play.google.com/store/search?q=Pinterest&c=apps"));
    }
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    void pad(View v,int a){v.setPadding(a,a,a,a);}
    void buildShell(){
        root=column();root.setBackgroundColor(BG);setContentView(root);
        LinearLayout header=column();header.setPadding(20,14,20,8);root.addView(header,lp(-1,-2));
        LinearLayout top=row();TextView brand=text("App Store",29,Color.WHITE,true);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView avatar=text("A",16,Color.WHITE,true);avatar.setGravity(Gravity.CENTER);avatar.setBackground(bg(0xff303039,40));top.addView(avatar,lp(38,38));header.addView(top);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(Color.WHITE);search.setHintTextColor(MUTED);search.setHint("⌕  Поиск приложений и игр");search.setTextSize(15);search.setPadding(14,0,14,0);search.setBackground(bg(PANEL,13));
        LinearLayout.LayoutParams sp=lp(-1,46);sp.topMargin=14;header.addView(search,sp);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){if(s.length()>0)showSearch(s.toString());else if(page.equals("Поиск"))showSearch("");}public void afterTextChanged(Editable e){}});
        content=column();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        nav=row();nav.setPadding(8,8,8,8);nav.setBackgroundColor(0xff101013);root.addView(nav,lp(-1,62));drawNav();
    }
    void drawNav(){nav.removeAllViews();String[] labels={"Сегодня","Игры","Приложения","Поиск"};String[] icons={"◷","♧","▦","⌕"};
        for(int i=0;i<labels.length;i++){final String p=labels[i];LinearLayout item=column();item.setGravity(Gravity.CENTER);TextView ic=text(icons[i],21,p.equals(page)?BLUE:MUTED,true);ic.setGravity(Gravity.CENTER);TextView tx=text(p,10,p.equals(page)?BLUE:MUTED,true);tx.setGravity(Gravity.CENTER);item.addView(ic);item.addView(tx);item.setOnClickListener(v->{page=p;drawNav();if(p.equals("Поиск")){search.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);showSearch(search.getText().toString());}else if(p.equals("Игры"))showCategory("Игры");else if(p.equals("Приложения"))showCategory("Приложения");else showHome();});nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));}}
    void base(String title,String subtitle){content.removeAllViews();content.setPadding(20,14,20,14);TextView h=text(title,25,Color.WHITE,true);content.addView(h);if(subtitle!=null){TextView sub=text(subtitle,13,MUTED,false);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=5;content.addView(sub,p);}}
    void showHome(){page="Сегодня";drawNav();base("Сегодня","Подборка приложений и игр");TextView feature=text("ОТКРЫВАЙ НОВОЕ",11,BLUE,true);LinearLayout.LayoutParams fp=lp(-1,-2);fp.topMargin=22;content.addView(feature,fp);
        TextView big=text("Приложения,\nкоторые стоит попробовать",27,Color.WHITE,true);LinearLayout.LayoutParams bp=lp(-1,-2);bp.topMargin=7;content.addView(big,bp);
        TextView desc=text("Подборка популярных приложений для твоего Android.",14,MUTED,false);content.addView(desc);
        section("Популярное");for(int i=0;i<5;i++)addAppRow(apps.get(i),i+1);
        section("Игры, которые выбирают");for(AppInfo a:apps)if(a.category.equals("Игры"))addAppRow(a,0);
    }
    void section(String s){TextView t=text(s,19,Color.WHITE,true);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=24;p.bottomMargin=8;content.addView(t,p);}
    void addAppRow(AppInfo a,int number){LinearLayout r=row();r.setPadding(0,10,0,10);TextView ico=icon(a);r.addView(ico,lp(54,54));LinearLayout info=column();info.setPadding(12,0,6,0);info.addView(text(a.name,15,Color.WHITE,true));info.addView(text(a.subtitle+" · "+a.category,12,MUTED,false));r.addView(info,new LinearLayout.LayoutParams(0,-2,1));TextView get=text("ЗАГРУЗИТЬ",10,BLUE,true);get.setGravity(Gravity.CENTER);get.setPadding(11,8,11,8);get.setBackground(bg(0xff202a36,20));r.addView(get);r.setOnClickListener(v->showDetail(a));content.addView(r);View line=new View(this);line.setBackgroundColor(0xff252529);content.addView(line,lp(-1,1));}
    TextView icon(AppInfo a){TextView t=text(a.icon,27,Color.WHITE,true);t.setGravity(Gravity.CENTER);t.setBackground(bg(iconColor(a.name),14));return t;}
    int iconColor(String n){if(n.contains("Spotify"))return 0xff087c43;if(n.contains("PUBG"))return 0xffb98a35;if(n.contains("Clash"))return 0xffc15b2c;if(n.contains("Telegram"))return 0xff168acb;if(n.contains("YouTube"))return 0xffd52b2b;if(n.contains("CapCut"))return 0xff33333a;if(n.contains("Minecraft"))return 0xff397b42;return 0xff6754a8;}
    void showSearch(String q){page="Поиск";drawNav();base("Поиск","Найди приложение или игру");if(q.trim().isEmpty()){TextView hint=text("Популярные запросы\n\nSpotify\nMinecraft\nTelegram",15,MUTED,false);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=25;content.addView(hint,p);return;}int count=0;for(AppInfo a:apps)if(a.name.toLowerCase().contains(q.toLowerCase())||a.category.toLowerCase().contains(q.toLowerCase())){addAppRow(a,0);count++;}if(count==0){TextView no=text("Ничего не найдено",15,MUTED,false);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=25;content.addView(no,p);}}
    void showCategory(String category){base(category,"Подборка приложений");for(AppInfo a:apps)if(category.equals("Игры")?a.category.equals("Игры"):!a.category.equals("Игры"))addAppRow(a,0);}
    void showDetail(AppInfo a){
        content.removeAllViews();content.setPadding(20,14,20,20);
        LinearLayout back=row();TextView b=text("‹",32,Color.WHITE,false);back.addView(b);b.setOnClickListener(v->showHome());content.addView(back);
        LinearLayout head=row();head.setPadding(0,15,0,12);head.addView(icon(a),lp(88,88));LinearLayout inf=column();inf.setPadding(14,0,0,0);inf.addView(text(a.name,20,Color.WHITE,true));inf.addView(text(a.subtitle,13,MUTED,false));TextView install=text("ЗАГРУЗИТЬ",12,Color.WHITE,true);install.setGravity(Gravity.CENTER);install.setBackground(bg(BLUE,22));install.setPadding(17,9,17,9);LinearLayout.LayoutParams ip=lp(-2,-2);ip.topMargin=9;inf.addView(install,ip);install.setOnClickListener(v->chooseSource(a));head.addView(inf,new LinearLayout.LayoutParams(0,-2,1));content.addView(head);
        TextView stats=text("4,3 ★★★★★       Возраст "+a.age+"       "+a.category,12,MUTED,true);stats.setPadding(0,18,0,18);content.addView(stats);
        View line=new View(this);line.setBackgroundColor(0xff303036);content.addView(line,lp(-1,1));
        section("Что нового");content.addView(text("Последняя версия · Улучшена стабильность и исправлены ошибки.",13,MUTED,false));
        section("Предпросмотр");LinearLayout shots=row();for(int i=0;i<3;i++){TextView shot=text(new String[]{"Открой\nновое","Твой мир\nприложений","Удобно\nи быстро"}[i],15,Color.WHITE,true);shot.setGravity(Gravity.CENTER);shot.setBackground(bg(new int[]{0xff103f63,0xff174f35,0xff38305d}[i],16));LinearLayout.LayoutParams sh=new LinearLayout.LayoutParams(0,150,1);sh.setMargins(0,0,8,0);shots.addView(shot,sh);}content.addView(shots);
        section("Описание");content.addView(text(a.description,14,0xffdddddf,false));
        section("Информация");content.addView(text("Категория: "+a.category+"\nВозрастной рейтинг: "+a.age+"\nОценка: "+a.rating+" из 5",13,MUTED,false));
        section("Источник загрузки");TextView src=text("Автоматически  ⌄",14,BLUE,true);content.addView(src);src.setOnClickListener(v->chooseSource(a));
    }
    void chooseSource(AppInfo a){new AlertDialog.Builder(this).setTitle("Выбрать источник").setItems(sources,(d,which)->{
        if(which==0||which==1){open(a.url);return;}
        String base;
        switch(which){case 2:base="https://apkpure.com/search?q=";break;case 3:base="https://www.uptodown.com/android/search/";break;case 4:base="https://apkcombo.com/search/";break;default:base="https://www.aptoide.com/search?query=";}
        new AlertDialog.Builder(this).setTitle(sources[which]).setMessage("Откроется сайт источника. Перед установкой APK проверяй разработчика, разрешения и подлинность файла. Безопаснее использовать Google Play.")
        .setNegativeButton("Отмена",null).setPositiveButton("Открыть сайт",(x,y)->open(base+Uri.encode(a.name))).show();
    }).setNegativeButton("Отмена",null).show();}
    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"Не удалось открыть ссылку",Toast.LENGTH_SHORT).show();}}
}
