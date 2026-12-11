package com.vm2.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Environment;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.view.View;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.*;
import android.provider.OpenableColumns;
import android.content.ContentValues;
import android.provider.MediaStore;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import org.json.*;
import android.util.Base64;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Effect;
import androidx.media3.effect.GaussianBlurWithFrameOverlaid;
import androidx.media3.effect.Brightness;
import androidx.media3.effect.Contrast;
import androidx.media3.effect.RgbAdjustment;
import androidx.media3.effect.Crop;
import androidx.media3.effect.Presentation;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.media3.common.C;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.audio.GainProcessor;
import androidx.media3.common.audio.SonicAudioProcessor;
import androidx.media3.common.audio.ChannelMixingAudioProcessor;
import androidx.media3.common.audio.ChannelMixingMatrix;
import androidx.media3.common.audio.ToInt16PcmAudioProcessor;
import androidx.media3.common.audio.SpeedProvider;
import androidx.media3.transformer.*;
import java.util.Arrays;
import java.util.Collections;
import android.media.MediaMetadataRetriever;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

@UnstableApi
public class MainActivity extends Activity {
    private ExoPlayer player;
    private ExoPlayer voicePlayer;
    private Uri selectedVoiceUri;
    private String selectedVoiceName = "No MP3 selected";
    private PlayerView preview;
    private Uri selectedVideo;
    private Button playButton, recapButton;
    private TextView info, recapText;
    private Spinner languageSpinner;
    private EditText apiKeyField;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String selectedName = "video";
    private File recapFile;
    private int originalVolume=35, recapVolume=100;
    private float videoSpeed=1f, originalAudioSpeed=1f, recapSpeed=1f;
    private int voiceVolume=100;
    private float voiceSpeed=1f;
    private float blurSigma=0f, blurCoverageX=0.4f, blurCoverageY=0.4f, brightness=0f, contrast=1f;
    private float redScale=1f, greenScale=1f, blueScale=1f;
    private float cropScale=1f, cropCenterX=0f, cropCenterY=0f;
    private float outputAspect=9f/16f;
    private Spinner formatSpinner;

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private Button makeButton(String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label); button.setTextColor(Color.WHITE); button.setAllCaps(false);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff344054));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private LinearLayout editorRoot, toolPanel;
    private SeekBar timelineSeek;
    private TextView timelineTime, toolTitle;
    private TimelineView timelineView;
    private LinearLayout trackToolPanel;
    private String selectedTrack = "VIDEO";
    private long videoDurationMs=0, voiceDurationMs=0;
    private String selectedTextName="";
    private final java.util.ArrayList<Long> splitPoints = new java.util.ArrayList<>();
    private String activeTool = "Select";
    private final java.util.ArrayList<Bitmap> videoThumbs = new java.util.ArrayList<>();
    private static class EditClip {String track,name;long start,end;Uri uri;EditClip(String t,String n,long a,long b,Uri u){track=t;name=n;start=a;end=Math.max(a+250,b);uri=u;}}
    private final java.util.ArrayList<EditClip> editClips=new java.util.ArrayList<>(); private EditClip selectedEditClip; private Uri selectedOverlayUri; private String selectedOverlayName="";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff0b0d12);
        getWindow().setNavigationBarColor(0xff0b0d12);
        buildEditorScreen();
        createPlayer();
    }

    private TextView editorText(String value,int size,int color) {
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }

    private void buildEditorScreen() {
        // CapCut / KineMaster inspired editing workspace: preview first,
        // timeline directly below, tool dock at the bottom.
        editorRoot=new LinearLayout(this);
        editorRoot.setOrientation(LinearLayout.VERTICAL);
        editorRoot.setPadding(dp(5),dp(4),dp(5),dp(4));
        editorRoot.setBackgroundColor(0xff101114);

        LinearLayout top=new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(5),0,dp(5),0);
        TextView back=editorText("‹",30,Color.WHITE);
        top.addView(back,new LinearLayout.LayoutParams(dp(42),dp(44)));
        back.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("VM2 Editor").setPositiveButton("OK",null).show());
        TextView brand=editorText("VM2",19,Color.WHITE);
        brand.setTypeface(null,android.graphics.Typeface.BOLD);
        top.addView(brand,new LinearLayout.LayoutParams(0,dp(44),1));
        top.addView(makeButton("Undo",()->Toast.makeText(this,"Undo history မရှိသေးပါ",Toast.LENGTH_SHORT).show()),new LinearLayout.LayoutParams(dp(64),dp(40)));
        top.addView(makeButton("Export",this::exportMixedVideo),new LinearLayout.LayoutParams(dp(82),dp(40)));
        editorRoot.addView(top,new LinearLayout.LayoutParams(-1,dp(46)));

        LinearLayout previewStage=new LinearLayout(this);
        previewStage.setGravity(Gravity.CENTER);
        previewStage.setBackgroundColor(0xff050505);
        preview=new PlayerView(this);
        preview.setUseController(false);
        preview.setShutterBackgroundColor(Color.BLACK);
        preview.setBackgroundColor(Color.BLACK);
        installCropGestures();
        previewStage.addView(preview,new LinearLayout.LayoutParams(0,-1,1f));
        LinearLayout side=new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setGravity(Gravity.CENTER);
        side.setPadding(dp(3),dp(5),dp(3),dp(5));
        side.setBackgroundColor(0xff191a1e);
        side.addView(editorText("BLUR",10,0xffeeeeee));
        SeekBar blur=new SeekBar(this);
        blur.setMax(100);blur.setProgress(Math.round(blurSigma*10));
        blur.setRotation(-90f);
        blur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){blurSigma=p/10f;applyVideoEffects();}
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        });
        side.addView(blur,new LinearLayout.LayoutParams(dp(112),dp(42)));
        side.addView(editorText("DRAG / PINCH",8,0xffbdbdbd));
        previewStage.addView(side,new LinearLayout.LayoutParams(dp(46),-1));
        editorRoot.addView(previewStage,new LinearLayout.LayoutParams(-1,0,5.0f));

        info=editorText("Select a video to start",11,0xffeeeeee);
        info.setGravity(Gravity.CENTER);
        info.setBackgroundColor(0xff1b1c20);
        editorRoot.addView(info,new LinearLayout.LayoutParams(-1,dp(23)));

        LinearLayout playback=new LinearLayout(this);
        playback.setGravity(Gravity.CENTER_VERTICAL);
        playback.setPadding(dp(4),0,dp(4),0);
        playButton=makeButton("▶",this::togglePlayback);
        playback.addView(playButton,new LinearLayout.LayoutParams(dp(48),dp(38)));
        playback.addView(makeButton("Ⅱ",this::pausePlayback),new LinearLayout.LayoutParams(dp(42),dp(38)));
        playback.addView(makeButton("↺",this::restartPlayback),new LinearLayout.LayoutParams(dp(42),dp(38)));
        timelineTime=editorText("00:00 / 00:00",11,Color.WHITE);
        timelineTime.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        playback.addView(timelineTime,new LinearLayout.LayoutParams(0,dp(38),1));
        editorRoot.addView(playback,new LinearLayout.LayoutParams(-1,dp(40)));

        timelineSeek=new SeekBar(this);timelineSeek.setMax(1000);
        timelineSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){
                if(user&&player!=null&&player.getDuration()>0)player.seekTo(player.getDuration()*p/1000);
            }
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        });
        editorRoot.addView(timelineSeek,new LinearLayout.LayoutParams(-1,dp(24)));

        LinearLayout timelineHeader=new LinearLayout(this);
        timelineHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView timelineLabel=editorText("MULTI-TRACK TIMELINE",10,0xfff0f0f0);
        timelineHeader.addView(timelineLabel,new LinearLayout.LayoutParams(0,dp(25),1));
        timelineHeader.addView(makeButton("＋ Video",this::pickVideo),new LinearLayout.LayoutParams(dp(82),dp(30)));
        timelineHeader.addView(makeButton("＋ Audio",this::pickVoice),new LinearLayout.LayoutParams(dp(82),dp(30)));
        timelineHeader.addView(makeButton("＋ Text",this::pickTextLayer),new LinearLayout.LayoutParams(dp(76),dp(30)));
        editorRoot.addView(timelineHeader);
        HorizontalScrollView timelineScroll=new HorizontalScrollView(this);
        timelineScroll.setHorizontalScrollBarEnabled(true);
        timelineView=new TimelineView();
        timelineScroll.addView(timelineView,new HorizontalScrollView.LayoutParams(Math.max(dp(760),getResources().getDisplayMetrics().widthPixels-dp(16)),dp(214)));
        editorRoot.addView(timelineScroll,new LinearLayout.LayoutParams(-1,dp(216)));
        trackToolPanel=new LinearLayout(this);trackToolPanel.setOrientation(LinearLayout.VERTICAL);trackToolPanel.setPadding(dp(5),dp(3),dp(5),dp(3));trackToolPanel.setBackgroundColor(0xff1b2029);
        editorRoot.addView(trackToolPanel,new LinearLayout.LayoutParams(-1,dp(92)));showTrackTools("VIDEO");
        LinearLayout rangeActions=new LinearLayout(this);
        rangeActions.setGravity(Gravity.CENTER_VERTICAL);
        rangeActions.addView(makeButton("◀ Playhead",()->{if(player!=null)player.seekTo(0);}),new LinearLayout.LayoutParams(0,dp(34),1));
        rangeActions.addView(makeButton("Split",()->{
            if(player!=null&&player.getCurrentPosition()>=0){
                splitPoints.add(player.getCurrentPosition());
                if(timelineView!=null)timelineView.invalidate();
                toolTitle.setText("Split marker added at "+formatMs(player.getCurrentPosition()));
            }
        }),new LinearLayout.LayoutParams(0,dp(34),1));
        rangeActions.addView(makeButton("Clear Marks",()->{splitPoints.clear();if(timelineView!=null)timelineView.invalidate();}),new LinearLayout.LayoutParams(0,dp(34),1));
        editorRoot.addView(rangeActions,new LinearLayout.LayoutParams(-1,dp(36)));

        toolTitle=editorText("EDIT TOOLS",10,0xffe6e6e6);
        editorRoot.addView(toolTitle,new LinearLayout.LayoutParams(-1,dp(20)));
        HorizontalScrollView dockScroll=new HorizontalScrollView(this);
        dockScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout dock=new LinearLayout(this);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        String[] names={"Media","Crop","Split","Trim","Filter","Adjust","Speed","Audio","Text","Overlay","AI"};
        Runnable[] actions={
            this::pickVideo,
            ()->{activeTool="Crop";toolTitle.setText("Crop • Drag to move / pinch to zoom");},
            ()->{if(player!=null&&player.getCurrentPosition()>=0){splitPoints.add(player.getCurrentPosition());toolTitle.setText("Split marker at "+formatMs(player.getCurrentPosition()));}},
            ()->{activeTool="Trim";toolTitle.setText("Trim • Move playhead with timeline");},
            ()->{activeTool="Blur";toolTitle.setText("Blur selected • Adjust side slider");},
            this::showColorDialog,
            ()->{activeTool="Speed";showSpeedDialog();},
            this::showMixSettingsDialog,
            ()->{activeTool="Text";toolTitle.setText("Text layer tool");},
            ()->{activeTool="Overlay";toolTitle.setText("Overlay layer tool");},
            this::showAiStudio
        };
        for(int n=0;n<names.length;n++){
            final int index=n;
            Button b=makeButton(names[n],()->actions[index].run());
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(70),dp(48));
            lp.setMargins(dp(2),0,dp(2),0);dock.addView(b,lp);
        }
        dockScroll.addView(dock);
        editorRoot.addView(dockScroll,new LinearLayout.LayoutParams(-1,dp(52)));

        LinearLayout aiQuick=new LinearLayout(this);
        aiQuick.setGravity(Gravity.CENTER_VERTICAL);
        aiQuick.addView(makeButton("Auto Recap",this::generateRecap),new LinearLayout.LayoutParams(0,dp(42),1));
        aiQuick.addView(makeButton("Auto Caption",this::generateCaptions),new LinearLayout.LayoutParams(0,dp(42),1));
        aiQuick.addView(makeButton("Voice MP3",this::playVoicePreview),new LinearLayout.LayoutParams(0,dp(42),1));
        editorRoot.addView(aiQuick,new LinearLayout.LayoutParams(-1,dp(44)));

        languageSpinner=new Spinner(this);
        ArrayAdapter<String> langs=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{"မြန်မာ","English"});
        langs.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        languageSpinner.setAdapter(langs);
        recapButton=makeButton("Auto Recap",this::generateRecap);
        recapText=editorText("Ready",9,0xffdddddd);
        recapText.setGravity(Gravity.TOP|Gravity.START);
        formatSpinner=new Spinner(this);
        ArrayAdapter<String> formats=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{"9:16","16:9","1:1","4:5"});
        formatSpinner.setAdapter(formats);
        formatSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){
                float[] ratios={9f/16f,16f/9f,1f,4f/5f};outputAspect=ratios[pos];applyVideoEffects();
            }
            public void onNothingSelected(android.widget.AdapterView<?> p){}
        });
        setContentView(editorRoot);
    }

    private void showAiStudio(){
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12),dp(8),dp(12),dp(8));
        TextView language=editorText("Output language",12,Color.WHITE);panel.addView(language);
        Spinner picker=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{"မြန်မာ","English"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        picker.setAdapter(adapter);picker.setSelection(languageSpinner.getSelectedItemPosition());
        picker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){languageSpinner.setSelection(pos);}
            public void onNothingSelected(android.widget.AdapterView<?> p){}
        });
        panel.addView(picker,new LinearLayout.LayoutParams(-1,dp(44)));
        panel.addView(makeButton("API Key",this::showApiKeyDialog),new LinearLayout.LayoutParams(-1,dp(42)));
        panel.addView(makeButton("Auto Recap + MP3",this::generateRecap),new LinearLayout.LayoutParams(-1,dp(46)));
        panel.addView(makeButton("Auto Caption (SRT)",this::generateCaptions),new LinearLayout.LayoutParams(-1,dp(46)));
        panel.addView(makeButton("Play Generated Voice",this::playVoicePreview),new LinearLayout.LayoutParams(-1,dp(42)));
        panel.addView(makeButton("Mix / Audio Settings",this::showMixSettingsDialog),new LinearLayout.LayoutParams(-1,dp(42)));
        ScrollView output=new ScrollView(this);output.addView(recapText);
        panel.addView(output,new LinearLayout.LayoutParams(-1,dp(130)));
        new AlertDialog.Builder(this).setTitle("VM2 AI Studio").setView(panel).setPositiveButton("Close",null).show();
    }


    private void showTrackTools(String lane){
        selectedTrack=lane;if(timelineView!=null)timelineView.invalidate();if(trackToolPanel==null)return;
        trackToolPanel.removeAllViews();TextView h=editorText(lane+" TRACK TOOLS",10,0xffffd166);trackToolPanel.addView(h,new LinearLayout.LayoutParams(-1,dp(22)));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);HorizontalScrollView sc=new HorizontalScrollView(this);sc.setHorizontalScrollBarEnabled(false);sc.addView(row);trackToolPanel.addView(sc,new LinearLayout.LayoutParams(-1,dp(58)));
        if("VIDEO".equals(lane)){
            addTrackTool(row,"＋ Video",this::pickVideo);
            addTrackTool(row,"Split Clip",this::splitSelectedClip);addTrackTool(row,"Delete Part",this::deleteSelectedClip);
            addTrackTool(row,"Trim",()->new AlertDialog.Builder(this).setTitle("Video Trim").setMessage("Playhead ကို ဖြတ်ချင်တဲ့နေရာရွှေ့ပြီး Split ကိုနှိပ်ပါ။ လက်ရှိဗားရှင်းမှာ Split marker သာထည့်နိုင်သေးပါတယ်။").setPositiveButton("OK",null).show());
            addTrackTool(row,"Crop",()->{activeTool="Crop";toolTitle.setText("Crop • Preview ကို လက်နဲ့ဆွဲ / pinch လုပ်ပါ");});
            addTrackTool(row,"＋ Effect",()->addTimelineClip("EFFECTS","Effect",Math.max(1000,videoDurationMs),null));addTrackTool(row,"Split Clip",this::splitSelectedClip);addTrackTool(row,"Delete Part",this::deleteSelectedClip);addTrackTool(row,"Blur",()->{addTimelineClip("EFFECTS","Blur",Math.max(1000,videoDurationMs),null);showBlurDialog();});addTrackTool(row,"Color",()->{addTimelineClip("EFFECTS","Color",Math.max(1000,videoDurationMs),null);showColorDialog();});addTrackTool(row,"Speed",this::showSpeedDialog);addTrackTool(row,"Volume",this::showMixSettingsDialog);
        }else if("AUDIO".equals(lane)){
            addTrackTool(row,"＋ MP3",this::pickVoice);addTrackTool(row,"Split Clip",this::splitSelectedClip);addTrackTool(row,"Delete Part",this::deleteSelectedClip);addTrackTool(row,"Volume / Speed",this::showMixSettingsDialog);addTrackTool(row,"Play MP3",this::playVoicePreview);
            addTrackTool(row,"Remove MP3",()->{selectedVoiceUri=null;selectedVoiceName="No MP3 selected";voiceDurationMs=0;if(voicePlayer!=null){voicePlayer.stop();voicePlayer.clearMediaItems();}refreshTimeline();toolTitle.setText("MP3 track removed");});
        }else if("EFFECTS".equals(lane)){
            addTrackTool(row,"Blur",this::showBlurDialog);addTrackTool(row,"Color",this::showColorDialog);
            addTrackTool(row,"Reset",()->{blurSigma=0;brightness=0;contrast=1;redScale=greenScale=blueScale=1;cropScale=1;cropCenterX=cropCenterY=0;applyVideoEffects();refreshTimeline();});
        }else if("OVERLAY".equals(lane)){
            addTrackTool(row,"＋ Photo / Video",this::pickOverlay);addTrackTool(row,"Split Clip",this::splitSelectedClip);addTrackTool(row,"Delete Part",this::deleteSelectedClip);
        }else{
            addTrackTool(row,"＋ SRT / Text",this::pickTextLayer);addTrackTool(row,"Auto Caption",this::generateCaptions);
            addTrackTool(row,"Remove Text",()->{selectedTextName="";refreshTimeline();toolTitle.setText("Text track cleared");});
        }
    }
    private void addTrackTool(LinearLayout row,String label,Runnable action){Button b=makeButton(label,action);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48));lp.setMargins(0,0,dp(6),0);row.addView(b,lp);}
    private void showBlurDialog(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(8),dp(16),dp(8));
        addEffectSlider(box,"Blur strength",0,100,Math.round(blurSigma*10),v->{blurSigma=v/10f;applyVideoEffects();refreshTimeline();});
        addEffectSlider(box,"Blur horizontal coverage",0,100,Math.round(blurCoverageX*100),v->{blurCoverageX=v/100f;applyVideoEffects();});
        addEffectSlider(box,"Blur vertical coverage",0,100,Math.round(blurCoverageY*100),v->{blurCoverageY=v/100f;applyVideoEffects();});
        new AlertDialog.Builder(this).setTitle("Blur • Live Preview").setView(box).setPositiveButton("Done",null).setNegativeButton("Reset",(d,w)->{blurSigma=0;applyVideoEffects();refreshTimeline();}).show();
    }

    private void pickTextLayer(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/x-subrip","text/plain"});
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,9);
    }

    private void pickOverlay(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,10);}
    private void addTimelineClip(String t,String n,long d,Uri u){EditClip c=new EditClip(t,n,0,Math.max(1000,d),u);editClips.add(c);selectedEditClip=c;selectedTrack=t;refreshTimeline();}
    private void splitSelectedClip(){if(selectedEditClip==null){Toast.makeText(this,"အရင် Clip ကိုရွေးပါ",Toast.LENGTH_SHORT).show();return;}long at=player!=null?player.getCurrentPosition():selectedEditClip.start+(selectedEditClip.end-selectedEditClip.start)/2;EditClip old=selectedEditClip;if(at<=old.start+250||at>=old.end-250){Toast.makeText(this,"Playhead ကို Clip အတွင်းရွှေ့ပါ",Toast.LENGTH_SHORT).show();return;}EditClip r=new EditClip(old.track,old.name,at,old.end,old.uri);old.end=at;editClips.add(editClips.indexOf(old)+1,r);selectedEditClip=r;refreshTimeline();}
    private void deleteSelectedClip(){if(selectedEditClip==null){Toast.makeText(this,"ဖျက်မည့် Clip ကိုရွေးပါ",Toast.LENGTH_SHORT).show();return;}editClips.remove(selectedEditClip);selectedEditClip=null;refreshTimeline();}
    private void loadVideoThumbnails(Uri uri){
        videoThumbs.clear();refreshTimeline();
        executor.execute(()->{
            java.util.ArrayList<Bitmap> frames=new java.util.ArrayList<>();
            MediaMetadataRetriever retriever=new MediaMetadataRetriever();
            try{
                retriever.setDataSource(this,uri);
                long duration=Math.max(1,videoDurationMs);
                for(int n=0;n<7;n++){
                    Bitmap frame=retriever.getFrameAtTime((duration*n/7)*1000,MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                    if(frame!=null)frames.add(frame);
                }
            }catch(Exception ignored){}finally{try{retriever.release();}catch(Exception ignored){}}
            runOnUiThread(()->{videoThumbs.clear();videoThumbs.addAll(frames);refreshTimeline();});
        });
    }

    private void refreshTimeline(){
        if(timelineView!=null)timelineView.invalidate();
    }

    private class TimelineView extends View {
        private final android.graphics.Paint p=new android.graphics.Paint(3);
        private float downX;
        TimelineView(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        @Override protected void onDraw(android.graphics.Canvas c){
            super.onDraw(c);
            float density=getResources().getDisplayMetrics().density;
            float left=dp(78), right=getWidth()-dp(12);
            long total=Math.max(videoDurationMs,voiceDurationMs);
            if(total<=0&&player!=null&&player.getDuration()>0)total=player.getDuration();
            if(total<=0)total=60000;
            float span=Math.max(dp(420),right-left);
            float scale=span/(float)total;
            c.drawColor(0xff111318);
            p.setTextSize(dp(10));p.setColor(0xffaeb4c0);
            for(int n=0;n<=4;n++){
                float x=left+span*n/4f;
                c.drawLine(x,dp(4),x,dp(169),p);
                c.drawText(formatMs(total*n/4),x+dp(2),dp(11),p);
            }
            String[] labels={"VIDEO","MP3 / AUDIO","EFFECT","TEXT","OVERLAY"},lanes={"VIDEO","AUDIO","EFFECTS","TEXT","OVERLAY"};int[] colors={0xff28689b,0xff39764d,0xff8456a8,0xffa36b32,0xff287b82};
            for(int n=0;n<5;n++){float y=dp(22+n*37);p.setColor(selectedTrack.equals(lanes[n])?0xff394b63:0xff252a33);c.drawRoundRect(left,y,right,y+dp(31),dp(4),dp(4),p);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(selectedTrack.equals(lanes[n])?0xffffc857:0xff414957);c.drawRoundRect(left,y,right,y+dp(31),dp(4),dp(4),p);p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(0xffd7dbe3);p.setTextSize(dp(9));c.drawText(labels[n],dp(4),y+dp(19),p);}
            if(selectedVideo!=null){float cr=Math.min(right,left+Math.max(dp(150),videoDurationMs*scale));android.graphics.RectF r=new android.graphics.RectF(left,dp(22),cr,dp(53));c.save();c.clipRect(r);if(!videoThumbs.isEmpty()){float cw=(cr-left)/videoThumbs.size();for(int n=0;n<videoThumbs.size();n++){Bitmap bm=videoThumbs.get(n);if(bm!=null)c.drawBitmap(bm,new android.graphics.Rect(0,0,bm.getWidth(),bm.getHeight()),new android.graphics.Rect((int)(left+n*cw),(int)dp(22),(int)(left+(n+1)*cw+1),(int)dp(53)),p);}}p.setColor(0x55000000);c.drawRect(r,p);p.setColor(Color.WHITE);p.setTextSize(dp(9));c.drawText("▶ "+selectedName,left+dp(7),dp(41),p);c.restore();p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(selectedTrack.equals("VIDEO")?0xffffcf35:0xff9ca3af);c.drawRoundRect(r,dp(3),dp(3),p);p.setStyle(android.graphics.Paint.Style.FILL);}else drawEmpty(c,left,dp(42),"＋ Select Video");
            if(selectedVoiceUri==null)drawEmpty(c,left,dp(79),"＋ Add MP3");
            String fx=(blurSigma>0.05f?"Blur ":"")+(Math.abs(brightness)>0.001f||Math.abs(contrast-1f)>0.001f?"Color ":"");if(fx.isEmpty())fx="＋ Add Effect";p.setColor(colors[2]);c.drawRoundRect(left,dp(96),right,dp(127),dp(4),dp(4),p);p.setColor(Color.WHITE);p.setTextSize(dp(9));c.drawText(fx,left+dp(7),dp(115),p);
            if(selectedTextName.isEmpty())drawEmpty(c,left,dp(153),"＋ Import SRT / Text");else{p.setColor(colors[3]);c.drawRoundRect(left,dp(133),right,dp(164),dp(4),dp(4),p);p.setColor(Color.WHITE);c.drawText(selectedTextName,left+dp(7),dp(152),p);}
            if(selectedOverlayName.isEmpty())drawEmpty(c,left,dp(190),"＋ Add Photo / Video Overlay");else{p.setColor(colors[4]);c.drawRoundRect(left,dp(170),right,dp(201),dp(4),dp(4),p);p.setColor(Color.WHITE);c.drawText(selectedOverlayName,left+dp(7),dp(189),p);}
            for(EditClip q:editClips){int lane=java.util.Arrays.asList(lanes).indexOf(q.track);if(lane<0)continue;float y=dp(22+lane*37),x1=left+q.start*scale,x2=left+q.end*scale;android.graphics.RectF r=new android.graphics.RectF(Math.max(left,x1),y+dp(2),Math.min(right,Math.max(x1+dp(10),x2)),y+dp(29));p.setColor(colors[lane]);c.drawRoundRect(r,dp(3),dp(3),p);p.setColor(Color.WHITE);p.setTextSize(dp(8));c.drawText(q.name,r.left+dp(4),r.centerY()+dp(3),p);if(q==selectedEditClip){p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(0xffffd23f);c.drawRoundRect(r,dp(3),dp(3),p);p.setStyle(android.graphics.Paint.Style.FILL);}}
            if(player!=null&&player.getDuration()>0){
                float x=left+Math.min(span,player.getCurrentPosition()*scale);
                p.setColor(0xffffcf45);p.setStrokeWidth(dp(2));c.drawLine(x,dp(15),x,dp(205),p);
                p.setStyle(android.graphics.Paint.Style.FILL);
                c.drawCircle(x,dp(15),dp(4),p);
            }
            p.setColor(0xff9ca3af);p.setTextSize(dp(9));
            c.drawText("Tap a clip to select • Split / Delete selected part",left,dp(210),p);
        }
        private void drawEmpty(android.graphics.Canvas c,float x,float y,String label){
            p.setColor(0xff454b56);p.setTextSize(dp(10));c.drawText(label,x+dp(7),y,p);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();return true;}
            if(e.getAction()==MotionEvent.ACTION_UP){
                float laneY=e.getY();if(laneY>=dp(22)&&laneY<dp(207)){int lane=Math.max(0,Math.min(4,(int)((laneY-dp(22))/dp(37))));String tr=new String[]{"VIDEO","AUDIO","EFFECTS","TEXT","OVERLAY"}[lane];showTrackTools(tr);float px=dp(78),sp=Math.max(dp(420),getWidth()-dp(90));long t=(long)(Math.max(0,Math.min(1,(e.getX()-px)/sp))*Math.max(1000,Math.max(videoDurationMs,voiceDurationMs)));selectedEditClip=null;for(EditClip q:editClips)if(q.track.equals(tr)&&t>=q.start&&t<=q.end){selectedEditClip=q;break;}}
                if(player!=null&&player.getDuration()>0){
                    float left=dp(78),span=Math.max(dp(420),getWidth()-dp(90));
                    float fraction=Math.max(0,Math.min(1,(e.getX()-left)/span));
                    player.seekTo((long)(player.getDuration()*fraction));
                    timelineTime.setText(formatMs(player.getCurrentPosition())+" / "+formatMs(player.getDuration()));
                    timelineSeek.setProgress((int)(fraction*1000));
                    invalidate();
                }
                performClick();return true;
            }
            return true;
        }
        @Override public boolean performClick(){super.performClick();return true;}
    }

    private String formatMs(long ms){
        long sec=Math.max(0,ms/1000);return String.format(java.util.Locale.US,"%02d:%02d",sec/60,sec%60);
    }

    private void showSpeedDialog(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(8),dp(16),dp(8));
        addEffectSlider(box,"Playback speed x100",25,400,Math.round(videoSpeed*100),v->{videoSpeed=v/100f;if(player!=null)player.setPlaybackParameters(new PlaybackParameters(videoSpeed,1f));});
        new AlertDialog.Builder(this).setTitle("Speed").setView(box).setPositiveButton("Done",null).show();
    }

    private void createPlayer() {
        player = new ExoPlayer.Builder(this).build(); preview.setPlayer(player);
        player.setVolume(originalVolume/100f);
        voicePlayer = new ExoPlayer.Builder(this).build();
        voicePlayer.setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT, true);
        player.setVideoEffects(Collections.emptyList());
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if(state==Player.STATE_READY){videoDurationMs=Math.max(0,player.getDuration());refreshTimeline();}
                if(state==Player.STATE_BUFFERING) info.setText("Loading video…");
                else if(state==Player.STATE_READY) info.setText("Video preview ready");
                else if(state==Player.STATE_ENDED) playButton.setText("▶ Play");
            }
            @Override public void onIsPlayingChanged(boolean isPlaying){refreshTimeline();}
            @Override public void onRenderedFirstFrame() {
                // Keep the preview running; pausing on the first rendered frame
                // prevented users from seeing live crop and effect changes.
                info.setText("Video preview ready");
            }
            @Override public void onPlayerError(androidx.media3.common.PlaybackException error){info.setText("Cannot play this video format");}
        });
    }

    private void pickVideo() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("video/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i,7);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        if(requestCode==10){selectedOverlayUri=data.getData();try{getContentResolver().takePersistableUriPermission(selectedOverlayUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}selectedOverlayName=queryDisplayName(selectedOverlayUri);addTimelineClip("OVERLAY",selectedOverlayName,Math.max(1000,videoDurationMs),selectedOverlayUri);refreshTimeline();showTrackTools("OVERLAY");return;}
        if(requestCode==9){
            selectedTextName=queryDisplayName(data.getData());addTimelineClip("TEXT",selectedTextName,Math.max(1000,videoDurationMs),data.getData());
            refreshTimeline();
            Toast.makeText(this,"Text / SRT layer ရွေးပြီးပါပြီ",Toast.LENGTH_SHORT).show();
            return;
        }
        if(requestCode==8){
            selectedVoiceUri=data.getData();try{getContentResolver().takePersistableUriPermission(selectedVoiceUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
            selectedVoiceName=queryDisplayName(selectedVoiceUri);
            voiceDurationMs=readDurationMs(selectedVoiceUri);addTimelineClip("AUDIO",selectedVoiceName,voiceDurationMs,selectedVoiceUri);refreshTimeline();showTrackTools("AUDIO");
            if(voicePlayer!=null){voicePlayer.stop();voicePlayer.clearMediaItems();}
            recapText.setText("Selected MP3 Voice: "+selectedVoiceName+"\\nVolume: "+voiceVolume+"% | Speed: "+voiceSpeed+"x\\n▶ Play ကိုနှိပ်ပြီး Video + Voice ကိုတစ်ပြိုင်နက်နားထောင်ပါ");Toast.makeText(this,"MP3 ရွေးပြီးပါပြီ: "+selectedVoiceName,Toast.LENGTH_LONG).show();return;
        }
        if(requestCode==7){
            selectedVideo=data.getData();try{getContentResolver().takePersistableUriPermission(selectedVideo,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
            selectedName=queryDisplayName(selectedVideo);videoDurationMs=readDurationMs(selectedVideo);editClips.removeIf(q->"VIDEO".equals(q.track));addTimelineClip("VIDEO",selectedName,videoDurationMs,selectedVideo);loadVideoThumbnails(selectedVideo);refreshTimeline();showTrackTools("VIDEO");info.setText("Preparing video preview…");playButton.setText("▶ Play All");
            if(voicePlayer!=null)voicePlayer.pause();
            player.setVolume(originalVolume/100f);
            player.setMediaItem(MediaItem.fromUri(selectedVideo));
            player.setPlaybackParameters(new PlaybackParameters(videoSpeed,1f));
            player.setVideoEffects(buildVideoEffects());
            player.prepare();
            player.play(); // Render a real frame immediately so effect changes are visible.
            info.setText("Preview playing • Effect ကိုပြင်နိုင်ပါပြီ");
        }
    }

    private void pickVoice(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,8);
    }
    private void playVoicePreview(){
        if(selectedVoiceUri==null){Toast.makeText(this,"အရင် Voice MP3 ဖိုင်ရွေးပါ",Toast.LENGTH_SHORT).show();return;}
        if(player!=null)player.pause();
        if(voicePlayer==null){voicePlayer=new ExoPlayer.Builder(this).build();voicePlayer.setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT,true);}
        voicePlayer.setVolume(voiceVolume/100f);voicePlayer.setPlaybackParameters(new PlaybackParameters(voiceSpeed,1f));
        Uri current=voicePlayer.getCurrentMediaItem()==null?null:voicePlayer.getCurrentMediaItem().localConfiguration.uri;
        if(!selectedVoiceUri.equals(current)){voicePlayer.setMediaItem(MediaItem.fromUri(selectedVoiceUri));voicePlayer.prepare();}
        voicePlayer.play();Toast.makeText(this,"MP3 Preview: "+voiceVolume+"% | "+voiceSpeed+"x",Toast.LENGTH_SHORT).show();
    }

    private long readDurationMs(Uri uri){
        android.media.MediaMetadataRetriever r=new android.media.MediaMetadataRetriever();
        try{r.setDataSource(this,uri);String d=r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);return d==null?0:Long.parseLong(d);}
        catch(Exception e){return 0;}finally{try{r.release();}catch(Exception ignored){}}
    }

    private String queryDisplayName(Uri uri){
        String name="video.mp4";
        try(android.database.Cursor c=getContentResolver().query(uri,null,null,null,null)){
            if(c!=null && c.moveToFirst()){int ix=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(ix>=0)name=c.getString(ix);}
        }catch(Exception ignored){}
        return name;
    }

    private void showApiKeyDialog(){
        EditText input=new EditText(this); input.setSingleLine(true); input.setHint("Paste Gemini API Key");
        input.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD );
        String old=getPreferences(0).getString("gemini_key","");
        input.setText(old);
        new AlertDialog.Builder(this).setTitle("Gemini API Key").setMessage("Your key is stored on this device. A network connection is required for AI processing.")
          .setView(input).setPositiveButton("Save",(d,w)->{getPreferences(0).edit().putString("gemini_key",input.getText().toString().trim()).apply();Toast.makeText(this,"API Key saved",Toast.LENGTH_SHORT).show();})
          .setNegativeButton("Cancel",null).show();
    }

    private void generateRecap(){
        if(selectedVideo==null){Toast.makeText(this,"အရင် Video ရွေးပါ",Toast.LENGTH_SHORT).show();return;}
        String key=getPreferences(0).getString("gemini_key","");
        if(key.isEmpty()){showApiKeyDialog();return;}
        final boolean burmese=languageSpinner.getSelectedItemPosition()==0;
        recapButton.setEnabled(false); recapText.setText("Video ကို AI ဆီပို့နေပါတယ်…\\nPlease keep the app open and maintain internet access.");
        executor.execute(()->{
            try{
                File video=copyUriToCache(selectedVideo);
                long duration=getVideoDurationMs(video);
                if(duration<=0)throw new Exception("Video duration unavailable");
                long targetDuration=Math.max(1000L,Math.round((duration/videoSpeed)*recapSpeed));
                JSONObject file=uploadVideo(video,key);
                String fileName=file.optString("name");
                String fileUri=file.optString("uri");
                String mime=file.optString("mimeType","video/mp4");
                waitForActive(fileName,key);
                String script=analyzeVideo(fileUri,mime,key,burmese,targetDuration);
                runOnUiThread(()->recapText.setText("AI Recap Script\\n\\n"+script+"\\n\\nအသံဖန်တီးနေပါတယ်…"));
                byte[] pcm=makeSpeech(script,key,burmese);
                byte[] wav=wrapPcmAsWav(pcm,24000,1);
                recapFile=new File(getCacheDir(),"vm2_recap.wav");
                try(FileOutputStream out=new FileOutputStream(recapFile)){out.write(wav);}
                String saved=saveAudio(wav,selectedName);
                runOnUiThread(()->{
                    recapText.setText("AI RECAP COMPLETED\\n\\n"+script+"\\n\\nAudio saved:\\n"+saved+"\\n\\nAudio ကို Music/VM2 Recap folder ထဲမှာ ရှာနိုင်ပါတယ်။");
                    Toast.makeText(this,"Recap Voice ထုတ်ပြီးပါပြီ",Toast.LENGTH_LONG).show();
                });
            }catch(Exception e){
                String msg=e.getMessage()==null?e.toString():e.getMessage();
                runOnUiThread(()->recapText.setText("AI Recap မအောင်မြင်ပါ။\\n"+msg));
            }finally{runOnUiThread(()->recapButton.setEnabled(true));}
        });
    }

    private void generateCaptions(){
        if(selectedVideo==null){Toast.makeText(this,"အရင် Video ရွေးပါ",Toast.LENGTH_SHORT).show();return;}
        String key=getPreferences(0).getString("gemini_key","");
        if(key.isEmpty()){showApiKeyDialog();return;}
        final boolean burmese=languageSpinner.getSelectedItemPosition()==0;
        recapText.setText("AI က Video အသံကို စစ်ဆေးပြီး SRT စာတန်းထိုး ထုတ်နေပါတယ်…");
        recapButton.setEnabled(false);
        executor.execute(()->{
            try{
                File video=copyUriToCache(selectedVideo);
                JSONObject file=uploadVideo(video,key);
                String name=file.optString("name"),uri=file.optString("uri"),mime=file.optString("mimeType","video/mp4");
                waitForActive(name,key);
                String srt=analyzeCaptions(uri,mime,key,burmese);
                String saved=saveCaptionFile(srt,selectedName);
                runOnUiThread(()->recapText.setText("AUTO CAPTION COMPLETED\n"+saved+"\n\n"+srt));
            }catch(Exception e){
                String msg=e.getMessage()==null?e.toString():e.getMessage();
                runOnUiThread(()->recapText.setText("Auto Caption မအောင်မြင်ပါ\n"+msg));
            }finally{runOnUiThread(()->recapButton.setEnabled(true));}
        });
    }

    private String analyzeCaptions(String uri,String mime,String key,boolean burmese)throws Exception{
        String language=burmese?"Burmese (Myanmar)":"English";
        String prompt="Listen to the entire video and produce accurate "+language+" subtitles as valid SRT. Preserve the original meaning, use short readable subtitle chunks, synchronize timestamps precisely to the spoken audio, start at 00:00:00,000, use sequential cue numbers, and do not add narration or explanations. Output ONLY SRT.";
        JSONObject parts=new JSONObject().put("parts",new JSONArray()
          .put(new JSONObject().put("text",prompt))
          .put(new JSONObject().put("file_data",new JSONObject().put("mime_type",mime).put("file_uri",uri))));
        JSONObject body=new JSONObject().put("contents",new JSONArray().put(parts))
          .put("generationConfig",new JSONObject().put("temperature",0.2).put("maxOutputTokens",12000));
        JSONObject response=postJson("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent?key="+URLEncoder.encode(key,"UTF-8"),body);
        JSONArray candidates=response.optJSONArray("candidates");
        if(candidates==null||candidates.length()==0)throw new Exception("AI SRT မရပါ: "+response);
        JSONArray outParts=candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        StringBuilder out=new StringBuilder();
        for(int i=0;i<outParts.length();i++)out.append(outParts.getJSONObject(i).optString("text",""));
        String result=out.toString().trim().replaceAll("^\u0060{3}\\w*\\s*","").replaceAll("\\s*\u0060{3}$","");
        if(!result.contains("-->"))throw new Exception("AI က SRT timestamp မထုတ်ပေးနိုင်ပါ");
        return result;
    }

    private String saveCaptionFile(String srt,String source)throws Exception{
        String base=source.replaceAll("\\.[^.]+$","").replaceAll("[^A-Za-z0-9_-]","_");
        String name="VM2_Captions_"+base+"_"+System.currentTimeMillis()+".srt";
        if(android.os.Build.VERSION.SDK_INT>=29){
            ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
            values.put(MediaStore.MediaColumns.MIME_TYPE,"application/x-subrip");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/VM2");
            Uri out=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
            if(out==null)throw new Exception("SRT ဖိုင်ဖန်တီးမရပါ");
            try(OutputStream stream=getContentResolver().openOutputStream(out)){stream.write(srt.getBytes("UTF-8"));}
            return "Downloads/VM2/"+name;
        }
        File dir=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),"VM2");
        if(!dir.exists())dir.mkdirs();File out=new File(dir,name);
        try(FileOutputStream stream=new FileOutputStream(out)){stream.write(srt.getBytes("UTF-8"));}
        return out.getAbsolutePath();
    }

    private void showMixSettingsDialog(){
        LinearLayout holder=new LinearLayout(this);holder.setOrientation(LinearLayout.VERTICAL);
        addMixControls(holder);
        new AlertDialog.Builder(this).setTitle("Audio / Speed Mix").setView(holder)
          .setPositiveButton("Done",null).show();
    }

    private File copyUriToCache(Uri uri)throws Exception{
        File f=File.createTempFile("vm2_video_",".mp4",getCacheDir());
        try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(f)){
            if(in==null)throw new Exception("Cannot read selected video");
            byte[] b=new byte[1024*1024];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
        }
        return f;
    }

    private JSONObject uploadVideo(File file,String key)throws Exception{
        String mime="video/mp4";
        HttpURLConnection start=(HttpURLConnection)new URL("https://generativelanguage.googleapis.com/upload/v1beta/files?key="+URLEncoder.encode(key,"UTF-8")).openConnection();
        start.setRequestMethod("POST");start.setDoOutput(true);start.setConnectTimeout(30000);start.setReadTimeout(30000);
        start.setRequestProperty("X-Goog-Upload-Protocol","resumable");start.setRequestProperty("X-Goog-Upload-Command","start");
        start.setRequestProperty("X-Goog-Upload-Header-Content-Length",String.valueOf(file.length()));
        start.setRequestProperty("X-Goog-Upload-Header-Content-Type",mime);start.setRequestProperty("Content-Type","application/json");
        byte[] meta=new JSONObject().put("file",new JSONObject().put("display_name",file.getName())).toString().getBytes("UTF-8");
        try(OutputStream o=start.getOutputStream()){o.write(meta);}
        int code=start.getResponseCode();if(code<200||code>=300)throw new Exception("Video upload start failed: "+readResponse(start));
        String uploadUrl=start.getHeaderField("X-Goog-Upload-URL");start.disconnect();
        if(uploadUrl==null)throw new Exception("Google upload URL မရပါ");
        HttpURLConnection up=(HttpURLConnection)new URL(uploadUrl).openConnection();
        up.setRequestMethod("POST");up.setDoOutput(true);up.setConnectTimeout(60000);up.setReadTimeout(120000);
        up.setRequestProperty("Content-Length",String.valueOf(file.length()));up.setRequestProperty("X-Goog-Upload-Offset","0");
        up.setRequestProperty("X-Goog-Upload-Command","upload, finalize");up.setFixedLengthStreamingMode(file.length());
        try(InputStream in=new FileInputStream(file);OutputStream out=up.getOutputStream()){byte[] b=new byte[1024*1024];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
        int c=up.getResponseCode();String body=readResponse(up);up.disconnect();
        if(c<200||c>=300)throw new Exception("Video upload failed: "+body);
        JSONObject obj=new JSONObject(body).optJSONObject("file");if(obj==null)throw new Exception("Upload response missing file");
        return obj;
    }

    private void waitForActive(String name,String key)throws Exception{
        for(int i=0;i<60;i++){
            HttpURLConnection c=(HttpURLConnection)new URL("https://generativelanguage.googleapis.com/v1beta/"+name+"?key="+URLEncoder.encode(key,"UTF-8")).openConnection();
            c.setConnectTimeout(20000);c.setReadTimeout(30000);
            int code=c.getResponseCode();String body=readResponse(c);c.disconnect();
            if(code<200||code>=300)throw new Exception("File status error: "+body);
            JSONObject f=new JSONObject(body);String state=f.optString("state");
            if("ACTIVE".equals(state))return;if("FAILED".equals(state))throw new Exception("Google က Video processing မလုပ်နိုင်ပါ");
            Thread.sleep(5000);
        }
        throw new Exception("Video processing အချိန်ကြာလွန်းနေပါတယ်။ ပြန်ကြိုးစားပါ");
    }

    private String analyzeVideo(String uri,String mime,String key,boolean burmese,long targetDurationMs)throws Exception{
        String language=burmese?"natural conversational Burmese (Myanmar language)":"natural fluent English";
        double seconds=targetDurationMs/1000.0;
        int targetWords=(int)Math.max(20,Math.round(seconds*(burmese?2.4:2.35)));
        String prompt="You are an expert audiovisual recap writer. Watch the ENTIRE video and create an accurate, engaging recap in "+language+". Start with a strong hook, narrate visible events chronologically, never invent details or reveal later events early. STRICT DURATION: target narration is "+String.format(java.util.Locale.US,"%.1f",seconds)+" seconds; aim for approximately "+targetWords+" spoken words/speech units at a natural pace. No filler. Output ONLY narration.";
        JSONObject partFile=new JSONObject().put("file_data",new JSONObject().put("mime_type",mime).put("file_uri",uri));
        JSONObject partText=new JSONObject().put("text",prompt);
        JSONObject body=new JSONObject().put("contents",new JSONArray().put(new JSONObject().put("parts",new JSONArray().put(partText).put(partFile))))
          .put("generationConfig",new JSONObject().put("temperature",0.75).put("maxOutputTokens",5000));
        JSONObject response=postJson("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent?key="+URLEncoder.encode(key,"UTF-8"),body);
        JSONArray candidates=response.optJSONArray("candidates");if(candidates==null||candidates.length()==0)throw new Exception("AI script မရပါ: "+response);
        JSONObject content=candidates.getJSONObject(0).optJSONObject("content");JSONArray parts=content==null?null:content.optJSONArray("parts");
        StringBuilder s=new StringBuilder();if(parts!=null)for(int i=0;i<parts.length();i++)s.append(parts.getJSONObject(i).optString("text",""));
        String script=s.toString().trim();if(script.isEmpty())throw new Exception("AI က Recap Script မထုတ်ပေးနိုင်ပါ");return script;
    }

    private byte[] makeSpeech(String script,String key,boolean burmese)throws Exception{
        JSONObject speechConfig=new JSONObject().put("voiceConfig",new JSONObject().put("prebuiltVoiceConfig",new JSONObject().put("voiceName","Kore")))
          .put("languageCode",burmese?"my-MM":"en-US");
        JSONObject part=new JSONObject().put("text","Read the following narration naturally with expressive documentary recap delivery. Use clear pronunciation, emotionally appropriate pacing, suspense where suitable, and no extra words.\\n\\n"+script);
        JSONObject body=new JSONObject().put("contents",new JSONArray().put(new JSONObject().put("parts",new JSONArray().put(part))))
          .put("generationConfig",new JSONObject().put("responseModalities",new JSONArray().put("AUDIO")).put("speechConfig",speechConfig));
        JSONObject response=postJson("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash-tts:generateContent?key="+URLEncoder.encode(key,"UTF-8"),body);
        JSONArray candidates=response.optJSONArray("candidates");if(candidates==null||candidates.length()==0)throw new Exception("TTS audio မရပါ: "+response);
        JSONArray parts=candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        for(int i=0;i<parts.length();i++){
            JSONObject inline=parts.getJSONObject(i).optJSONObject("inlineData");
            if(inline!=null && inline.has("data"))return Base64.decode(inline.getString("data"),Base64.DEFAULT);
        }
        throw new Exception("TTS response ထဲမှာ audio မပါပါ");
    }

    private JSONObject postJson(String address,JSONObject body)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();
        c.setRequestMethod("POST");c.setDoOutput(true);c.setConnectTimeout(30000);c.setReadTimeout(180000);
        c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
        byte[] bytes=body.toString().getBytes("UTF-8");c.setFixedLengthStreamingMode(bytes.length);
        try(OutputStream out=c.getOutputStream()){out.write(bytes);}
        int code=c.getResponseCode();String response=readResponse(c);c.disconnect();
        if(code<200||code>=300)throw new Exception("Gemini API error ("+code+"): "+response);
        return new JSONObject(response);
    }

    private String readResponse(HttpURLConnection c)throws Exception{
        InputStream in=(c.getResponseCode()>=400)?c.getErrorStream():c.getInputStream();
        if(in==null)return "";ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
        while((n=in.read(b))!=-1)out.write(b,0,n);in.close();return out.toString("UTF-8");
    }

    private long getVideoDurationMs(File file)throws Exception{
        MediaMetadataRetriever r=new MediaMetadataRetriever();
        try{r.setDataSource(file.getAbsolutePath());String d=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);return d==null?0:Long.parseLong(d);}finally{r.release();}
    }
    private byte[] wrapPcmAsWav(byte[] pcm,int sampleRate,int channels){
        int n=pcm.length;ByteBuffer b=ByteBuffer.allocate(44+n).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[]{'R','I','F','F'});b.putInt(36+n);b.put(new byte[]{'W','A','V','E'});b.put(new byte[]{'f','m','t',' '});
        b.putInt(16);b.putShort((short)1);b.putShort((short)channels);b.putInt(sampleRate);
        b.putInt(sampleRate*channels*2);b.putShort((short)(channels*2));b.putShort((short)16);
        b.put(new byte[]{'d','a','t','a'});b.putInt(n);b.put(pcm);return b.array();
    }
    private String saveAudio(byte[] wav,String source)throws Exception{
        String base=source.replaceAll("\\.[^.]+$","").replaceAll("[^A-Za-z0-9_-]","_");
        String name="VM2_Recap_"+base+"_"+System.currentTimeMillis()+".wav";
        if(android.os.Build.VERSION.SDK_INT>=29){
            ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
            values.put(MediaStore.MediaColumns.MIME_TYPE,"audio/wav");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_MUSIC+"/VM2 Recap");
            Uri out=getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,values);
            if(out==null)throw new Exception("Audio file create မလုပ်နိုင်ပါ");
            try(OutputStream stream=getContentResolver().openOutputStream(out)){stream.write(wav);}
            return "Music/VM2 Recap/"+name;
        }else{
            File dir=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),"VM2 Recap");
            if(!dir.exists())dir.mkdirs();File out=new File(dir,name);
            try(FileOutputStream stream=new FileOutputStream(out)){stream.write(wav);}
            return out.getAbsolutePath();
        }
    }


    private TextView mixSettings;
    private void addMixControls(LinearLayout root) {
        ScrollView settingsScroll=new ScrollView(this);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        TextView h=new TextView(this);h.setText("MIX / SPEED SETTINGS");h.setTextColor(Color.WHITE);h.setTextSize(16);panel.addView(h);
        mixSettings=new TextView(this);mixSettings.setTextColor(0xffcbd5e1);panel.addView(mixSettings);
        addMixSlider(panel,"Original Video Volume",35,0,100,v->{originalVolume=v;if(player!=null)player.setVolume(v/100f);refreshMixSettings();});
        addMixSlider(panel,"AI Recap Volume",100,0,100,v->{recapVolume=v;refreshMixSettings();});
        addMixSlider(panel,"Video Speed",100,25,200,v->{videoSpeed=v/100f;if(player!=null)player.setPlaybackParameters(new PlaybackParameters(videoSpeed,1f));refreshMixSettings();});
        addMixSlider(panel,"Original Audio Speed",100,50,200,v->{originalAudioSpeed=v/100f;refreshMixSettings();});
        addMixSlider(panel,"AI Recap Script Target Speed",100,50,200,v->{recapSpeed=v/100f;refreshMixSettings();});
        addMixSlider(panel,"Selected Voice MP3 Volume",100,0,100,v->{voiceVolume=v;if(voicePlayer!=null)voicePlayer.setVolume(v/100f);refreshMixSettings();});
        addMixSlider(panel,"Selected Voice MP3 Speed",100,25,300,v->{voiceSpeed=v/100f;if(voicePlayer!=null)voicePlayer.setPlaybackParameters(new PlaybackParameters(voiceSpeed,1f));refreshMixSettings();});
        settingsScroll.addView(panel);root.addView(settingsScroll,new LinearLayout.LayoutParams(-1,dp(220)));
        refreshMixSettings();
    }
    private interface MixChange { void changed(int value); }
    private void addMixSlider(LinearLayout root,String name,int initial,int min,int max,MixChange callback) {
        TextView label=new TextView(this);label.setText(name);label.setTextColor(0xffe6eaf2);root.addView(label);
        SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(initial-min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int p,boolean user){if(user)callback.changed(p+min);}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        root.addView(bar,new LinearLayout.LayoutParams(-1,dp(30)));
    }
    private void refreshMixSettings() {
        if(mixSettings!=null)mixSettings.setText("Original "+originalVolume+"% | AI Recap "+recapVolume+"% | MP3 "+voiceVolume+"%\\nVideo "+videoSpeed+"x | MP3 "+voiceSpeed+"x | Script target "+recapSpeed+"x");
    }
    private void installCropGestures(){
        final float[] lastX={0f},lastY={0f};
        final boolean[] scaling={false};
        ScaleGestureDetector detector=new ScaleGestureDetector(this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){
                cropScale=Math.max(1f,Math.min(4f,cropScale*d.getScaleFactor()));
                clampCropCenter();applyVideoEffects();return true;
            }
            @Override public boolean onScaleBegin(ScaleGestureDetector d){scaling[0]=true;return true;}
            @Override public void onScaleEnd(ScaleGestureDetector d){scaling[0]=false;}
        });
        preview.setOnTouchListener((view,event)->{
            detector.onTouchEvent(event);
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    lastX[0]=event.getX();lastY[0]=event.getY();return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                    scaling[0]=true;return true;
                case MotionEvent.ACTION_MOVE:
                    if(event.getPointerCount()==1 && !detector.isInProgress() && cropScale>1.001f){
                        float dx=event.getX()-lastX[0],dy=event.getY()-lastY[0];
                        float half=1f/cropScale;
                        cropCenterX-=2f*dx/Math.max(1f,view.getWidth());
                        cropCenterY+=2f*dy/Math.max(1f,view.getHeight());
                        clampCropCenter();applyVideoEffects();
                    }
                    lastX[0]=event.getX();lastY[0]=event.getY();return true;
                case MotionEvent.ACTION_POINTER_UP:
                    lastX[0]=event.getX(0);lastY[0]=event.getY(0);return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    scaling[0]=false;return true;
            }
            return true;
        });
    }
    private void clampCropCenter(){
        float half=1f/Math.max(1f,cropScale);
        cropCenterX=Math.max(-1f+half,Math.min(1f-half,cropCenterX));
        cropCenterY=Math.max(-1f+half,Math.min(1f-half,cropCenterY));
    }

    private void applyVideoEffects(){
        if(player==null)return;
        try{
            // Install the same effect chain used by export. ExoPlayer updates
            // the GL effect pipeline for subsequent frames during playback.
            player.setVideoEffects(buildVideoEffects());
            if(selectedVideo!=null && player.getPlaybackState()==Player.STATE_READY && !player.isPlaying()){
                long position=Math.max(0,player.getCurrentPosition());
                player.seekTo(position); // request a fresh frame while paused
            }
        }catch(Exception e){
            info.setText("Effect preview error: "+e.getMessage());
            Toast.makeText(this,"Effect preview မရပါ: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }
    private java.util.List<Effect> buildVideoEffects(){
        java.util.ArrayList<Effect> effects=new java.util.ArrayList<>();
        effects.add(Presentation.createForAspectRatio(outputAspect,Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP));
        if(cropScale>1.001f){
            float half=1f/cropScale;
            float cx=Math.max(-1f+half,Math.min(1f-half,cropCenterX));
            float cy=Math.max(-1f+half,Math.min(1f-half,cropCenterY));
            effects.add(new Crop(cx-half,cx+half,cy-half,cy+half));
        }
        if(blurSigma>0.05f)effects.add(new GaussianBlurWithFrameOverlaid(blurSigma,1f-blurCoverageX*0.9f,1f-blurCoverageY*0.9f));
        if(Math.abs(brightness)>0.001f)effects.add(new Brightness(brightness));
        if(Math.abs(contrast-1f)>0.001f)effects.add(new Contrast(contrast-1f));
        if(redScale!=1f||greenScale!=1f||blueScale!=1f)effects.add(new RgbAdjustment.Builder().setRedScale(redScale).setGreenScale(greenScale).setBlueScale(blueScale).build());
        return effects;
    }
    private void showColorDialog(){
        LinearLayout box=new LinearLayout(this);box.setPadding(dp(18),dp(8),dp(18),dp(8));box.setOrientation(LinearLayout.VERTICAL);
        addEffectSlider(box,"Brightness",-100,100,Math.round(brightness*100),v->{brightness=v/100f;applyVideoEffects();});
        addEffectSlider(box,"Contrast",50,200,Math.round(contrast*100),v->{contrast=v/100f;applyVideoEffects();});
        addEffectSlider(box,"Red tone",50,150,Math.round(redScale*100),v->{redScale=v/100f;applyVideoEffects();});
        addEffectSlider(box,"Green tone",50,150,Math.round(greenScale*100),v->{greenScale=v/100f;applyVideoEffects();});
        addEffectSlider(box,"Blue tone",50,150,Math.round(blueScale*100),v->{blueScale=v/100f;applyVideoEffects();});
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        new AlertDialog.Builder(this).setTitle("Color Effect • Live Preview").setView(scroll).setPositiveButton("Done",null).setNegativeButton("Reset",(d,w)->{brightness=0;contrast=1;redScale=greenScale=blueScale=1;applyVideoEffects();}).show();
    }
    private interface EffectChange{void changed(int value);}
    private void addEffectSlider(LinearLayout box,String title,int min,int max,int initial,EffectChange change){
        TextView label=new TextView(this);label.setText(title+": "+initial);label.setTextColor(Color.WHITE);box.addView(label);
        SeekBar bar=new SeekBar(this);bar.setMax(max-min);bar.setProgress(Math.max(0,Math.min(max-min,initial-min)));box.addView(bar);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){int v=p+min;label.setText(title+": "+v);change.changed(v);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
    }

    private AudioProcessor gainProcessor(float volume) {
        final float gain=Math.max(0f,Math.min(1f,volume));
        return new GainProcessor(new GainProcessor.GainProvider() {
            public float getGainFactorAtSamplePosition(long samplePosition,int sampleRate){return gain;}
            public long isUnityUntil(long samplePosition,int sampleRate){return gain==1f?C.TIME_END_OF_SOURCE:C.TIME_UNSET;}
        });
    }
    private AudioProcessor sonicProcessor(float speed) {
        SonicAudioProcessor processor=new SonicAudioProcessor();
        processor.setSpeed(speed);processor.setPitch(1f);return processor;
    }
    private AudioProcessor channelMixer() {
        ChannelMixingAudioProcessor mixer=new ChannelMixingAudioProcessor();
        mixer.putChannelMixingMatrix(ChannelMixingMatrix.createForConstantPower(1,1));
        mixer.putChannelMixingMatrix(ChannelMixingMatrix.createForConstantPower(2,1));
        mixer.putChannelMixingMatrix(ChannelMixingMatrix.createForConstantPower(6,1));
        return mixer;
    }
    private SpeedProvider fixedSpeed(float speed) {
        return new SpeedProvider() {
            public float getSpeed(long presentationTimeUs){return speed;}
            public long getNextSpeedChangeTimeUs(long timeUs){return C.TIME_END_OF_SOURCE;}
        };
    }
    private void exportMixedVideo() {
        if(selectedVideo==null){Toast.makeText(this,"အရင် Video ရွေးပါ",Toast.LENGTH_SHORT).show();return;}
        if(selectedVoiceUri==null&&(recapFile==null||!recapFile.exists())){Toast.makeText(this,"MP3 Voice ရွေးပါ သို့မဟုတ် AI Recap ထုတ်ပါ",Toast.LENGTH_SHORT).show();return;}
        recapText.setText("MP4 Export စတင်နေပါတယ်…");
        executor.execute(()->{
            try {
                File source=copyUriToCache(selectedVideo);
                long sourceDuration=getVideoDurationMs(source);
                long outputDuration=Math.max(1000L,Math.round(sourceDuration/videoSpeed));
                File voiceSource=selectedVoiceUri!=null?copyUriToCache(selectedVoiceUri):recapFile;
                long voiceDurationMs=getVideoDurationMs(voiceSource);
                if(voiceDurationMs<=0)throw new Exception("Selected voice duration could not be read");
                double recapDuration=voiceDurationMs/1000.0;
                final boolean usingSelectedMp3=selectedVoiceUri!=null;
                float exportSpeed;
                if(usingSelectedMp3) {
                    exportSpeed=voiceSpeed;
                } else {
                    exportSpeed=recapDuration>0?(float)(recapDuration/(outputDuration/1000.0)):1f;
                    exportSpeed=Math.max(0.25f,Math.min(4f,exportSpeed));
                }
                final float finalExportSpeed=exportSpeed;
                final int exportVoiceVolume=usingSelectedMp3?voiceVolume:recapVolume;
                long outputDurationUs=outputDuration*1000L;
                EditedMediaItem video=new EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(source)))
                    .setDurationUs(sourceDuration*1000L).setRemoveAudio(true).setSpeed(fixedSpeed(videoSpeed))
                    .setEffects(new Effects(Collections.emptyList(),buildVideoEffects())).build();
                long originalClipUs=Math.min(sourceDuration*1000L,Math.round(outputDurationUs*originalAudioSpeed));
                EditedMediaItem originalAudio=new EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(source)))
                    .setDurationUs(Math.max(1L,originalClipUs)).setRemoveVideo(true)
                    .setEffects(new Effects(Arrays.asList(new ToInt16PcmAudioProcessor(),channelMixer(),sonicProcessor(originalAudioSpeed),gainProcessor(originalVolume/100f)),Collections.emptyList()))
                    .build();
                long voiceClipUs=Math.min(Math.max(1L,voiceDurationMs*1000L),Math.max(1L,Math.round(outputDurationUs*finalExportSpeed)));
                EditedMediaItem recapAudio=new EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(voiceSource)))
                    .setDurationUs(voiceClipUs).setRemoveVideo(true)
                    .setEffects(new Effects(Arrays.asList(new ToInt16PcmAudioProcessor(),channelMixer(),sonicProcessor(finalExportSpeed),gainProcessor(exportVoiceVolume/100f)),Collections.emptyList()))
                    .build();
                EditedMediaItemSequence videoSequence=EditedMediaItemSequence.withVideoFrom(Collections.singletonList(video));
                EditedMediaItemSequence originalSequence=EditedMediaItemSequence.withAudioFrom(Collections.singletonList(originalAudio));
                EditedMediaItemSequence recapSequence=EditedMediaItemSequence.withAudioFrom(Collections.singletonList(recapAudio));
                Composition composition=new Composition.Builder(videoSequence,new EditedMediaItemSequence[]{originalSequence,recapSequence}).build();
                File outDir=getExternalFilesDir(Environment.DIRECTORY_MOVIES);if(outDir==null)outDir=getCacheDir();
                File output=new File(outDir,"VM2_Mixed_"+System.currentTimeMillis()+".mp4");
                Transformer transformer=new Transformer.Builder(this).addListener(new Transformer.Listener() {
                    @Override public void onCompleted(Composition c,ExportResult result) {
                        try {
                            ContentValues values=new ContentValues();
                            values.put(MediaStore.Video.Media.DISPLAY_NAME,output.getName());
                            values.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");
                            if(android.os.Build.VERSION.SDK_INT>=29)values.put(MediaStore.Video.Media.RELATIVE_PATH,Environment.DIRECTORY_MOVIES+"/VM2");
                            Uri destination=getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);
                            if(destination==null)throw new Exception("MediaStore output မဖန်တီးနိုင်ပါ");
                            try(InputStream in=new FileInputStream(output);OutputStream out=getContentResolver().openOutputStream(destination)) {
                                byte[] buffer=new byte[65536];int count;while((count=in.read(buffer))!=-1)out.write(buffer,0,count);
                            }
                            runOnUiThread(()->recapText.setText("MP4 EXPORT COMPLETED\\nMovies/VM2/"+output.getName()+"\\nVideo speed: "+videoSpeed+"x\\nOriginal volume: "+originalVolume+"%\\nRecap volume: "+recapVolume+"%\\nRecap fit speed: "+String.format(java.util.Locale.US,"%.2f",finalExportSpeed)+"x"));
                        } catch(Exception e) {runOnUiThread(()->recapText.setText("MP4 သိမ်းဆည်းမှု မအောင်မြင်ပါ: "+e.getMessage()));}
                    }
                    @Override public void onError(Composition c,ExportResult result,ExportException error) {
                        runOnUiThread(()->recapText.setText("MP4 Export မအောင်မြင်ပါ: "+error.getMessage()));
                    }
                }).build();
                transformer.start(composition,output.getAbsolutePath());
            } catch(Exception e) {
                String message=e.getMessage()==null?e.toString():e.getMessage();
                runOnUiThread(()->recapText.setText("Export မစတင်နိုင်ပါ: "+message));
            }
        });
    }

    private void togglePlayback(){if(selectedVideo==null){Toast.makeText(this,"အရင် Video ရွေးပါ",Toast.LENGTH_SHORT).show();return;}if(player.isPlaying()||(voicePlayer!=null&&voicePlayer.isPlaying())){pausePlayback();return;}player.setVolume(originalVolume/100f);player.setPlaybackParameters(new PlaybackParameters(videoSpeed,1f));applyVideoEffects();if(player.getPlaybackState()==Player.STATE_IDLE)player.prepare();player.play();Uri audioUri=selectedVoiceUri!=null?selectedVoiceUri:(recapFile!=null&&recapFile.exists()?Uri.fromFile(recapFile):null);if(audioUri!=null){if(voicePlayer==null){voicePlayer=new ExoPlayer.Builder(this).build();voicePlayer.setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT,true);}Uri current=voicePlayer.getCurrentMediaItem()==null?null:voicePlayer.getCurrentMediaItem().localConfiguration.uri;if(!audioUri.equals(current)){voicePlayer.setMediaItem(MediaItem.fromUri(audioUri));voicePlayer.prepare();}voicePlayer.setVolume(voiceVolume/100f);voicePlayer.setPlaybackParameters(new PlaybackParameters(voiceSpeed,1f));voicePlayer.seekTo(player.getCurrentPosition());voicePlayer.play();}playButton.setText("Ⅱ Playing All");}
    private void pausePlayback(){if(player!=null)player.pause();if(voicePlayer!=null)voicePlayer.pause();if(playButton!=null)playButton.setText("▶ Play All");}
    private void stopPlayback(){if(player!=null&&selectedVideo!=null){player.pause();player.seekTo(0);}if(voicePlayer!=null){voicePlayer.pause();voicePlayer.seekTo(0);}playButton.setText("▶ Play All");}
    private void restartPlayback(){if(player!=null&&selectedVideo!=null){stopPlayback();togglePlayback();}}
    private void seekBy(long ms){if(player!=null&&selectedVideo!=null)player.seekTo(Math.max(0,player.getCurrentPosition()+ms));}
    @Override protected void onStop(){super.onStop();if(player!=null)player.pause();if(voicePlayer!=null)voicePlayer.pause();}
    @Override protected void onDestroy(){if(preview!=null)preview.setPlayer(null);if(player!=null){player.release();player=null;}if(voicePlayer!=null){voicePlayer.release();voicePlayer=null;}executor.shutdown();super.onDestroy();}
}