package com.myvoiceai.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import okhttp3.*;
import okio.ByteString;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private EditText textInput, fileName;
    private Spinner voiceSpinner, effectSpinner, qualitySpinner;
    private TextView status, folderText, speedValue, pitchValue;
    private SeekBar speedBar, pitchBar;
    private Button generate;
    private Uri folderUri;
    private static final int PICK_FOLDER = 42;
    private static final String TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4";
    private static final String CHROMIUM_VERSION = "155.0.4283.45";
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS).readTimeout(0, TimeUnit.MILLISECONDS).build();
    private final String[] voiceNames = {"မြန်မာ • မိန်းကလေး", "မြန်မာ • ယောက်ျားလေး", "English • US Female", "English • US Male"};
    private final String[] voiceIds = {"my-MM-NilarNeural", "my-MM-ThihaNeural", "en-US-AriaNeural", "en-US-GuyNeural"};
    private final String[] locales = {"my-MM", "my-MM", "en-US", "en-US"};
    private final String[] effects = {"မူရင်းသဘာဝအသံ", "လူကြီးဆန် • နက်ရှိုင်း", "ကလေးဆန် • မြင့်မား", "ချိုသာနူးညံ့", "ကြည်လင်ပြတ်သား", "ဩဇာရှိ • အားကောင်း"};
    private final int[] presetRate = {100, 82, 120, 92, 100, 88};
    private final int[] presetPitch = {0, -20, 20, 12, 5, -12};
    private final int[] presetVolume = {0, 0, 0, -8, 5, 20};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(13, 20, 45));
        getWindow().setNavigationBarColor(Color.rgb(13, 20, 45));
        buildUi();
    }

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(1, stroke);
        return d;
    }
    private TextView label(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(Color.rgb(45,55,85));
        t.setTextSize(14); t.setTypeface(null, Typeface.BOLD); t.setPadding(2,12,2,5); return t;
    }
    private TextView section(String s) {
        TextView t = label(s); t.setTextColor(Color.rgb(35,48,88)); t.setTextSize(16); return t;
    }
    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = vertical();
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF101A3A,0xFF243B70,0xFF10172E});
        page.setBackground(bg); page.setPadding(18,22,18,28);
        LinearLayout hero = vertical(); hero.setGravity(Gravity.CENTER);
        TextView logo = new TextView(this); logo.setText("♫"); logo.setTextSize(38); logo.setTextColor(0xFF76E5FF);
        logo.setGravity(Gravity.CENTER); logo.setBackground(shape(0x332FD9FF,100,0x6676E5FF));
        LinearLayout.LayoutParams lpLogo = new LinearLayout.LayoutParams(82,82); lpLogo.bottomMargin=10; hero.addView(logo,lpLogo);
        TextView title = new TextView(this); title.setText("MY VOICE AI"); title.setTextSize(27);
        title.setTextColor(Color.WHITE); title.setTypeface(null,Typeface.BOLD); title.setGravity(Gravity.CENTER); hero.addView(title);
        TextView subtitle = new TextView(this); subtitle.setText("သင့်စာသားကို အသံအဖြစ် ဖန်တီးပါ");
        subtitle.setTextColor(0xFFB8C9F0); subtitle.setTextSize(14); subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0,5,0,18); hero.addView(subtitle); page.addView(hero);

        LinearLayout card = vertical(); card.setPadding(18,14,18,18);
        card.setBackground(shape(0xFFF5F8FF,26,0xFFB9D8FF));
        TextView head = section("အသံဖန်တီးမှု စနစ်"); card.addView(head);
        card.addView(label("အသံ (Voice)"));
        voiceSpinner = spinner(voiceNames); card.addView(voiceSpinner);
        card.addView(label("အသံပုံစံ (Voice Effect)"));
        effectSpinner = spinner(effects); card.addView(effectSpinner);
        effectSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> p) {}
            public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                if(speedBar!=null) speedBar.setProgress(presetRate[pos]-70); if(pitchBar!=null) pitchBar.setProgress(presetPitch[pos]+8);
            }
        });

        card.addView(label("စာသားထည့်ရန်"));
        textInput = new EditText(this); textInput.setHint("အသံထွက်စေချင်တဲ့ စာသားကို ဒီမှာရေးပါ...");
        textInput.setTextSize(16); textInput.setTextColor(0xFF18213D); textInput.setHintTextColor(0xFF8994AD);
        textInput.setGravity(Gravity.TOP|Gravity.START); textInput.setMinLines(6); textInput.setPadding(14,14,14,14);
        textInput.setBackground(shape(Color.WHITE,16,0xFFD6E0F0));
        LinearLayout.LayoutParams inputP = new LinearLayout.LayoutParams(-1,-2); inputP.topMargin=6; card.addView(textInput,inputP);

        card.addView(label("အသံအမြန်နှုန်း"));
        speedValue = new TextView(this); speedValue.setText("100%"); speedValue.setTextColor(0xFF465778); card.addView(speedValue);
        speedBar = new SeekBar(this); speedBar.setMax(60); speedBar.setProgress(30); card.addView(speedBar);
        speedBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int p,boolean u){speedValue.setText((p+70)+"%");}
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        });
        card.addView(label("အသံအနိမ့် / အမြင့် (Pitch)"));
        pitchValue = new TextView(this); pitchValue.setText("0"); pitchValue.setTextColor(0xFF465778); card.addView(pitchValue);
        pitchBar = new SeekBar(this); pitchBar.setMax(16); pitchBar.setProgress(8); card.addView(pitchBar);
        pitchBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int p,boolean u){int n=p-8;pitchValue.setText((n>0?"+":"")+n);}
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        });

        card.addView(label("MP3 အသံအရည်အသွေး"));
        qualitySpinner = spinner(new String[]{"High • 24 kHz / 96 kbps","Ultra • 48 kHz / 192 kbps"});
        card.addView(qualitySpinner);
        card.addView(label("MP3 ဖိုင်အမည်"));
        fileName = new EditText(this); fileName.setSingleLine(true); fileName.setText("My_Voice");
        fileName.setTextSize(15); fileName.setPadding(14,10,14,10); fileName.setBackground(shape(Color.WHITE,14,0xFFD6E0F0));
        card.addView(fileName);
        card.addView(label("သိမ်းဆည်းမည့်နေရာ"));
        LinearLayout folderRow = new LinearLayout(this); folderRow.setGravity(Gravity.CENTER_VERTICAL);
        folderText = new TextView(this); folderText.setText("Downloads (မူလနေရာ)"); folderText.setTextColor(0xFF465778);
        folderRow.addView(folderText,new LinearLayout.LayoutParams(0,-2,1));
        Button pick = new Button(this); pick.setText("📁 ရွေးရန်"); pick.setTextSize(12); folderRow.addView(pick);
        pick.setOnClickListener(v -> pickFolder()); card.addView(folderRow);

        generate = new Button(this); generate.setText("♫   MP3 အသံဖန်တီးရန်");
        generate.setAllCaps(false); generate.setTextSize(17); generate.setTextColor(Color.WHITE);
        generate.setTypeface(null,Typeface.BOLD); generate.setBackground(shape(0xFF176FE5,18,0));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1,58); bp.topMargin=22; card.addView(generate,bp);
        status = new TextView(this); status.setText("Internet ချိတ်ဆက်ပြီး စာသားထည့်ပါ။");
        status.setTextColor(0xFF465778); status.setTextSize(13); status.setPadding(4,14,4,0); card.addView(status);
        generate.setOnClickListener(v -> generateAudio());
        page.addView(card);
        Button editor = new Button(this);
        editor.setText("⚡   One-Click Recap Studio");
        editor.setAllCaps(false); editor.setTextSize(17); editor.setTextColor(Color.WHITE);
        editor.setTypeface(null,Typeface.BOLD); editor.setBackground(shape(0xFF8A45E8,18,0));
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1,60);
        ep.topMargin=16; page.addView(editor,ep);
        editor.setOnClickListener(v -> startActivity(new Intent(this, RecapWorkflowActivity.class)));
        scroll.addView(page); setContentView(scroll);
    }

    private Spinner spinner(String[] items) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,items));
        return s;
    }
    private void pickFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i,PICK_FOLDER);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_FOLDER && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            folderUri=data.getData();
            int flags=data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try {
                getContentResolver().takePersistableUriPermission(folderUri,flags);
                folderText.setText("ရွေးထားသော Folder ထဲသို့ သိမ်းမည်");
            } catch (SecurityException e) {
                folderUri = null;
                folderText.setText("Folder ခွင့်ပြုချက် မရပါ။ ပြန်ရွေးပါ။");
                status.setText("Folder permission မရပါ။ Downloads ကို မူလအတိုင်း အသုံးပြုနိုင်သည်။");
            }
        }
    }
    private void generateAudio() {
        String text=textInput.getText().toString().trim();
        if(text.isEmpty()){status.setText("အသံပြောင်းမယ့် စာသားကို ရေးပါ။");return;}
        if(text.length()>5000){status.setText("တစ်ကြိမ်လျှင် စာလုံး ၅၀၀၀ အထိ ထည့်ပါ။");return;}
        String name=fileName.getText().toString().trim().replaceAll("[\\\\/:*?\"<>|]","_");
        if(name.isEmpty()){status.setText("MP3 ဖိုင်အမည် ထည့်ပါ။");return;}
        if(!name.toLowerCase().endsWith(".mp3"))name+=".mp3";
        final String outName=name;
        final int vi=voiceSpinner.getSelectedItemPosition(), ei=effectSpinner.getSelectedItemPosition();
        final int rate=speedBar.getProgress()+70, pitch=pitchBar.getProgress()-8, volume=presetVolume[ei];
        final boolean ultra=qualitySpinner.getSelectedItemPosition()==1;
        generate.setEnabled(false);status.setText("အသံဖန်တီးနေသည်... ခဏစောင့်ပါ။");
        new Thread(() -> {
            try {
                byte[] mp3=synthesize(text,voiceIds[vi],locales[vi],rate,pitch,volume,ultra);
                saveMp3(mp3,outName);
                runOnUiThread(() -> status.setText("အောင်မြင်ပါပြီ။ "+outName+" ကို သိမ်းပြီးပါပြီ။"));
            } catch(Exception e) {
                String m=e.getMessage()==null?"မသိသောအမှား":e.getMessage();
                runOnUiThread(() -> status.setText("မအောင်မြင်ပါ: "+m));
            } finally {runOnUiThread(() -> generate.setEnabled(true));}
        }).start();
    }
    private void saveMp3(byte[] bytes,String name)throws Exception {
        if(folderUri!=null) {
            String treeId = DocumentsContract.getTreeDocumentId(folderUri);
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(folderUri, treeId);
            Uri doc=DocumentsContract.createDocument(getContentResolver(),parent,"audio/mpeg",name);
            if(doc==null)throw new IOException("ရွေးထားသော Folder ထဲ သိမ်းမရပါ။");
            try(OutputStream o=getContentResolver().openOutputStream(doc)){if(o==null)throw new IOException("ဖိုင်ဖွင့်မရပါ");o.write(bytes);}
        } else {
            ContentValues v=new ContentValues();v.put(MediaStore.Downloads.DISPLAY_NAME,name);v.put(MediaStore.Downloads.MIME_TYPE,"audio/mpeg");
            Uri dest=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
            if(dest==null)throw new IOException("Downloads ထဲ သိမ်းမရပါ");
            try(OutputStream o=getContentResolver().openOutputStream(dest)){if(o==null)throw new IOException("ဖိုင်ဖွင့်မရပါ");o.write(bytes);}
        }
    }
    private byte[] synthesize(String text,String voice,String locale,int rate,int pitch,int volume,boolean ultra)throws Exception {
        String id=UUID.randomUUID().toString().replace("-",""), gec=generateSecMsGec();
        String url="wss://api.msedgeservices.com/tts/cognitiveservices/websocket/v1?Ocp-Apim-Subscription-Key="+TOKEN+"&ConnectionId="+id+"&Sec-MS-GEC="+gec+"&Sec-MS-GEC-Version=2-"+CHROMIUM_VERSION;
        Request req=new Request.Builder().url(url.replaceFirst("^wss://", "https://")).header("Origin","chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
            .header("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/155.0.0.0 Safari/537.36 Edg/155.0.0.0").build();
        CountDownLatch latch=new CountDownLatch(1);ByteArrayOutputStream audio=new ByteArrayOutputStream();final String[] error={null};
        WebSocket ws=CLIENT.newWebSocket(req,new WebSocketListener(){
            public void onOpen(WebSocket w,Response r){
                try{
                    String fmt=ultra?"audio-48khz-192kbitrate-mono-mp3":"audio-24khz-96kbitrate-mono-mp3";
                    String config="{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":false,\"wordBoundaryEnabled\":false},\"outputFormat\":\""+fmt+"\"}}}}";
                    w.send(frame("Content-Type:application/json; charset=utf-8\r\nPath:speech.config",config));
                    String p=(pitch>=0?"+":"")+pitch+"Hz", rr=(rate-100>=0?"+":"")+(rate-100)+"%", vv=(volume>=0?"+":"")+volume+"%";
                    String ssml="<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='"+locale+"'><voice name='"+voice+"'><prosody pitch='"+p+"' rate='"+rr+"' volume='"+vv+"'>"+escapeXml(text)+"</prosody></voice></speak>";
                    w.send(frame("X-RequestId:"+id+"\r\nContent-Type:application/ssml+xml\r\nPath:ssml",ssml));
                }catch(Exception e){error[0]=e.getMessage();latch.countDown();w.cancel();}
            }
            public void onMessage(WebSocket w,String m){if(m.contains("Path:turn.end")){latch.countDown();w.close(1000,"done");}else if(m.contains("Path:turn.failed")){error[0]=m;latch.countDown();w.cancel();}}
            public void onMessage(WebSocket w,ByteString b){byte[] d=b.toByteArray();if(d.length<2)return;int h=((d[0]&255)<<8)|(d[1]&255),s=2+h;if(s<=d.length){String head=new String(d,2,h,StandardCharsets.UTF_8);if(head.contains("Path:audio"))audio.write(d,s,d.length-s);}}
            public void onFailure(WebSocket w,Throwable t,Response r){error[0]="Edge TTS ချိတ်ဆက်မှု မအောင်မြင်ပါ"+(r==null?": "+t.getMessage():" (HTTP "+r.code()+")");latch.countDown();}
        });
        if(!latch.await(120,TimeUnit.SECONDS)){ws.cancel();throw new IOException("အချိန်ကျော်သွားသည်။ ထပ်စမ်းပါ။");}
        if(error[0]!=null)throw new IOException(error[0]);byte[] result=audio.toByteArray();
        if(result.length==0)throw new IOException("အသံဒေတာ မရရှိပါ။ Internet ကို စစ်ပါ။");return result;
    }
    private static String frame(String h,String body){java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",java.util.Locale.US);f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));return "X-Timestamp:"+f.format(new java.util.Date())+"\r\n"+h+"\r\n\r\n"+body;}
    private static String escapeXml(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
    private static int rol16(int x){return(x<<16)|(x>>>16);}
    private static int swapTerm(int w,int k,int a,int b,int c){int sum=w*k+rol16(w)*a;int product=rol16(sum)*b;return rol16(product)*c+product;}
    private static int mixTerm(int v,int[] m){for(int x:m)v=rol16(v)*x;return v;}
    private static String generateSecMsGec()throws Exception{
        long sec=System.currentTimeMillis()/1000L+11644473600L,ticks=(sec-sec%300L)*10000000L;
        byte[] msg=("Copyright (C) Microsoft Corporation. All rights reserved."+ticks+TOKEN).getBytes(StandardCharsets.US_ASCII);
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(msg);ByteBuffer d=ByteBuffer.wrap(digest).order(ByteOrder.LITTLE_ENDIAN);
        int k1=d.getInt(0)|1,k2=d.getInt(4)|1;byte[] pad=new byte[((msg.length+7)/8)*8];System.arraycopy(msg,0,pad,0,msg.length);
        ByteBuffer p=ByteBuffer.wrap(pad).order(ByteOrder.LITTLE_ENDIAN);int sum=0,last=0,mix=0,mixSum=0;
        for(int o=0;o<pad.length;o+=8){int w1=p.getInt(o),w2=p.getInt(o+4);int s1=swapTerm(w1,k1,0xef0569fb,0x76f50f34,0xc3efea97);last=swapTerm(w2,k2,0xc31713db,0x1881ce3c,0x35bd1ec9);sum+=s1+last;mix=mixTerm((mix+w1)*k1,new int[]{0xcf98b111,0x87085b9f,0x12ceb96d,0x257e1d83});mixSum+=mix;mix=mixTerm((mix+w2)*k2,new int[]{0xa27416f5,0xd38396ff,0x7c932b89,0xbfa49f69});mixSum+=mix;}
        ByteBuffer out=ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);out.putInt(last^mix);out.putInt(sum^mixSum);return hex(out.array())+"-"+hex(digest);
    }
    private static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format("%02X",v&255));return s.toString();}
}