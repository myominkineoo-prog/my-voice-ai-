package com.myvoiceai.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;

public class MainActivity extends Activity {
    private EditText apiUrl, textInput;
    private TextView fileLabel, status;
    private Uri audioUri;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 20);
        root.setBackgroundColor(0xFFFFF8F0);

        TextView title = new TextView(this);
        title.setText("My Voice AI");
        title.setTextSize(28);
        title.setTextColor(0xFF222222);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("ကိုယ့်အသံနမူနာနဲ့ မြန်မာ / English စာသားကို အသံပြောင်းပါ");
        hint.setTextSize(16);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, 12, 0, 20);
        root.addView(hint);

        apiUrl = new EditText(this);
        apiUrl.setSingleLine(true);
        apiUrl.setText("https://YOUR-SERVER.example");
        apiUrl.setHint("Cloud API URL");
        root.addView(apiUrl);

        Button choose = new Button(this);
        choose.setText("အသံနမူနာ ရွေးရန် (WAV / MP3)");
        root.addView(choose);
        fileLabel = new TextView(this);
        fileLabel.setText("အသံဖိုင် မရွေးရသေးပါ");
        fileLabel.setPadding(4, 8, 4, 14);
        root.addView(fileLabel);
        choose.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("audio/*");
            startActivityForResult(Intent.createChooser(i, "အသံဖိုင်ရွေးပါ"), 41);
        });

        textInput = new EditText(this);
        textInput.setHint("အသံထွက်စေချင်တဲ့ စာသားကို ရေးပါ");
        textInput.setGravity(Gravity.TOP | Gravity.START);
        textInput.setMinLines(5);
        textInput.setTextSize(17);
        root.addView(textInput, new LinearLayout.LayoutParams(-1, 0, 1));

        Button generate = new Button(this);
        generate.setText("အသံဖန်တီးရန်");
        root.addView(generate);
        status = new TextView(this);
        status.setText("အသံဖိုင်နှင့် စာသားကို ထည့်ပါ။");
        status.setPadding(4, 14, 4, 0);
        root.addView(status);
        generate.setOnClickListener(v -> generateAudio());
        setContentView(root);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 41 && resultCode == RESULT_OK && data != null) {
            audioUri = data.getData();
            String name = "ရွေးထားသော အသံဖိုင်";
            try (android.database.Cursor c = getContentResolver().query(audioUri, null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int ix = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (ix >= 0) name = c.getString(ix);
                }
            } catch (Exception ignored) {}
            fileLabel.setText(name);
        }
    }

    private void generateAudio() {
        String endpoint = apiUrl.getText().toString().trim().replaceAll("/+$", "");
        String text = textInput.getText().toString().trim();
        if (audioUri == null) { status.setText("အရင်ဆုံး ကိုယ့်အသံဖိုင်ကို ရွေးပါ။"); return; }
        if (text.isEmpty()) { status.setText("အသံပြောင်းမယ့် စာသားကို ရေးပါ။"); return; }
        if (!endpoint.startsWith("https://") || endpoint.contains("YOUR-SERVER")) {
            status.setText("အသုံးပြုနိုင်တဲ့ HTTPS Cloud API URL ထည့်ပါ။"); return;
        }

        status.setText("Cloud server သို့ ပို့နေသည်...");
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String boundary = "----MyVoiceAI" + UUID.randomUUID();
                conn = (HttpURLConnection) new URL(endpoint + "/synthesize").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(180000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                try (OutputStream out = conn.getOutputStream()) {
                    writeTextPart(out, boundary, "text", text);
                    String mime = getContentResolver().getType(audioUri);
                    if (mime == null) mime = "application/octet-stream";
                    out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"reference_audio\"; filename=\"reference_audio\"\r\nContent-Type: " + mime + "\r\n\r\n").getBytes("UTF-8"));
                    try (InputStream in = getContentResolver().openInputStream(audioUri)) {
                        byte[] buf = new byte[8192]; int n;
                        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                    }
                    out.write(("\r\n--" + boundary + "--\r\n").getBytes("UTF-8"));
                }
                int code = conn.getResponseCode();
                if (code != 200) {
                    InputStream es = conn.getErrorStream();
                    String msg = es == null ? "HTTP " + code : readText(es);
                    throw new IOException("Server: " + msg);
                }
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, "my_voice_ai_" + System.currentTimeMillis() + ".mp3");
                values.put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg");
                Uri dest = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (dest == null) throw new IOException("ဖိုင်သိမ်းမရပါ");
                try (InputStream in = conn.getInputStream(); OutputStream out = getContentResolver().openOutputStream(dest)) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
                runOnUiThread(() -> status.setText("ပြီးပါပြီ။ Downloads ထဲတွင် MP3 သိမ်းထားသည်။"));
            } catch (Exception e) {
                String m = e.getMessage() == null ? "မသိသော အမှား" : e.getMessage();
                runOnUiThread(() -> status.setText("မအောင်မြင်ပါ: " + m));
            } finally { if (conn != null) conn.disconnect(); }
        }).start();
    }

    private void writeTextPart(OutputStream out, String boundary, String name, String value) throws Exception {
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\n").getBytes("UTF-8"));
        out.write(value.getBytes("UTF-8"));
        out.write("\r\n".getBytes("UTF-8"));
    }
    private String readText(InputStream in) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[2048]; int n;
        while ((n = in.read(buf)) != -1) b.write(buf, 0, n);
        return new String(b.toByteArray(), "UTF-8");
    }
}
