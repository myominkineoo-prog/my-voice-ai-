package com.myvoiceai.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.database.Cursor;
import android.provider.OpenableColumns;

public class RecapWorkflowActivity extends Activity {
    private static final int PICK_VIDEO=710;
    private Uri videoUri;
    private TextView videoName, status;
    private VideoView preview;
    private Spinner recapLang, srtLang, ttsLang, bgColor, fontStyle, textColor, resolution, aspect;
    private SeekBar zoom;
    private TextView zoomValue;
    private Button generate;

    private int[] bgColors={0xCC000000,0xCCFFFFFF,0xCC173B68,0xCC6A1B9A,0xCC8B1E2D,0x00000000};
    private int[] fgColors={Color.WHITE,Color.BLACK,0xFFFFD54F,0xFF80DEEA,0xFFFF8A80};
    private String[] bgNames={"အနက်ရောင်","အဖြူရောင်","အပြာရောင်","ခရမ်းရောင်","အနီရောင်","Background မပါ"};
    private String[] fgNames={"အဖြူ","အနက်","ရွှေရောင်","အပြာနု","ပန်းရောင်"};
    private String[] fontNames={"မြန်မာ/English Sans","Serif","Monospace","Sans Condensed","Sans Black"};
    private String[] fontValues={"sans-serif","serif","monospace","sans-serif-condensed","sans-serif-black"};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFF10172C);
        getWindow().setNavigationBarColor(0xFF10172C);
        build();
    }
    private GradientDrawable shape(int color,int radius,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);
        if(stroke!=0)d.setStroke(1,stroke);return d;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView txt(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD);return t;
    }
    private Button button(String s,int color){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);
        b.setMinHeight(56);b.setMinimumHeight(56);b.setTextColor(Color.WHITE);
        b.setTypeface(null,Typeface.BOLD);b.setBackground(shape(color,16,0));return b;
    }
    private void gap(LinearLayout p,int h){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,h));}
    private void heading(LinearLayout p,String s){TextView t=txt(s,16,0xFF8ADFFF,true);t.setPadding(2,16,2,8);p.addView(t);}
    private LinearLayout card(LinearLayout parent){
        LinearLayout c=column();c.setPadding(16,12,16,16);
        c.setBackground(shape(0xFF19243D,20,0xFF30476D));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=14;
        parent.addView(c,lp);return c;
    }
    private void field(LinearLayout p,String title,View control){
        TextView l=txt(title,14,0xFFE1E9F7,true);l.setPadding(2,10,2,5);p.addView(l);
        p.addView(control,new LinearLayout.LayoutParams(-1,-2));
    }
    private Spinner spinner(String[] items){
        Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,items);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);
        s.setBackgroundTintList(ColorStateList.valueOf(0xFF9CB7E6));return s;
    }
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
        scroll.setBackgroundColor(0xFF10172C);
        LinearLayout page=column();page.setPadding(20,18,20,30);
        TextView title=txt("MY VOICE AI",25,Color.WHITE,true);title.setGravity(Gravity.CENTER);page.addView(title);
        TextView sub=txt("ONE-CLICK MOVIE RECAP",12,0xFF9DB2D8,true);sub.setGravity(Gravity.CENTER);sub.setPadding(0,5,0,18);page.addView(sub);

        LinearLayout videoCard=card(page);
        heading(videoCard,"01  •  မူရင်း Video");
        preview=new VideoView(this);preview.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,(int)(getResources().getDisplayMetrics().widthPixels*.48));
        vp.bottomMargin=10;videoCard.addView(preview,vp);
        videoName=txt("Video မရွေးရသေးပါ",13,0xFFD3DDF0,false);videoCard.addView(videoName);
        gap(videoCard,8);
        Button pick=button("＋  Video ရွေးမယ်",0xFF2869C7);videoCard.addView(pick);
        pick.setOnClickListener(v->pickVideo());

        LinearLayout langCard=card(page);heading(langCard,"02  •  ဘာသာစကားရွေးချယ်မှု");
        String[] langs={"မြန်မာ","English","မြန်မာ + English"};
        recapLang=spinner(langs);srtLang=spinner(langs);ttsLang=spinner(langs);
        field(langCard,"Recap ဘာသာစကား",recapLang);
        field(langCard,"SRT Subtitle ဘာသာစကား",srtLang);
        field(langCard,"TTS အသံဘာသာစကား",ttsLang);

        LinearLayout subCard=card(page);heading(subCard,"03  •  Subtitle ဒီဇိုင်း");
        bgColor=spinner(bgNames);textColor=spinner(fgNames);fontStyle=spinner(fontNames);
        field(subCard,"စာတန်း Background အရောင်",bgColor);
        field(subCard,"စာလုံးအရောင်",textColor);
        field(subCard,"Font စတိုင်",fontStyle);
        TextView previewCaption=txt("Subtitle နမူနာ  •  မြန်မာ / English",18,Color.WHITE,true);
        previewCaption.setGravity(Gravity.CENTER);previewCaption.setPadding(10,12,10,12);
        previewCaption.setBackground(shape(bgColors[0],12,0xFF60789F));subCard.addView(previewCaption);
        bgColor.setOnItemSelectedListener(new SimpleSelectListener(pos->previewCaption.setBackground(shape(bgColors[pos],12,0xFF60789F))));
        textColor.setOnItemSelectedListener(new SimpleSelectListener(pos->previewCaption.setTextColor(fgColors[pos])));
        fontStyle.setOnItemSelectedListener(new SimpleSelectListener(pos->previewCaption.setTypeface(Typeface.create(fontValues[pos],Typeface.BOLD))));

        LinearLayout videoCard2=card(page);heading(videoCard2,"04  •  Video Output");
        resolution=spinner(new String[]{"720p HD","1080p Full HD","1440p 2K","2160p 4K"});
        aspect=spinner(new String[]{"9:16  •  TikTok / Reels / Shorts","16:9  •  YouTube","1:1  •  Square"});
        field(videoCard2,"Resolution",resolution);
        field(videoCard2,"Video Form",aspect);
        TextView z=txt("Zoom: 100%",14,0xFFE1E9F7,true);videoCard2.addView(z);zoomValue=z;
        zoom=new SeekBar(this);zoom.setMax(150);zoom.setProgress(50);videoCard2.addView(zoom);
        zoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){zoomValue.setText("Zoom: "+(50+p)+"%");}
            public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}
        });

        LinearLayout runCard=card(page);heading(runCard,"05  •  အလိုအလျောက်ဖန်တီးမှု");
        TextView explain=txt("Video ကို AI နဲ့စစ်ဆေးပြီး Recap → TTS → အသံနဲ့ကိုက်ညီတဲ့ SRT → Final MP4 အဖြစ် ထုတ်ပေးမယ့် Workflow",14,0xFFD5E0F2,false);
        explain.setLineSpacing(3,1f);runCard.addView(explain);
        gap(runCard,12);
        generate=button("⚡  ONE CLICK GENERATE",0xFF7B45D6);runCard.addView(generate);
        status=txt("Video ရွေးပြီး Output ပုံစံသတ်မှတ်ပါ။",13,0xFFFFD180,false);status.setPadding(3,12,3,0);runCard.addView(status);
        generate.setOnClickListener(v->startGeneration());

        Button editor=button("Advanced Video Editor",0xFF344665);
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,56);ep.topMargin=2;page.addView(editor,ep);
        editor.setOnClickListener(v->startActivity(new Intent(this,EditorActivity.class)));
        scroll.addView(page);setContentView(scroll);
    }
    private interface Selected{void onSelected(int p);}
    private class SimpleSelectListener implements android.widget.AdapterView.OnItemSelectedListener{
        private final Selected callback;SimpleSelectListener(Selected c){callback=c;}
        public void onNothingSelected(android.widget.AdapterView<?> p){}
        public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){callback.onSelected(pos);}
    }
    private void pickVideo(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("video/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i,PICK_VIDEO);
    }
    @Override protected void onActivityResult(int r,int c,Intent d){
        super.onActivityResult(r,c,d);if(r!=PICK_VIDEO||c!=RESULT_OK||d==null||d.getData()==null)return;
        videoUri=d.getData();try{getContentResolver().takePersistableUriPermission(videoUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        String name="ရွေးထားသော Video";try(Cursor cur=getContentResolver().query(videoUri,null,null,null,null)){
            if(cur!=null&&cur.moveToFirst()){int i=cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)name=cur.getString(i);}
        }catch(Exception ignored){}
        videoName.setText("✓  "+name);preview.setVideoURI(videoUri);
        preview.setOnPreparedListener(mp->{mp.setVolume(0,0);preview.seekTo(1);status.setText("Video အဆင်သင့်ဖြစ်ပါပြီ။ Output ကိုရွေးပါ။");});
        preview.setOnCompletionListener(mp->preview.seekTo(1));
    }
    private void startGeneration(){
        if(videoUri==null){status.setText("အရင်ဆုံး မူရင်း Video ကိုရွေးပါ။");return;}
        status.setText("ရွေးချယ်မှုများ အဆင်သင့်ဖြစ်ပါပြီ။ AI Cloud Processing Service မချိတ်ဆက်ရသေးသောကြောင့် Recap / TTS / SRT / MP4 ကို ယခုမထုတ်နိုင်သေးပါ။");
        Toast.makeText(this,"AI Cloud Service ချိတ်ဆက်ပြီးမှ One Click Generate အလုပ်လုပ်ပါမည်။",Toast.LENGTH_LONG).show();
    }
}
