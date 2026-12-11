package com.myvoiceai.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private EditText apiUrl, textInput;
    private Spinner voiceSpinner;
    private TextView status;
    private final String[] voiceNames = {"မြန်မာ - မိန်းကလေး", "မြန်မာ - ယောက်ျားလေး", "English - US Female", "English - US Male"};
    private final String[] voiceIds = {"my-MM-NilarNeural", "my-MM-ThihaNeural", "en-US-AriaNeural", "en-US-GuyNeural"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 20);
        root.setBackgroundColor(0xFFFFF8F0);

        TextView title = new TextView(this);
        title.setText("My Voice AI");
        title.setTextSize(28); title.setTextColor(0xFF222222); title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Edge TTS ဖြင့် မြန်မာ / English အသံထုတ်ပါ");
        hint.setTextSize(16); hint.setGravity(Gravity.CENTER); hint.setPadding(0, 12, 0, 20);
        root.addView(hint);

        apiUrl = new EditText(this);
        apiUrl.setSingleLine(true);
        apiUrl.setHint("Cloud API URL (https://...)");
        root.addView(apiUrl);

        TextView voiceLabel = new TextView(this);
        voiceLabel.setText("အသံရွေးပါ"); voiceLabel.setPadding(4, 18, 4, 4);
        root.addView(voiceLabel);
        voiceSpinner = new Spinner(this);
        voiceSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, voiceNames));
        root.addView(voiceSpinner);

        textInput = new EditText(this);
        textInput.setHint("အသံထွက်စေချင်တဲ့ စာသားကို ရေးပါ");
        textInput.setGravity(Gravity.TOP | Gravity.START);
        textInput.setMinLines(6); textInput.setTextSize(17);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(-1, 0, 1);
        textParams.topMargin = 18;
        root.addView(textInput, textParams);

        Button generate = new Button(this);
        generate.setText("MP3 အသံဖန်တီးရန်");
        root.addView(generate);

        status = new TextView(this);
        status.setText("API URL ထည့်ပြီး စာသားရေးပါ။");
        status.setPadding(4, 14, 4, 0);
        root.addView(status);
        generate.setOnClickListener(v -> generateAudio(generate));
        setContentView(root);
    }

    private void generateAudio(Button button) {
        String endpoint = apiUrl.getText().toString().trim().replaceAll("/+$", "");
        String text = textInput.getText().toString().trim();
        String voice = voiceIds[voiceSpinner.getSelectedItemPosition()];
        if (!endpoint.startsWith("https://")) { status.setText("Cloud API HTTPS URL ထည့်ပါ။"); return; }
        if (text.isEmpty()) { status.setText("အသံပြောင်းမယ့် စာသားကို ရေးပါ။"); return; }
        if (text.length() > 5000) { status.setText("တစ်ကြိမ်လျှင် စာလုံး ၅၀၀၀ အထိသာ ထည့်ပါ။"); return; }

        button.setEnabled(false);
        status.setText("အသံဖန်တီးနေသည်။ ခဏစောင့်ပါ...");
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                JSONObject body = new JSONObject();
                body.put("text", text);
                body.put("voice", voice);
                conn = (HttpURLConnection) new URL(endpoint + "/synthesize").openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(30000); conn.setReadTimeout(180000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(body.toString().getBytes("UTF-8"));
                }
                int code = conn.getResponseCode();
                if (code != 200) {
                    InputStream es = conn.getErrorStream();
                    String msg = es == null ? "HTTP " + code : readText(es);
                    throw new IOException(msg);
                }
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, "my_voice_ai_" + System.currentTimeMillis() + ".mp3");
                values.put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg");
                Uri dest = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (dest == null) throw new IOException("MP3 ဖိုင်သိမ်းမရပါ");
                try (InputStream in = conn.getInputStream(); OutputStream out = getContentResolver().openOutputStream(dest)) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }
                runOnUiThread(() -> status.setText("ပြီးပါပြီ။ Downloads ထဲတွင် MP3 သိမ်းထားသည်။"));
            } catch (Exception e) {
                String m = e.getMessage() == null ? "မသိသောအမှား" : e.getMessage();
                runOnUiThread(() -> status.setText("မအောင်မြင်ပါ: " + m));
            } finally {
                if (conn != null) conn.disconnect();
                runOnUiThread(() -> button.setEnabled(true));
            }
        }).start();
    }

    private String readText(InputStream in) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[2048]; int n;
        while ((n = in.read(buf)) != -1) b.write(buf, 0, n);
        return new String(b.toByteArray(), "UTF-8");
    }
}
