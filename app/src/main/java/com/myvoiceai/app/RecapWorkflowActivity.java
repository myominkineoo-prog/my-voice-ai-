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
import android.view.MotionEvent;
import android.widget.AdapterView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class RecapWorkflowActivity extends Activity {
    private static final int PICK_VIDEO=710, PICK_SRT=711;
    private Uri videoUri;
    private TextView videoName, status;
    private VideoView preview;
    private FrameLayout previewFrame;
    private TextView captionOverlay, cueStatus;
    private EditText cueEditor;
    private Spinner srtFilter;
    private ListView cueList;
    private ArrayList<Cue> allCues=new ArrayList<>(), visibleCues=new ArrayList<>();
    private ArrayAdapter<String> cueAdapter;
    private int selectedCue=-1;
    private float dragX,dragY,startX,startY;
    private static class Cue { String time,text; Cue(String t,String x){time=t;text=x;} }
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
        previewFrame=new FrameLayout(this);previewFrame.setBackgroundColor(Color.BLACK);
        preview=new VideoView(this);preview.setBackgroundColor(Color.BLACK);
        previewFrame.addView(preview,new FrameLayout.LayoutParams(-1,-1));
        captionOverlay=txt("Subtitle Preview",18,Color.WHITE,true);
        captionOverlay.setGravity(Gravity.CENTER);captionOverlay.setPadding(12,8,12,8);
        captionOverlay.setBackground(shape(0xCC000000,8,0));
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        cp.setMargins(12,12,12,18);previewFrame.addView(captionOverlay,cp);
        captionOverlay.setOnTouchListener((v,event)->{
            switch(event.getAction()){
                case MotionEvent.ACTION_DOWN: dragX=event.getRawX();dragY=event.getRawY();startX=captionOverlay.getTranslationX();startY=captionOverlay.getTranslationY();return true;
                case MotionEvent.ACTION_MOVE: captionOverlay.setTranslationX(startX+event.getRawX()-dragX);captionOverlay.setTranslationY(startY+event.getRawY()-dragY);return true;
                case MotionEvent.ACTION_UP:return true;
            }return true;
        });
        LinearLayout thumbTools=new LinearLayout(this);thumbTools.setOrientation(0);thumbTools.setGravity(Gravity.CENTER_VERTICAL);
        int thumbHeight=(int)(getResources().getDisplayMetrics().widthPixels*.48);
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(0,thumbHeight,7f);thumbTools.addView(previewFrame,vp);
        ScrollView quickPanel=new ScrollView(this);quickPanel.setVerticalScrollBarEnabled(true);
        LinearLayout quickColumn=column();quickColumn.setPadding(5,3,5,3);
        Button pick=button("＋ Video",0xFF2869C7),quickSrt=button("＋ SRT",0xFF267A68),quickPlay=button("▶ Play",0xFF344665);
        for(Button q:new Button[]{pick,quickSrt,quickPlay}){q.setTextSize(12);q.setMinHeight(54);q.setMinimumHeight(54);q.setPadding(3,3,3,3);q.setTextColor(Color.WHITE);q.setTypeface(null,Typeface.BOLD);LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(-1,-2);qp.bottomMargin=7;quickColumn.addView(q,qp);}
        pick.setOnClickListener(v->pickVideo());quickSrt.setOnClickListener(v->pickSrt());
        quickPlay.setOnClickListener(v->{if(preview.isPlaying())preview.pause();else preview.start();});
        quickPanel.addView(quickColumn);LinearLayout.LayoutParams qpp=new LinearLayout.LayoutParams(0,thumbHeight,4f);thumbTools.addView(quickPanel,qpp);
        vp.bottomMargin=10;videoCard.addView(thumbTools);
        videoName=txt("Video မရွေးရသေးပါ",13,0xFFD3DDF0,false);videoCard.addView(videoName);
        gap(videoCard,8);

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
        bgColor.setOnItemSelectedListener(new SimpleSelectListener(pos->{if(captionOverlay!=null)captionOverlay.setBackground(shape(bgColors[pos],12,0xFF60789F));}));
        textColor.setOnItemSelectedListener(new SimpleSelectListener(pos->{if(captionOverlay!=null)captionOverlay.setTextColor(fgColors[pos]);}));
        fontStyle.setOnItemSelectedListener(new SimpleSelectListener(pos->{if(captionOverlay!=null)captionOverlay.setTypeface(Typeface.create(fontValues[pos],Typeface.BOLD));}));
        heading(subCard,"04  •  SRT တစ်ကြောင်းချင်း ပြင်ဆင်ရန်");
        Button importSrt=button("＋  SRT ဖိုင်ထည့်မယ်",0xFF2869C7);subCard.addView(importSrt);
        importSrt.setOnClickListener(v->pickSrt());
        srtFilter=spinner(new String[]{"မြန်မာသီးသန့်","English သီးသန့်","မြန်မာ + English"});field(subCard,"ပြသမည့် Subtitle ဘာသာစကား",srtFilter);
        srtFilter.setOnItemSelectedListener(new SimpleSelectListener(pos->filterCues()));
        cueList=new ListView(this);cueList.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        subCard.addView(cueList,new LinearLayout.LayoutParams(-1,190));
        cueList.setOnItemClickListener((parent,view,pos,id)->selectCue(pos));
        cueEditor=new EditText(this);cueEditor.setTextColor(Color.WHITE);cueEditor.setHintTextColor(0xFF9DB2D8);
        cueEditor.setHint("ရွေးထားသော SRT စာကြောင်းကို ဒီမှာပြင်ပါ");cueEditor.setMinLines(2);cueEditor.setGravity(Gravity.TOP);
        cueEditor.setBackground(shape(0xFF263653,10,0xFF536A90));subCard.addView(cueEditor);
        Button saveCue=button("ရွေးထားသော စာကြောင်းကို သိမ်းမယ်",0xFF267A68);subCard.addView(saveCue);
        saveCue.setOnClickListener(v->saveCue());
        cueStatus=txt("SRT ဖိုင်မထည့်ရသေးပါ။ စာတန်းကို Preview ပေါ်မှာ လက်နဲ့ဆွဲရွှေ့နိုင်သည်။",12,0xFFFFD180,false);cueStatus.setPadding(2,8,2,4);subCard.addView(cueStatus);

        LinearLayout videoCard2=card(page);heading(videoCard2,"05  •  Video Output");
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

        LinearLayout runCard=card(page);heading(runCard,"06  •  အလိုအလျောက်ဖန်တီးမှု");
        TextView explain=txt("Video ကို AI နဲ့စစ်ဆေးပြီး Recap → TTS → အသံနဲ့ကိုက်ညီတဲ့ SRT → Final MP4 အဖြစ် ထုတ်ပေးမယ့် Workflow",14,0xFFD5E0F2,false);
        explain.setLineSpacing(3,1f);runCard.addView(explain);
        gap(runCard,12);
        generate=button("⚡  ONE CLICK GENERATE",0xFF7B45D6);runCard.addView(generate);
        status=txt("Video ရွေးပြီး Output ပုံစံသတ်မှတ်ပါ။",13,0xFFFFD180,false);status.setPadding(3,12,3,0);runCard.addView(status);
        generate.setOnClickListener(v->startGeneration());

        Button editor=button("Advanced Video Editor",0xFF344665);
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,56);ep.topMargin=2;page.addView(editor,ep);
        editor.setOnClickListener(v->startActivity(new Intent(this,EditorActivity.class)));
        // Keep the video preview card visible; put all remaining settings and action buttons
        // inside the independently scrollable panel beside the thumbnail.
        while(page.getChildCount()>3){
            View control=page.getChildAt(3);
            page.removeViewAt(3);
            LinearLayout.LayoutParams controlParams=new LinearLayout.LayoutParams(-1,-2);
            controlParams.bottomMargin=8;
            quickColumn.addView(control,controlParams);
        }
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
        super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null)return;
        if(r==PICK_SRT){try{getContentResolver().takePersistableUriPermission(d.getData(),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}loadSrt(d.getData());return;}
        if(r!=PICK_VIDEO)return;
        videoUri=d.getData();try{getContentResolver().takePersistableUriPermission(videoUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        String name="ရွေးထားသော Video";try(Cursor cur=getContentResolver().query(videoUri,null,null,null,null)){
            if(cur!=null&&cur.moveToFirst()){int i=cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)name=cur.getString(i);}
        }catch(Exception ignored){}
        videoName.setText("✓  "+name);preview.setVideoURI(videoUri);
        preview.setOnPreparedListener(mp->{mp.setVolume(0,0);preview.seekTo(1);preview.start();preview.postDelayed(()->{try{if(preview.isPlaying())preview.pause();}catch(Exception ignored){}},450);status.setText("Video Preview အဆင်သင့်ဖြစ်ပါပြီ။ Play ကိုနှိပ်ပြီး ကြည့်နိုင်ပါပြီ။");});
        preview.setOnCompletionListener(mp->preview.seekTo(1));
    }
    private void pickSrt(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i,PICK_SRT);
    }
    private void loadSrt(Uri uri){
        try{
            StringBuilder raw=new StringBuilder();
            InputStream in=getContentResolver().openInputStream(uri);
            BufferedReader br=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            String line;while((line=br.readLine())!=null)raw.append(line).append("\n");br.close();
            allCues.clear();
            String[] blocks=raw.toString().replace("\r","").split("\n\\s*\n");
            for(String block:blocks){
                String[] lines=block.split("\n");String time="";StringBuilder body=new StringBuilder();
                for(String x:lines){String z=x.trim();if(z.contains("-->"))time=z;else if(!z.isEmpty()&&!z.matches("\\d+")){if(body.length()>0)body.append("\n");body.append(z);}}
                if(!time.isEmpty()&&body.length()>0)allCues.add(new Cue(time,body.toString()));
            }
            selectedCue=-1;filterCues();cueStatus.setText("SRT "+allCues.size()+" ကြောင်း ဖတ်ပြီးပါပြီ။ စာကြောင်းတစ်ခုချင်း ရွေးပြင်နိုင်သည်။");
        }catch(Exception e){cueStatus.setText("SRT ဖတ်မရပါ။ UTF-8 .srt ဖိုင်ကို ရွေးပါ။");}
    }
    private String filteredText(String text,int mode){
        String[] lines=text.split("\n");StringBuilder out=new StringBuilder();
        for(String line:lines){
            boolean burmese=line.matches(".*[\\u1000-\\u109F\\uAA60-\\uAA7F].*");
            if(mode==0&&!burmese)continue;if(mode==1&&burmese)continue;
            if(out.length()>0)out.append("\n");out.append(line);
        }
        return out.length()==0?text:out.toString();
    }
    private void filterCues(){
        if(cueList==null||srtFilter==null)return;
        int mode=srtFilter.getSelectedItemPosition();visibleCues.clear();ArrayList<String> labels=new ArrayList<>();
        for(Cue cue:allCues){String shown=filteredText(cue.text,mode);if(mode==2||!shown.equals(cue.text)||containsLanguage(cue.text,mode)){visibleCues.add(cue);labels.add(cue.time+"\n"+shown);}}
        cueAdapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,labels);cueList.setAdapter(cueAdapter);
        if(visibleCues.isEmpty())cueStatus.setText("ရွေးထားသော ဘာသာစကားနဲ့ ကိုက်ညီသည့် စာကြောင်း မတွေ့ပါ။");
    }
    private boolean containsLanguage(String text,int mode){
        boolean burmese=text.matches("(?s).*[\\u1000-\\u109F\\uAA60-\\uAA7F].*");
        return mode==0?burmese:mode==1?!burmese:true;
    }
    private void selectCue(int pos){
        if(pos<0||pos>=visibleCues.size())return;selectedCue=allCues.indexOf(visibleCues.get(pos));
        Cue cue=visibleCues.get(pos);String shown=filteredText(cue.text,srtFilter.getSelectedItemPosition());
        cueEditor.setText(shown);captionOverlay.setText(shown);cueStatus.setText("ရွေးထားသည်: "+cue.time);
    }
    private void saveCue(){
        if(selectedCue<0||selectedCue>=allCues.size()){cueStatus.setText("အရင်ဆုံး SRT စာကြောင်းတစ်ခု ရွေးပါ။");return;}
        allCues.get(selectedCue).text=cueEditor.getText().toString().trim();
        captionOverlay.setText(allCues.get(selectedCue).text);filterCues();cueStatus.setText("ရွေးထားသော SRT စာကြောင်းကို ပြင်ဆင်ပြီးပါပြီ။");
    }
    private void startGeneration(){
        if(videoUri==null){status.setText("အရင်ဆုံး မူရင်း Video ကိုရွေးပါ။");return;}
        status.setText("ရွေးချယ်မှုများ အဆင်သင့်ဖြစ်ပါပြီ။ AI Cloud Processing Service မချိတ်ဆက်ရသေးသောကြောင့် Recap / TTS / SRT / MP4 ကို ယခုမထုတ်နိုင်သေးပါ။");
        Toast.makeText(this,"AI Cloud Service ချိတ်ဆက်ပြီးမှ One Click Generate အလုပ်လုပ်ပါမည်။",Toast.LENGTH_LONG).show();
    }
}
