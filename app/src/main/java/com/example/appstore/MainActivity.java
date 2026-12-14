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
    final int BG=0xff050507, MUTED=0xff96969f, BLUE=0xff0a84ff, WHITE=0xfff5f5f7;
    LinearLayout root, content, nav;
    EditText search;
    String page="Сегодня";
    final ArrayList<AppInfo> apps=new ArrayList<>();
    final String[] sources={"Автоматически","Google Play","APKPure","Uptodown","APKCombo","Aptoide"};
    static class AppInfo {
        String name, subtitle, category, rating, age, icon, description, url;
        AppInfo(String n,String s,String c,String r,String a,String i,String d,String u){name=n;subtitle=s;category=c;rating=r;age=a;icon=i;description=d;url=u;}
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);seed();buildShell();showHome();}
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
    GradientDrawable shape(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);if(stroke>0)d.setStroke(1,0x35ffffff);return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    void buildShell(){
        root=column();root.setBackgroundColor(BG);setContentView(root);
        LinearLayout header=column();header.setPadding(20,12,20,8);root.addView(header,lp(-1,-2));
        LinearLayout top=row();TextView brand=text("App Store",29,WHITE,true);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView avatar=text("A",15,WHITE,true);avatar.setGravity(Gravity.CENTER);avatar.setBackground(shape(0x553f414b,40,1));top.addView(avatar,lp(38,38));header.addView(top);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(WHITE);search.setHintTextColor(MUTED);search.setHint("⌕   Поиск приложений и игр");search.setTextSize(15);search.setPadding(15,0,15,0);search.setBackground(shape(0x282c3038,24,1));
        LinearLayout.LayoutParams sp=lp(-1,46);sp.topMargin=14;header.addView(search,sp);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){if(s.length()>0)showSearch(s.toString());else if(page.equals("Поиск"))showSearch("");}public void afterTextChanged(Editable e){}});
        content=column();ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=row();nav.setPadding(7,7,7,7);nav.setBackground(shape(0xd91b1c22,35,1));LinearLayout.LayoutParams np=lp(-1,64);np.setMargins(14,4,14,10);root.addView(nav,np);drawNav();
    }
    void drawNav(){nav.removeAllViews();String[] labels={"Сегодня","Игры","Приложения","Поиск"};String[] icons={"◷","♧","▦","⌕"};for(int i=0;i<labels.length;i++){final String p=labels[i];LinearLayout item=column();item.setGravity(Gravity.CENTER);TextView ic=text(icons[i],21,p.equals(page)?BLUE:0xffa6a6b0,true);ic.setGravity(Gravity.CENTER);TextView tx=text(p,10,p.equals(page)?BLUE:0xffa6a6b0,true);tx.setGravity(Gravity.CENTER);item.addView(ic);item.addView(tx);item.setOnClickListener(v->{page=p;drawNav();if(p.equals("Поиск")){search.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);showSearch(search.getText().toString());}else if(p.equals("Игры"))showCategory("Игры");else if(p.equals("Приложения"))showCategory("Приложения");else showHome();});nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));}}
    void base(String title,String subtitle){content.removeAllViews();content.setPadding(20,14,20,26);TextView h=text(title,26,WHITE,true);content.addView(h);if(subtitle!=null){TextView sub=text(subtitle,13,MUTED,false);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=5;content.addView(sub,p);}}
    void showHome(){page="Сегодня";drawNav();base("Сегодня","Подборка приложений и игр");LinearLayout hero=column();hero.setPadding(18,18,18,18);hero.setBackground(shape(0xff171c29,23,1));LinearLayout.LayoutParams hp=lp(-1,-2);hp.topMargin=20;content.addView(hero,hp);hero.addView(text("ИЗБРАННОЕ СЕГОДНЯ",10,0xff69b5ff,true));TextView title=text("Открой для себя\nчто-то новое",27,WHITE,true);LinearLayout.LayoutParams tp=lp(-1,-2);tp.topMargin=8;hero.addView(title,tp);TextView caption=text("Подборки приложений, которые стоит попробовать.",13,0xffc1c3cc,false);LinearLayout.LayoutParams cp=lp(-1,-2);cp.topMargin=7;hero.addView(caption,cp);
        section("Популярное");for(int i=0;i<5;i++)addAppRow(apps.get(i));section("Игры, которые выбирают");for(AppInfo a:apps)if(a.category.equals("Игры"))addAppRow(a);
    }
    void section(String s){TextView t=text(s,19,WHITE,true);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=23;p.bottomMargin=7;content.addView(t,p);}
    void addAppRow(AppInfo a){LinearLayout card=row();card.setPadding(11,11,11,11);card.setBackground(shape(0x1effffff,20,1));LinearLayout.LayoutParams rp=lp(-1,-2);rp.bottomMargin=8;content.addView(card,rp);card.addView(icon(a),lp(55,55));LinearLayout info=column();info.setPadding(12,0,5,0);info.addView(text(a.name,14,WHITE,true));TextView sub=text(a.subtitle+" · "+a.category,11,MUTED,false);info.addView(sub);card.addView(info,new LinearLayout.LayoutParams(0,-2,1));TextView get=text("ЗАГРУЗИТЬ",9,0xff69b5ff,true);get.setGravity(Gravity.CENTER);get.setPadding(10,8,10,8);get.setBackground(shape(0x303b91e8,22,1));card.addView(get);card.setOnClickListener(v->showDetail(a));}
    TextView icon(AppInfo a){TextView t=text(a.icon,28,WHITE,true);t.setGravity(Gravity.CENTER);t.setBackground(shape(iconColor(a.name),17,1));return t;}
    int iconColor(String n){if(n.contains("Spotify"))return 0xff087c43;if(n.contains("PUBG"))return 0xffb98a35;if(n.contains("Clash"))return 0xffc15b2c;if(n.contains("Telegram"))return 0xff168acb;if(n.contains("YouTube"))return 0xffd52b2b;if(n.contains("CapCut"))return 0xff33333a;if(n.contains("Minecraft"))return 0xff397b42;return 0xff6754a8;}
    void showSearch(String q){page="Поиск";drawNav();base("Поиск","Найди приложение или игру");if(q.trim().isEmpty()){TextView hint=text("Недавние запросы\n\n⌕   spotify\n⌕   minecraft\n⌕   telegram",15,MUTED,false);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=25;content.addView(hint,p);return;}int count=0;for(AppInfo a:apps)if(a.name.toLowerCase().contains(q.toLowerCase())||a.category.toLowerCase().contains(q.toLowerCase())){addAppRow(a);count++;}if(count==0){TextView no=text("Ничего не найдено",15,MUTED,false);content.addView(no);}}
    void showCategory(String category){base(category,"Подборка приложений");for(AppInfo a:apps)if(category.equals("Игры")?a.category.equals("Игры"):!a.category.equals("Игры"))addAppRow(a);}
    void showDetail(AppInfo a){
        content.removeAllViews();content.setPadding(20,10,20,28);TextView back=text("‹",34,WHITE,false);content.addView(back);back.setOnClickListener(v->showHome());
        LinearLayout hero=row();hero.setPadding(0,15,0,18);hero.addView(icon(a),lp(88,88));LinearLayout inf=column();inf.setPadding(14,0,0,0);inf.addView(text(a.name,19,WHITE,true));inf.addView(text(a.subtitle,12,MUTED,false));TextView install=text("ЗАГРУЗИТЬ",12,WHITE,true);install.setGravity(Gravity.CENTER);install.setBackground(shape(BLUE,24,1));install.setPadding(18,10,18,10);LinearLayout.LayoutParams ip=lp(-2,-2);ip.topMargin=10;inf.addView(install,ip);install.setOnClickListener(v->chooseSource(a));hero.addView(inf,new LinearLayout.LayoutParams(0,-2,1));content.addView(hero);
        LinearLayout stats=row();stats.setPadding(13,13,13,13);stats.setBackground(shape(0x22ffffff,18,1));stats.addView(text("★ "+a.rating+"     ·     "+a.age+"     ·     "+a.category,12,WHITE,true));content.addView(stats);
        section("Предпросмотр");LinearLayout shots=row();String[] words={"Музыка\nдля тебя","Открой\nновое","Твой мир\nприложений"};int[] colors={0xff153c5d,0xff174c38,0xff3c2859};for(int i=0;i<3;i++){TextView shot=text(words[i],15,WHITE,true);shot.setGravity(Gravity.CENTER);shot.setBackground(shape(colors[i],18,1));LinearLayout.LayoutParams sh=new LinearLayout.LayoutParams(0,150,1);sh.setMargins(0,0,7,0);shots.addView(shot,sh);}content.addView(shots);
        section("Описание");content.addView(text(a.description,14,0xffdedee4,false));section("Что нового");content.addView(text("Последняя версия · Улучшена стабильность и исправлены ошибки.",13,MUTED,false));section("Информация");content.addView(text("Категория: "+a.category+"\nВозрастной рейтинг: "+a.age+"\nОценка: "+a.rating+" из 5",13,MUTED,false));
    }
    void chooseSource(AppInfo a){String[] labels={"Google Play","APKPure","Uptodown","APKCombo","Aptoide"};new AlertDialog.Builder(this).setTitle("Источник загрузки").setItems(labels,(d,w)->{String base;switch(w){case 0:open(a.url);return;case 1:base="https://apkpure.com/search?q=";break;case 2:base="https://www.uptodown.com/android/search/";break;case 3:base="https://apkcombo.com/search/";break;default:base="https://www.aptoide.com/search?query=";}new AlertDialog.Builder(this).setTitle(labels[w]).setMessage("Откроется сайт источника. Проверяй разработчика и подлинность APK. Безопаснее использовать Google Play.").setNegativeButton("Отмена",null).setPositiveButton("Открыть",(x,y)->open(base+Uri.encode(a.name))).show();}).setNegativeButton("Отмена",null).show();}
    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"Не удалось открыть ссылку",Toast.LENGTH_SHORT).show();}}
}
