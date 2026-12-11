package com.vm2.app;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.graphics.Color;import android.view.*;import android.widget.*;
public class MainActivity extends Activity{
 VideoView vv; Uri uri; Button play; TextView info;
 int d(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 Button btn(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff344054));b.setOnClickListener(v->r.run());return b;}
 public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(0xff101522);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(d(8),d(8),d(8),d(8));root.setBackgroundColor(0xff101522);
 TextView head=new TextView(this);head.setText("VM2  •  VIDEO EDITOR");head.setTextColor(-1);head.setTextSize(19);root.addView(head,new LinearLayout.LayoutParams(-1,d(48)));
 LinearLayout row=new LinearLayout(this);row.setOrientation(0);LinearLayout left=new LinearLayout(this);left.setOrientation(1);left.setBackgroundColor(Color.BLACK);
 vv=new VideoView(this);vv.setBackgroundColor(Color.BLACK);left.addView(vv,new LinearLayout.LayoutParams(-1,d(210)));
 info=new TextView(this);info.setText("No video selected");info.setTextColor(-1);info.setGravity(17);left.addView(info,new LinearLayout.LayoutParams(-1,d(40)));
 LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1.5f);lp.setMargins(0,0,d(6),0);row.addView(left,lp);
 ScrollView sc=new ScrollView(this);LinearLayout controls=new LinearLayout(this);controls.setOrientation(1);
 controls.addView(btn("＋ Select Video",()->pick()),new LinearLayout.LayoutParams(-1,d(52)));
 play=btn("▶ Play",()->toggle());controls.addView(play,new LinearLayout.LayoutParams(-1,d(52)));
 controls.addView(btn("Ⅱ Pause",()->{if(vv.isPlaying()){vv.pause();play.setText("▶ Play");}}),new LinearLayout.LayoutParams(-1,d(52)));
 controls.addView(btn("■ Stop",()->{if(uri!=null){vv.stopPlayback();vv.setVideoURI(uri);play.setText("▶ Play");}}),new LinearLayout.LayoutParams(-1,d(52)));
 controls.addView(btn("↺ Restart",()->{if(uri!=null){vv.seekTo(0);vv.start();}}),new LinearLayout.LayoutParams(-1,d(52)));
 controls.addView(btn("＋10 sec",()->vv.seekTo(vv.getCurrentPosition()+10000)),new LinearLayout.LayoutParams(-1,d(52)));
 controls.addView(btn("−10 sec",()->vv.seekTo(Math.max(0,vv.getCurrentPosition()-10000))),new LinearLayout.LayoutParams(-1,d(52)));
 sc.addView(controls);row.addView(sc,new LinearLayout.LayoutParams(0,d(302),1));root.addView(row);setContentView(root);
 vv.setOnPreparedListener(mp->{info.setText("Video ready • preview loaded");play.setText("▶ Play");vv.seekTo(1);vv.start();new Handler().postDelayed(()->{if(vv!=null&&vv.isPlaying()){vv.pause();vv.seekTo(1);}},180);});vv.setOnCompletionListener(mp->play.setText("▶ Play"));vv.setOnErrorListener((mp,w,e)->{info.setText("Unsupported video. Try MP4 H.264.");return true;});
 }
 void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,7);}
 protected void onActivityResult(int r,int c,Intent data){super.onActivityResult(r,c,data);if(r==7&&c==-1&&data!=null){uri=data.getData();try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}info.setText("Loading…");vv.setVideoURI(uri);vv.setMediaController(new MediaController(this));vv.requestFocus();}}
 void toggle(){if(uri==null){pick();return;}if(vv.isPlaying()){vv.pause();play.setText("▶ Play");}else{vv.start();play.setText("Ⅱ Playing");}}
}