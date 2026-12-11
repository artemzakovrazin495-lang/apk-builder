package ru.otkrytkidlyamamy;

import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.database.Cursor;
import android.database.sqlite.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private DB db;
    private LinearLayout list;
    private EditText search;
    private String category = "Все";
    private boolean favoritesOnly = false;
    private final String[] categories = {"Все","Любимой маме","Спасибо","С днём рождения","Доброе утро","Спокойной ночи","Скучаю","Просто так"};
    private final int pink = Color.rgb(197, 91, 131);
    private final int[] palettes = {0xFFFFE3EC,0xFFFFF0D9,0xFFE7F3E8,0xFFEDE5FA,0xFFFFE9DF,0xFFE1F0F5};

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        db = new DB(this);
        build();
        showCards("");
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(null, 1); return t;
    }
    private void build() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(1);
        root.setPadding(18,18,18,8); root.setBackgroundColor(0xFFFFFAFC);
        setContentView(root);

        TextView title = text("Открытки для мамы 🌷", 25, 0xFF65364A, true);
        root.addView(title);
        TextView sub = text("Тёплые слова, которые хочется подарить", 13, 0xFF987783, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,-2); sp.topMargin=5; sp.bottomMargin=14; root.addView(sub,sp);

        search = new EditText(this);
        search.setSingleLine(true); search.setTextSize(15); search.setHint("Поиск открытки или пожелания…");
        search.setPadding(16,3,16,3); search.setBackground(bg(0xFFF5E8ED,28));
        root.addView(search,new LinearLayout.LayoutParams(-1,50));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){showCards(s.toString());}
            public void afterTextChanged(Editable e){}
        });

        HorizontalScrollView hsv = new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this); chips.setOrientation(0); chips.setPadding(0,12,0,12);
        for(String c:categories) {
            TextView chip=text(c,13,0xFF75485A,true); chip.setPadding(15,10,15,10);
            chip.setBackground(bg(c.equals(category)?0xFFF2C9D8:0xFFF7EDF1,30));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2); cp.rightMargin=7; chips.addView(chip,cp);
            chip.setOnClickListener(v->{category=c;favoritesOnly=false;build();showCards(search.getText().toString());});
        }
        hsv.addView(chips); root.addView(hsv);

        LinearLayout bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView count=text("10 000 идей для мамы",14,0xFF8A6574,true);
        bar.addView(count,new LinearLayout.LayoutParams(0,-2,1));
        TextView fav=text(favoritesOnly?"♥ Все открытки":"♡ Избранное",14,pink,true);
        bar.addView(fav); fav.setOnClickListener(v->{favoritesOnly=!favoritesOnly;showCards(search.getText().toString());});
        root.addView(bar);

        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(false);
        list=new LinearLayout(this); list.setOrientation(1); list.setPadding(0,12,0,30);
        scroll.addView(list); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    }

    private void showCards(String q) {
        if(list==null)return;
        list.removeAllViews();
        Cursor c=db.find(q,category,favoritesOnly);
        int shown=0;
        while(c.moveToNext() && shown<80) {
            final int id=c.getInt(0); final String title=c.getString(1), body=c.getString(2), cat=c.getString(3);
            final boolean fav=c.getInt(4)==1;
            LinearLayout card=new LinearLayout(this); card.setOrientation(1); card.setPadding(10,10,10,12);
            card.setBackground(bg(Color.WHITE,22));
            card.setElevation(2);
            LinearLayout.LayoutParams cardp=new LinearLayout.LayoutParams(-1,-2); cardp.bottomMargin=14; list.addView(card,cardp);
            Postcard art=new Postcard(this,title,body,palettes[Math.abs(id)%palettes.length]);
            card.addView(art,new LinearLayout.LayoutParams(-1,178));
            LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(6,10,6,0);
            TextView label=text(cat,12,0xFF9A7180,false); row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            TextView heart=text(fav?"♥":"♡",25,pink,true); row.addView(heart);
            heart.setOnClickListener(v->{db.toggle(id);showCards(search.getText().toString());});
            TextView share=text("  Поделиться  ",13,pink,true); row.addView(share);
            share.setOnClickListener(v->{Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,title+"\n\n"+body+"\n\nС любовью ❤️");startActivity(Intent.createChooser(send,"Отправить открытку"));});
            card.addView(row); shown++;
        }
        c.close();
        if(shown==0) { TextView empty=text("Пока ничего не найдено 🌸",16,0xFF987783,false); empty.setPadding(8,30,8,30); list.addView(empty); }
    }

    class Postcard extends View {
        Paint p=new Paint(3); String heading, message; int color;
        Postcard(Context c,String h,String m,int col){super(c);heading=h;message=m;color=col;}
        protected void onDraw(Canvas canvas){
            super.onDraw(canvas); float w=getWidth(),h=getHeight();
            p.setShader(new LinearGradient(0,0,w,h,color,0xFFFFFAFC,Shader.TileMode.CLAMP));
            canvas.drawRoundRect(0,0,w,h,18,18,p);p.setShader(null);
            p.setColor(0x55C65A83); p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);
            canvas.drawRoundRect(9,9,w-9,h-9,15,15,p);p.setStyle(Paint.Style.FILL);
            for(int i=0;i<9;i++){float x=(i*83+27)%Math.max(1,(int)w);float y=(i*47+18)%Math.max(1,(int)h); flower(canvas,x,y, i%2==0?0x99D8799B:0x99E9A85F);}
            p.setTextAlign(Paint.Align.CENTER);p.setColor(0xFF754357);p.setTypeface(Typeface.create("serif",Typeface.BOLD));
            p.setTextSize(23);canvas.drawText("Для самой лучшей",w/2,h*.39f,p);
            canvas.drawText("мамы ❤️",w/2,h*.54f,p);
            p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(13);p.setColor(0xFF805E6C);
            String line=message.length()>55?message.substring(0,52)+"…":message;
            canvas.drawText(line,w/2,h*.69f,p);
        }
        void flower(Canvas c,float x,float y,int col){
            p.setColor(col);
            for(int i=0;i<5;i++){double a=i*Math.PI*2/5;c.drawCircle(x+(float)Math.cos(a)*7,y+(float)Math.sin(a)*7,5,p);}
            p.setColor(0xFFE7B85B);c.drawCircle(x,y,4,p);
        }
    }

    static class DB extends SQLiteOpenHelper {
        DB(Context c){super(c,"postcards.db",null,1);}
        public void onCreate(SQLiteDatabase d){
            d.execSQL("CREATE TABLE cards(id INTEGER PRIMARY KEY,title TEXT,body TEXT,category TEXT,favorite INTEGER DEFAULT 0)");
            String[] cats={"Любимой маме","Спасибо","С днём рождения","Доброе утро","Спокойной ночи","Скучаю","Просто так"};
            String[] titles={"Мамочка, с любовью","Самой родной","Спасибо за всё","Ты моё тепло","Обнимаю крепко","Моя дорогая мама","Счастья тебе"};
            String[] bodies={"Мамочка, спасибо за твою заботу, доброту и бесконечную любовь. Ты самое дорогое сокровище!","Пусть каждый день приносит тебе радость, улыбки, нежность и много счастливых мгновений.","Желаю тебе крепкого счастья, душевного тепла, исполнения желаний и чудесного настроения!","Ты делаешь мир добрее одним своим присутствием. Очень тебя люблю и ценю!","Пусть в твоём сердце всегда цветёт весна, а рядом будут любовь, забота и улыбки."};
            for(int i=0;i<10000;i++){
                String cat=cats[i%cats.length], title=titles[i%titles.length]+" №"+(i+1), body=bodies[i%bodies.length];
                android.content.ContentValues v=new android.content.ContentValues();v.put("id",i+1);v.put("title",title);v.put("body",body);v.put("category",cat);v.put("favorite",0);d.insert("cards",null,v);
            }
        }
        public void onUpgrade(SQLiteDatabase d,int o,int n){}
        Cursor find(String q,String cat,boolean onlyFav){
            String where="(title LIKE ? OR body LIKE ?)";
            ArrayList<String> args=new ArrayList<>();args.add("%"+q+"%");args.add("%"+q+"%");
            if(!cat.equals("Все")){where+=" AND category=?";args.add(cat);}
            if(onlyFav)where+=" AND favorite=1";
            return getReadableDatabase().rawQuery("SELECT id,title,body,category,favorite FROM cards WHERE "+where+" ORDER BY id DESC",args.toArray(new String[0]));
        }
        void toggle(int id){
            SQLiteDatabase d=getWritableDatabase();d.execSQL("UPDATE cards SET favorite=CASE favorite WHEN 1 THEN 0 ELSE 1 END WHERE id=?",new Object[]{id});
        }
    }
}
