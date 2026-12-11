package com.myvoiceai.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import okhttp3.*;
import okio.ByteString;
import org.json.JSONObject;
import java.io.*;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private EditText textInput;
    private Spinner voiceSpinner;
    private TextView status;
    private Button generate;
    private static final String TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4";
    private static final String CHROMIUM_VERSION = "155.0.4283.45";
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS).readTimeout(0, TimeUnit.MILLISECONDS).build();
    private final String[] voiceNames = {"မြန်မာ - မိန်းကလေး", "မြန်မာ - ယောက်ျားလေး", "English - US Female", "English - US Male"};
    private final String[] voiceIds = {"my-MM-NilarNeural", "my-MM-ThihaNeural", "en-US-AriaNeural", "en-US-GuyNeural"};
    private final String[] locales = {"my-MM", "my-MM", "en-US", "en-US"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 20);
        root.setBackgroundColor(0xFFFFF8F0);
        TextView title = new TextView(this);
        title.setText("My Voice AI"); title.setTextSize(28); title.setTextColor(0xFF222222); title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView hint = new TextView(this);
        hint.setText("Microsoft Edge TTS — Server / GPU မလိုပါ");
        hint.setTextSize(15); hint.setGravity(Gravity.CENTER); hint.setPadding(0, 12, 0, 20);
        root.addView(hint);
        TextView label = new TextView(this); label.setText("အသံရွေးပါ"); root.addView(label);
        voiceSpinner = new Spinner(this);
        voiceSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, voiceNames));
        root.addView(voiceSpinner);
        textInput = new EditText(this);
        textInput.setHint("အသံထွက်စေချင်တဲ့ စာသားကို ရေးပါ");
        textInput.setGravity(Gravity.TOP | Gravity.START);
        textInput.setMinLines(7); textInput.setTextSize(17);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 0, 1); p.topMargin = 18;
        root.addView(textInput, p);
        generate = new Button(this); generate.setText("MP3 အသံဖန်တီးရန်"); root.addView(generate);
        status = new TextView(this); status.setText("Internet ချိတ်ထားပြီး စာသားထည့်ပါ။"); status.setPadding(4, 14, 4, 0); root.addView(status);
        generate.setOnClickListener(v -> generateAudio());
        setContentView(root);
    }

    private void generateAudio() {
        String text = textInput.getText().toString().trim();
        if (text.isEmpty()) { status.setText("အသံပြောင်းမယ့် စာသားကို ရေးပါ။"); return; }
        if (text.length() > 5000) { status.setText("တစ်ကြိမ်လျှင် စာလုံး ၅၀၀၀ အထိ ထည့်ပါ။"); return; }
        final int index = voiceSpinner.getSelectedItemPosition();
        generate.setEnabled(false); status.setText("Microsoft Edge TTS သို့ ချိတ်ဆက်နေသည်...");
        new Thread(() -> {
            try {
                byte[] mp3 = synthesize(text, voiceIds[index], locales[index]);
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, "my_voice_ai_" + System.currentTimeMillis() + ".mp3");
                values.put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg");
                Uri dest = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (dest == null) throw new IOException("MP3 သိမ်းမရပါ");
                try (OutputStream out = getContentResolver().openOutputStream(dest)) { out.write(mp3); }
                runOnUiThread(() -> status.setText("ပြီးပါပြီ။ Downloads ထဲတွင် MP3 သိမ်းထားသည်။"));
            } catch (Exception e) {
                String m = e.getMessage() == null ? "မသိသောအမှား" : e.getMessage();
                runOnUiThread(() -> status.setText("မအောင်မြင်ပါ: " + m));
            } finally { runOnUiThread(() -> generate.setEnabled(true)); }
        }).start();
    }

    private byte[] synthesize(String text, String voice, String locale) throws Exception {
        String connectionId = UUID.randomUUID().toString().replace("-", "");
        String gec = generateSecMsGec();
        String url = "wss://api.msedgeservices.com/tts/cognitiveservices/websocket/v1"
                + "?Ocp-Apim-Subscription-Key=" + TOKEN + "&ConnectionId=" + connectionId
                + "&Sec-MS-GEC=" + gec + "&Sec-MS-GEC-Version=2-" + CHROMIUM_VERSION;
        Request request = new Request.Builder().url(url)
                .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/155.0.0.0 Safari/537.36 Edg/155.0.0.0")
                .header("Pragma", "no-cache").header("Cache-Control", "no-cache").build();
        CountDownLatch latch = new CountDownLatch(1);
        ByteArrayOutputStream audio = new ByteArrayOutputStream();
        final String[] error = {null};
        WebSocket ws = CLIENT.newWebSocket(request, new WebSocketListener() {
            @Override public void onOpen(WebSocket webSocket, Response response) {
                try {
                    String config = "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":false,\"wordBoundaryEnabled\":false},\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}";
                    webSocket.send(frame("Content-Type:application/json; charset=utf-8\r\nPath:speech.config", config));
                    String ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='" + locale
                            + "'><voice name='" + voice + "'><prosody pitch='+0Hz' rate='+0%' volume='+0%'>" + escapeXml(text)
                            + "</prosody></voice></speak>";
                    webSocket.send(frame("X-RequestId:" + connectionId + "\r\nContent-Type:application/ssml+xml\r\nPath:ssml", ssml));
                } catch (Exception e) { error[0] = e.getMessage(); latch.countDown(); webSocket.cancel(); }
            }
            @Override public void onMessage(WebSocket webSocket, String message) {
                if (message.contains("Path:turn.end")) { latch.countDown(); webSocket.close(1000, "done"); }
                else if (message.contains("Path:turn.failed")) { error[0] = message; latch.countDown(); webSocket.cancel(); }
            }
            @Override public void onMessage(WebSocket webSocket, ByteString bytes) {
                byte[] data = bytes.toByteArray();
                if (data.length < 2) return;
                int headerLength = ((data[0] & 0xff) << 8) | (data[1] & 0xff);
                int start = 2 + headerLength;
                if (start <= data.length) {
                    String header = new String(data, 2, headerLength, StandardCharsets.UTF_8);
                    if (header.contains("Path:audio")) audio.write(data, start, data.length - start);
                }
            }
            @Override public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                error[0] = "Edge TTS ချိတ်ဆက်မှု မအောင်မြင်ပါ" + (response == null ? ": " + t.getMessage() : " (HTTP " + response.code() + ")");
                latch.countDown();
            }
        });
        if (!latch.await(90, TimeUnit.SECONDS)) { ws.cancel(); throw new IOException("အသံထုတ်ရန် အချိန်ကျော်သွားသည်။ ထပ်စမ်းပါ။"); }
        if (error[0] != null) throw new IOException(error[0]);
        byte[] result = audio.toByteArray();
        if (result.length == 0) throw new IOException("အသံဒေတာ မရရှိပါ။ Internet သို့မဟုတ် Edge TTS ချိတ်ဆက်မှုကို စစ်ပါ။");
        return result;
    }

    private static String frame(String headers, String body) {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US);
        sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return "X-Timestamp:" + sdf.format(new java.util.Date()) + "\r\n" + headers + "\r\n\r\n" + body;
    }
    private static String escapeXml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }
    private static int rol16(int x) { return (x << 16) | (x >>> 16); }
    private static int swapTerm(int word, int key, int a, int b, int c) {
        int sum = word * key + rol16(word) * a;
        int product = rol16(sum) * b;
        return rol16(product) * c + product;
    }
    private static int mixTerm(int value, int[] multipliers) {
        for (int m : multipliers) value = rol16(value) * m;
        return value;
    }
    private static String generateSecMsGec() throws Exception {
        long seconds = System.currentTimeMillis() / 1000L + 11644473600L;
        long ticks = (seconds - seconds % 300L) * 10000000L;
        byte[] message = ("Copyright (C) Microsoft Corporation. All rights reserved." + ticks + TOKEN).getBytes(StandardCharsets.US_ASCII);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(message);
        ByteBuffer d = ByteBuffer.wrap(digest).order(ByteOrder.LITTLE_ENDIAN);
        int firstKey = d.getInt(0) | 1, secondKey = d.getInt(4) | 1;
        byte[] padded = new byte[((message.length + 7) / 8) * 8];
        System.arraycopy(message, 0, padded, 0, message.length);
        ByteBuffer p = ByteBuffer.wrap(padded).order(ByteOrder.LITTLE_ENDIAN);
        int swapSum = 0, lastSwap = 0, mix = 0, mixSum = 0;
        for (int o = 0; o < padded.length; o += 8) {
            int w1 = p.getInt(o), w2 = p.getInt(o + 4);
            int s1 = swapTerm(w1, firstKey, 0xef0569fb, 0x76f50f34, 0xc3efea97);
            lastSwap = swapTerm(w2, secondKey, 0xc31713db, 0x1881ce3c, 0x35bd1ec9);
            swapSum += s1 + lastSwap;
            mix = mixTerm((mix + w1) * firstKey, new int[]{0xcf98b111, 0x87085b9f, 0x12ceb96d, 0x257e1d83});
            mixSum += mix;
            mix = mixTerm((mix + w2) * secondKey, new int[]{0xa27416f5, 0xd38396ff, 0x7c932b89, 0xbfa49f69});
            mixSum += mix;
        }
        ByteBuffer out = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(lastSwap ^ mix); out.putInt(swapSum ^ mixSum);
        return toHex(out.array()) + "-" + toHex(digest);
    }
    private static String toHex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte v : b) s.append(String.format("%02X", v & 0xff));
        return s.toString();
    }
}
