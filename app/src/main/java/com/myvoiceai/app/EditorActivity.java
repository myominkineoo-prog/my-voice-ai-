package com.myvoiceai.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import java.util.ArrayList;

public class EditorActivity extends Activity {
    private static final int PICK_MAIN=501, PICK_OVERLAY_BASE=520;
    private FrameLayout preview;
    private Layer mainLayer;
    private final ArrayList<Layer> overlays=new ArrayList<>();
    private int selectedOverlay=-1;
    private SeekBar timeline, mainBlur, overlayBlur, opacity;
    private TextView timeLabel,status,mainBlurLabel,overlayBlurLabel,opacityLabel,layerLabel;
    private Spinner layerPicker;
    private final Handler handler=new Handler();
    private int trimIn=0,trimOut=0;
    private boolean userSeeking=false;

    private class Layer implements TextureView.SurfaceTextureListener {
        Uri uri; TextureView view; MediaPlayer player; Surface surface;
        String name; boolean isMain; float blur=0,alpha=1f,scale=.55f;
        int x=0,y=0,duration=0; boolean prepared=false;
        Layer(Uri u,String n,boolean main){uri=u;name=n;isMain=main;view=new TextureView(EditorActivity.this);view.setSurfaceTextureListener(this);}
        public void onSurfaceTextureAvailable(SurfaceTexture st,int w,int h){
            try{
                surface=new Surface(st);player=new MediaPlayer();player.setDataSource(EditorActivity.this,uri);
                player.setSurface(surface);player.setLooping(false);
                if(!isMain)player.setVolume(0f,0f);
                player.setOnPreparedListener(mp->{prepared=true;duration=mp.getDuration();if(isMain){timeline.setMax(Math.max(1,duration));trimOut=duration;status.setText("မူရင်း Video အဆင်သင့်ဖြစ်ပါပြီ။");}else{status.setText(name+" Overlay အဆင်သင့်ဖြစ်ပါပြီ။");}applyLayer(this);mp.setOnInfoListener((p,what,extra)->{if(what==MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START){try{p.pause();}catch(Exception ignored){}return true;}return false;});try{mp.seekTo(1);mp.start();}catch(Exception ignored){}});
                player.setOnErrorListener((mp,what,extra)->{status.setText(name+" ဖွင့်မရပါ။ အခြား Video ဖိုင်ရွေးကြည့်ပါ။");return true;});
                player.prepareAsync();
            }catch(Exception e){status.setText(name+" ဖွင့်ရာတွင် အမှားဖြစ်နေပါသည်။");}
        }
        public void onSurfaceTextureSizeChanged(SurfaceTexture st,int w,int h){}
        public boolean onSurfaceTextureDestroyed(SurfaceTexture st){release();return true;}
        public void onSurfaceTextureUpdated(SurfaceTexture st){}
        void release(){if(player!=null){try{player.stop();}catch(Exception ignored){}player.release();player=null;}if(surface!=null){surface.release();surface=null;}prepared=false;}
        int position(){return player!=null&&prepared?player.getCurrentPosition():0;}
        void seek(int p){if(player!=null&&prepared)try{player.seekTo(Math.max(0,p));}catch(Exception ignored){}}
        void play(){if(player!=null&&prepared)try{player.start();}catch(Exception ignored){}}
        void pause(){if(player!=null&&prepared)try{player.pause();}catch(Exception ignored){}}
        boolean playing(){return player!=null&&prepared&&player.isPlaying();}
    }

    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().setStatusBarColor(0xFF0A0D19);getWindow().setNavigationBarColor(0xFF0A0D19);build();
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private Button btn(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(14);b.setMinHeight(52);b.setMinimumHeight(52);b.setTextColor(Color.WHITE);b.setTypeface(null,Typeface.BOLD);GradientDrawable bg=new GradientDrawable();bg.setColor(0xFF315080);bg.setCornerRadius(18);b.setBackground(bg);return b;}
    private void heading(LinearLayout root,String s){TextView t=text(s,15,0xFF83D9FF,true);t.setPadding(2,16,0,6);root.addView(t);}
    private LinearLayout buttonRow(LinearLayout root,Button a,Button b){LinearLayout r=new LinearLayout(this);r.setOrientation(0);r.setGravity(Gravity.CENTER);LinearLayout.LayoutParams x=new LinearLayout.LayoutParams(0,-2,1);x.setMargins(4,4,4,4);r.addView(a,x);LinearLayout.LayoutParams y=new LinearLayout.LayoutParams(0,-2,1);y.setMargins(4,4,4,4);r.addView(b,y);root.addView(r);return r;}
    private void slider(LinearLayout root,String label,SeekBar bar){TextView t=text(label,13,0xFFDCE5F7,false);root.addView(t);root.addView(bar,new LinearLayout.LayoutParams(-1,-2));}
    private void build(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xFF0A0D19);scroll.setClipToPadding(false);
        LinearLayout root=column();root.setPadding(18,16,18,28);
        TextView title=text("MY VOICE AI STUDIO",22,Color.WHITE,true);title.setGravity(Gravity.CENTER);root.addView(title);
        TextView sub=text("MULTI-LAYER VIDEO EDITOR",12,0xFF9EACCA,true);sub.setGravity(Gravity.CENTER);sub.setPadding(0,4,0,14);root.addView(sub);
        int width=getResources().getDisplayMetrics().widthPixels;
        int previewWidth=(int)((width-36*getResources().getDisplayMetrics().density)*.60f);
        int thumbHeight=previewWidth*9/16;
        LinearLayout previewRow=new LinearLayout(this);previewRow.setOrientation(0);previewRow.setGravity(Gravity.CENTER_VERTICAL);
        preview=new FrameLayout(this);preview.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(0,thumbHeight,6f);previewRow.addView(preview,vp);
        ScrollView sideTools=new ScrollView(this);sideTools.setFillViewport(false);sideTools.setVerticalScrollBarEnabled(true);
        LinearLayout toolColumn=column();toolColumn.setPadding(5,4,5,4);toolColumn.setGravity(Gravity.TOP);
        Button quickMain=btn("＋ Video");Button quickOverlay=btn("＋ Overlay");Button quickPlay=btn("▶ Play");
        Button quickTrimIn=btn("IN");Button quickTrimOut=btn("OUT");
        for(Button q:new Button[]{quickMain,quickOverlay,quickPlay,quickTrimIn,quickTrimOut}){q.setTextSize(12);q.setMinHeight(52);q.setMinimumHeight(52);q.setPadding(3,3,3,3);q.setTextColor(Color.WHITE);q.setTypeface(null,Typeface.BOLD);LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(-1,-2);qp.bottomMargin=5;toolColumn.addView(q,qp);}
        quickMain.setOnClickListener(v->pick(PICK_MAIN));quickOverlay.setOnClickListener(v->pick(PICK_OVERLAY_BASE+overlays.size()));
        quickPlay.setOnClickListener(v->togglePlayback());
        quickTrimIn.setOnClickListener(v->{if(mainLayer!=null){trimIn=mainLayer.position();status.setText("Trim IN: "+fmt(trimIn));}});
        quickTrimOut.setOnClickListener(v->{if(mainLayer!=null){trimOut=mainLayer.position();status.setText("Trim OUT: "+fmt(trimOut));}});
        sideTools.addView(toolColumn);LinearLayout.LayoutParams stp=new LinearLayout.LayoutParams(0,thumbHeight,4f);previewRow.addView(sideTools,stp);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,thumbHeight);pp.setMargins(0,0,0,8);root.addView(previewRow,pp);
        heading(root,"01. VIDEO LAYERS");
        Button importMain=btn("＋ မူရင်း Video ထည့်မယ်");
        root.addView(importMain);importMain.setOnClickListener(v->pick(PICK_MAIN));
        Button addOverlay=btn("＋ Overlay Video ထပ်ထည့်မယ်");
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=8;root.addView(addOverlay,ap);
        addOverlay.setOnClickListener(v->pick(PICK_OVERLAY_BASE+overlays.size()));
        TextView layerTitle=text("Overlay အလွှာရွေးရန်",13,0xFFDCE5F7,false);layerTitle.setPadding(2,12,2,4);root.addView(layerTitle);
        layerPicker=new Spinner(this);root.addView(layerPicker,new LinearLayout.LayoutParams(-1,50));
        layerPicker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){selectedOverlay=pos-1;refreshLayerControls();}
        });
        Button remove=btn("ရွေးထားသော Overlay ဖယ်မယ်");LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=7;root.addView(remove,rp);
        remove.setOnClickListener(v->removeSelectedOverlay());

        heading(root,"02. PLAYBACK & TIMELINE");
        Button play=btn("▶  Play / Pause");root.addView(play);play.setOnClickListener(v->togglePlayback());
        timeLabel=text("00:00.0 / 00:00.0",12,0xFFDCE5F7,false);timeLabel.setPadding(2,6,2,0);root.addView(timeLabel);
        timeline=new SeekBar(this);root.addView(timeline);
        timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){if(u){userSeeking=true;seekAll(p);updateTime();}}
            public void onStartTrackingTouch(SeekBar s){userSeeking=true;}
            public void onStopTrackingTouch(SeekBar s){userSeeking=false;}
        });
        LinearLayout trim= new LinearLayout(this);trim.setOrientation(0);
        Button in=btn("Set IN"),out=btn("Set OUT"),reset=btn("Reset");
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.setMargins(3,4,3,4);trim.addView(in,tp);LinearLayout.LayoutParams tq=new LinearLayout.LayoutParams(0,-2,1);tq.setMargins(3,4,3,4);trim.addView(out,tq);LinearLayout.LayoutParams tr=new LinearLayout.LayoutParams(0,-2,1);tr.setMargins(3,4,3,4);trim.addView(reset,tr);root.addView(trim);
        in.setOnClickListener(v->{if(mainLayer!=null){trimIn=mainLayer.position();status.setText("Trim IN: "+fmt(trimIn));}});
        out.setOnClickListener(v->{if(mainLayer!=null){trimOut=mainLayer.position();status.setText("Trim OUT: "+fmt(trimOut));}});
        reset.setOnClickListener(v->{trimIn=0;trimOut=mainLayer==null?0:mainLayer.duration;status.setText("Trim marks reset.");});

        heading(root,"03. ORIGINAL VIDEO BLUR");
        mainBlurLabel=text("မူရင်း Blur: 0%",13,0xFFDCE5F7,false);root.addView(mainBlurLabel);
        mainBlur=new SeekBar(this);mainBlur.setMax(100);root.addView(mainBlur);
        mainBlur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){mainBlurLabel.setText("မူရင်း Blur: "+p+"%");if(mainLayer!=null){mainLayer.blur=p;applyBlur(mainLayer);}}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}
        });

        heading(root,"04. SELECTED OVERLAY EFFECTS");
        layerLabel=text("Overlay မရွေးရသေးပါ",13,0xFFFFD180,false);root.addView(layerLabel);
        overlayBlurLabel=text("Overlay Blur: 0%",13,0xFFDCE5F7,false);root.addView(overlayBlurLabel);
        overlayBlur=new SeekBar(this);overlayBlur.setMax(100);root.addView(overlayBlur);
        overlayBlur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){overlayBlurLabel.setText("Overlay Blur: "+p+"%");Layer l=getSelected();if(l!=null){l.blur=p;applyBlur(l);}}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}
        });
        opacityLabel=text("Overlay Opacity: 100%",13,0xFFDCE5F7,false);root.addView(opacityLabel);
        opacity=new SeekBar(this);opacity.setMax(100);opacity.setProgress(100);root.addView(opacity);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){Layer l=getSelected();if(l!=null){l.alpha=p/100f;applyLayer(l);}opacityLabel.setText("Overlay Opacity: "+p+"%");}
            public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}
        });
        LinearLayout sizes=new LinearLayout(this);sizes.setOrientation(0);
        Button smaller=btn("− Size"),bigger=btn("+ Size");LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(0,-2,1);sl.setMargins(4,4,4,4);sizes.addView(smaller,sl);LinearLayout.LayoutParams sr=new LinearLayout.LayoutParams(0,-2,1);sr.setMargins(4,4,4,4);sizes.addView(bigger,sr);root.addView(sizes);
        smaller.setOnClickListener(v->resizeSelected(.9f));bigger.setOnClickListener(v->resizeSelected(1.1f));
        LinearLayout move1=new LinearLayout(this),move2=new LinearLayout(this);move1.setOrientation(0);move2.setOrientation(0);
        Button left=btn("← ဘယ်"),right=btn("ညာ →"),up=btn("↑ အပေါ်"),down=btn("↓ အောက်");
        buttonRow(root,left,right);buttonRow(root,up,down);
        left.setOnClickListener(v->moveSelected(-16,0));right.setOnClickListener(v->moveSelected(16,0));up.setOnClickListener(v->moveSelected(0,-16));down.setOnClickListener(v->moveSelected(0,16));

        status=text("မူရင်း Video ထည့်ပြီး Overlay များ ထပ်ထည့်နိုင်သည်။",12,0xFFB8C6E3,false);status.setPadding(3,16,3,8);root.addView(status);
        Button back=btn("← Recap Studio သို့ပြန်မယ်");root.addView(back);back.setOnClickListener(v->finish());
        // Keep the preview fixed at the left; move every editor control into the scrollable right panel.
        while(root.getChildCount()>3){
            View control=root.getChildAt(3);
            root.removeViewAt(3);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
            cp.bottomMargin=5;
            toolColumn.addView(control,cp);
        }
        scroll.addView(root);setContentView(scroll);refreshLayerPicker();handler.post(tick);
    }
    private void pick(int code){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("video/*");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,code);}
    @Override protected void onActivityResult(int r,int c,Intent d){
        super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null)return;
        Uri u=d.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        if(r==PICK_MAIN){if(mainLayer!=null){preview.removeView(mainLayer.view);mainLayer.release();}mainLayer=new Layer(u,"မူရင်း Video",true);FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-1);preview.addView(mainLayer.view,0,p);status.setText("မူရင်း Video ဖွင့်နေပါသည်။");}
        else if(r>=PICK_OVERLAY_BASE){int index=overlays.size()+1;Layer l=new Layer(u,"Overlay "+index,false);overlays.add(l);int w=getResources().getDisplayMetrics().widthPixels;FrameLayout.LayoutParams p=new FrameLayout.LayoutParams((int)(w*.48),(int)(w*.27),Gravity.CENTER);preview.addView(l.view,p);selectedOverlay=overlays.size()-1;refreshLayerPicker();refreshLayerControls();status.setText("Overlay "+index+" ထည့်နေပါသည်။");}
    }
    private void refreshLayerPicker(){
        if(layerPicker==null)return;ArrayList<String> names=new ArrayList<>();names.add("မူရင်း Video");for(int i=0;i<overlays.size();i++)names.add("Overlay "+(i+1));
        ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);layerPicker.setAdapter(a);
        if(selectedOverlay>=0&&selectedOverlay<overlays.size())layerPicker.setSelection(selectedOverlay+1);else layerPicker.setSelection(0);
    }
    private Layer getSelected(){return selectedOverlay>=0&&selectedOverlay<overlays.size()?overlays.get(selectedOverlay):null;}
    private void refreshLayerControls(){
        Layer l=getSelected();if(l==null){layerLabel.setText("Overlay မရွေးရသေးပါ");overlayBlur.setProgress(0);opacity.setProgress(100);return;}
        layerLabel.setText("ရွေးထားသည်: "+l.name);overlayBlur.setProgress((int)l.blur);opacity.setProgress((int)(l.alpha*100));overlayBlurLabel.setText("Overlay Blur: "+(int)l.blur+"%");opacityLabel.setText("Overlay Opacity: "+(int)(l.alpha*100)+"%");
    }
    private void removeSelectedOverlay(){
        Layer l=getSelected();if(l==null){status.setText("ဖယ်ရန် Overlay မရှိပါ။");return;}
        preview.removeView(l.view);l.release();overlays.remove(selectedOverlay);selectedOverlay=overlays.isEmpty()?-1:Math.min(selectedOverlay,overlays.size()-1);refreshLayerPicker();refreshLayerControls();status.setText("Overlay ဖယ်ရှားပြီးပါပြီ။");
    }
    private void applyBlur(Layer l){
        if(Build.VERSION.SDK_INT>=31){float radius=(l.blur/100f)*24f;l.view.setRenderEffect(radius<=0?null:RenderEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP));}
        else if(l.blur>0)status.setText("Blur Preview သည် Android 12 နှင့်အထက်တွင် ရနိုင်ပါသည်။");
    }
    private void applyLayer(Layer l){
        l.view.setAlpha(l.alpha);
        if(!l.isMain){float base=getResources().getDisplayMetrics().widthPixels*.48f;FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)l.view.getLayoutParams();if(p!=null){p.width=(int)(base*(l.scale/.55f));p.height=(int)(p.width*9f/16f);l.view.setLayoutParams(p);}l.view.setTranslationX(l.x);l.view.setTranslationY(l.y);}
        applyBlur(l);
    }
    private void resizeSelected(float f){Layer l=getSelected();if(l==null)return;l.scale=Math.max(.2f,Math.min(1.5f,l.scale*f));applyLayer(l);}
    private void moveSelected(int x,int y){Layer l=getSelected();if(l==null)return;l.x+=x;l.y+=y;applyLayer(l);}
    private void seekAll(int p){if(mainLayer!=null)mainLayer.seek(p);for(Layer l:overlays)l.seek(p);}
    private void togglePlayback(){
        if(mainLayer==null){status.setText("အရင်ဆုံး မူရင်း Video ကိုရွေးပါ။");return;}
        if(mainLayer.playing()){mainLayer.pause();for(Layer l:overlays)l.pause();}
        else{int p=mainLayer.position();if(trimOut>trimIn&&p>=trimOut)seekAll(trimIn);mainLayer.play();for(Layer l:overlays){l.seek(mainLayer.position());l.play();}}
    }
    private String fmt(int ms){return String.format(java.util.Locale.US,"%02d:%04.1f",ms/60000,(ms%60000)/1000f);}
    private void updateTime(){if(mainLayer!=null&&mainLayer.prepared){int p=mainLayer.position();if(!userSeeking)timeline.setProgress(p);timeLabel.setText(fmt(p)+" / "+fmt(mainLayer.duration));}}
    private final Runnable tick=new Runnable(){public void run(){updateTime();if(mainLayer!=null&&mainLayer.playing()&&trimOut>trimIn&&mainLayer.position()>=trimOut){mainLayer.pause();for(Layer l:overlays)l.pause();}if(mainLayer!=null&&mainLayer.playing()){int p=mainLayer.position();for(Layer l:overlays)if(l.prepared&&Math.abs(l.position()-p)>250)l.seek(p);}handler.postDelayed(this,150);}};
    @Override protected void onDestroy(){handler.removeCallbacks(tick);if(mainLayer!=null)mainLayer.release();for(Layer l:overlays)l.release();super.onDestroy();}
}
