package com.myvoiceai.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.Typeface;

public class EditorActivity extends Activity {
    private static final int PICK_MAIN=501, PICK_OVERLAY=502;
    private FrameLayout preview;
    private VideoView mainVideo, overlayVideo;
    private SeekBar timeline, opacity;
    private TextView timeLabel, status;
    private final Handler handler=new Handler();
    private Uri mainUri, overlayUri;
    private int trimIn=0, trimOut=0;
    private float overlayScale=0.55f, overlayAlpha=1f;
    private int overlayX=0, overlayY=0;
    private boolean syncing=false;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(10,13,25));
        getWindow().setNavigationBarColor(Color.rgb(10,13,25));
        build();
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD);return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private Button btn(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF263657));return b;}
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xFF0A0D19);
        LinearLayout root=column();root.setPadding(14,14,14,22);
        TextView title=text("MY VOICE AI STUDIO",22,Color.WHITE,true);title.setGravity(Gravity.CENTER);root.addView(title);
        TextView sub=text("VIDEO RECAP EDITOR  •  PROJECT PREVIEW",11,0xFF9EACCA,true);sub.setGravity(Gravity.CENTER);sub.setPadding(0,4,0,14);root.addView(sub);
        preview=new FrameLayout(this);preview.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,0,1);pp.height=getResources().getDisplayMetrics().widthPixels*9/16;root.addView(preview,pp);
        mainVideo=new VideoView(this);preview.addView(mainVideo,new FrameLayout.LayoutParams(-1,-1));
        overlayVideo=new VideoView(this);overlayVideo.setVisibility(View.GONE);
        FrameLayout.LayoutParams op=new FrameLayout.LayoutParams((int)(getResources().getDisplayMetrics().widthPixels*.48),(int)(getResources().getDisplayMetrics().widthPixels*.27),Gravity.CENTER);
        preview.addView(overlayVideo,op);
        TextView section=text("1. VIDEO / OVERLAY",15,0xFF83D9FF,true);section.setPadding(2,16,0,6);root.addView(section);
        LinearLayout row=new LinearLayout(this);row.setOrientation(0);
        Button importMain=btn("＋ မူရင်း Video");Button importOverlay=btn("＋ Overlay Video");
        row.addView(importMain,new LinearLayout.LayoutParams(0,52,1));row.addView(importOverlay,new LinearLayout.LayoutParams(0,52,1));root.addView(row);
        importMain.setOnClickListener(v->pick(PICK_MAIN));importOverlay.setOnClickListener(v->pick(PICK_OVERLAY));
        Button play=btn("▶  Play / Pause");root.addView(play,new LinearLayout.LayoutParams(-1,48));
        play.setOnClickListener(v->togglePlayback());
        TextView ts=text("2. TIMELINE",15,0xFF83D9FF,true);ts.setPadding(2,16,0,4);root.addView(ts);
        timeLabel=text("00:00.0 / 00:00.0",12,0xFFDCE5F7,false);root.addView(timeLabel);
        timeline=new SeekBar(this);root.addView(timeline);
        timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){if(u&&mainVideo!=null){mainVideo.seekTo(p);if(overlayVideo.getVisibility()==View.VISIBLE)overlayVideo.seekTo(p);updateTime();}}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        LinearLayout marks=new LinearLayout(this);
        Button in=btn("Set IN");Button out=btn("Set OUT");Button reset=btn("Reset Trim");
        marks.addView(in,new LinearLayout.LayoutParams(0,48,1));marks.addView(out,new LinearLayout.LayoutParams(0,48,1));marks.addView(reset,new LinearLayout.LayoutParams(0,48,1));root.addView(marks);
        in.setOnClickListener(v->{if(mainVideo!=null){trimIn=mainVideo.getCurrentPosition();status.setText("Trim IN: "+fmt(trimIn));}});
        out.setOnClickListener(v->{if(mainVideo!=null){trimOut=mainVideo.getCurrentPosition();status.setText("Trim OUT: "+fmt(trimOut));}});
        reset.setOnClickListener(v->{trimIn=0;trimOut=0;status.setText("Trim marks reset.");});
        TextView ov=text("3. OVERLAY CONTROL",15,0xFF83D9FF,true);ov.setPadding(2,16,0,4);root.addView(ov);
        TextView ol=text("Opacity",12,0xFFDCE5F7,false);root.addView(ol);
        opacity=new SeekBar(this);opacity.setMax(100);opacity.setProgress(100);root.addView(opacity);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){overlayAlpha=p/100f;overlayVideo.setAlpha(overlayAlpha);}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}
        });
        LinearLayout sizeRow=new LinearLayout(this);
        Button smaller=btn("− Size");Button bigger=btn("+ Size");
        sizeRow.addView(smaller,new LinearLayout.LayoutParams(0,46,1));sizeRow.addView(bigger,new LinearLayout.LayoutParams(0,46,1));root.addView(sizeRow);
        smaller.setOnClickListener(v->resizeOverlay(.9f));bigger.setOnClickListener(v->resizeOverlay(1.1f));
        LinearLayout move1=new LinearLayout(this),move2=new LinearLayout(this);
        Button left=btn("←");Button right=btn("→");Button up=btn("↑");Button down=btn("↓");
        move1.addView(left,new LinearLayout.LayoutParams(0,44,1));move1.addView(right,new LinearLayout.LayoutParams(0,44,1));
        move2.addView(up,new LinearLayout.LayoutParams(0,44,1));move2.addView(down,new LinearLayout.LayoutParams(0,44,1));
        root.addView(move1);root.addView(move2);
        left.setOnClickListener(v->move(-12,0));right.setOnClickListener(v->move(12,0));up.setOnClickListener(v->move(0,-12));down.setOnClickListener(v->move(0,12));
        status=text("Video ကိုရွေးပြီး Preview စတင်ပါ။ ဤအဆင့်သည် Editor အခြေခံ Preview ဖြစ်သည်။",12,0xFFB8C6E3,false);status.setPadding(3,14,3,0);root.addView(status);
        Button back=btn("← TTS Studio သို့ပြန်မယ်");root.addView(back,new LinearLayout.LayoutParams(-1,48));back.setOnClickListener(v->finish());
        scroll.addView(root);setContentView(scroll);
        handler.post(tick);
    }
    private void pick(int code){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("video/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,code);}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null)return;Uri u=d.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        if(r==PICK_MAIN){mainUri=u;mainVideo.setVideoURI(u);mainVideo.setOnPreparedListener(mp->{int dur=mainVideo.getDuration();timeline.setMax(Math.max(1,dur));trimOut=dur;updateTime();status.setText("မူရင်း Video ဖွင့်ရန် Play ကိုနှိပ်ပါ။");});}
        else if(r==PICK_OVERLAY){overlayUri=u;overlayVideo.setVideoURI(u);overlayVideo.setVisibility(View.VISIBLE);overlayVideo.setOnPreparedListener(mp->{mp.setVolume(0f,0f);overlayVideo.seekTo(mainVideo==null?0:mainVideo.getCurrentPosition());overlayVideo.start();overlayVideo.pause();overlayVideo.setAlpha(overlayAlpha);status.setText("Overlay ထည့်ပြီးပါပြီ။ Size / Move / Opacity ချိန်နိုင်သည်။");});}
    }
    private void togglePlayback(){if(mainUri==null){status.setText("အရင်ဆုံး မူရင်း Video ကိုရွေးပါ။");return;}if(mainVideo.isPlaying()){mainVideo.pause();if(overlayVideo.isPlaying())overlayVideo.pause();}else{int p=mainVideo.getCurrentPosition();if(trimOut>trimIn&&p>=trimOut)mainVideo.seekTo(trimIn);mainVideo.start();if(overlayUri!=null){overlayVideo.seekTo(mainVideo.getCurrentPosition());overlayVideo.start();}}}
    private void resizeOverlay(float f){overlayScale=Math.max(.2f,Math.min(1.5f,overlayScale*f));FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)overlayVideo.getLayoutParams();p.width=(int)(getResources().getDisplayMetrics().widthPixels*.48*overlayScale/.55f);p.height=(int)(p.width*9f/16f);overlayVideo.setLayoutParams(p);}
    private void move(int x,int y){overlayX+=x;overlayY+=y;overlayVideo.setTranslationX(overlayX);overlayVideo.setTranslationY(overlayY);}
    private String fmt(int ms){return String.format(java.util.Locale.US,"%02d:%04.1f",ms/60000,(ms%60000)/1000f);}
    private void updateTime(){if(mainVideo!=null&&mainUri!=null){int p=mainVideo.getCurrentPosition(),d=mainVideo.getDuration();if(!syncing)timeline.setProgress(p);timeLabel.setText(fmt(p)+" / "+fmt(d));}}
    private final Runnable tick=new Runnable(){public void run(){updateTime();if(mainVideo!=null&&mainVideo.isPlaying()&&trimOut>trimIn&&mainVideo.getCurrentPosition()>=trimOut){mainVideo.pause();if(overlayVideo.isPlaying())overlayVideo.pause();}handler.postDelayed(this,150);}};
    @Override protected void onDestroy(){handler.removeCallbacks(tick);if(mainVideo!=null)mainVideo.stopPlayback();if(overlayVideo!=null)overlayVideo.stopPlayback();super.onDestroy();}
}
