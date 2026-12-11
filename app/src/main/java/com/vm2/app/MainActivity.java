package com.vm2.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

public class MainActivity extends Activity {
    private ExoPlayer player;
    private PlayerView preview;
    private Uri selectedVideo;
    private Button playButton;
    private TextView info;

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private Button makeButton(String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff344054));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff101522);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(8), dp(8), dp(8), dp(8));
        root.setBackgroundColor(0xff101522);

        TextView header = new TextView(this);
        header.setText("VM2  •  VIDEO EDITOR");
        header.setTextColor(Color.WHITE);
        header.setTextSize(19);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(48)));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout previewColumn = new LinearLayout(this);
        previewColumn.setOrientation(LinearLayout.VERTICAL);
        previewColumn.setBackgroundColor(Color.BLACK);

        preview = new PlayerView(this);
        preview.setUseController(false);
        preview.setShutterBackgroundColor(Color.BLACK);
        previewColumn.addView(preview, new LinearLayout.LayoutParams(-1, dp(210)));

        info = new TextView(this);
        info.setText("No video selected");
        info.setTextColor(Color.WHITE);
        info.setGravity(Gravity.CENTER);
        previewColumn.addView(info, new LinearLayout.LayoutParams(-1, dp(40)));

        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(0, -2, 1.5f);
        previewParams.setMargins(0, 0, dp(6), 0);
        content.addView(previewColumn, previewParams);

        ScrollView scroll = new ScrollView(this);
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);

        controls.addView(makeButton("＋ Select Video", this::pickVideo), new LinearLayout.LayoutParams(-1, dp(52)));
        playButton = makeButton("▶ Play", this::togglePlayback);
        controls.addView(playButton, new LinearLayout.LayoutParams(-1, dp(52)));
        controls.addView(makeButton("Ⅱ Pause", this::pausePlayback), new LinearLayout.LayoutParams(-1, dp(52)));
        controls.addView(makeButton("■ Stop", this::stopPlayback), new LinearLayout.LayoutParams(-1, dp(52)));
        controls.addView(makeButton("↺ Restart", this::restartPlayback), new LinearLayout.LayoutParams(-1, dp(52)));
        controls.addView(makeButton("＋10 sec", () -> seekBy(10000)), new LinearLayout.LayoutParams(-1, dp(52)));
        controls.addView(makeButton("−10 sec", () -> seekBy(-10000)), new LinearLayout.LayoutParams(-1, dp(52)));

        scroll.addView(controls);
        content.addView(scroll, new LinearLayout.LayoutParams(0, dp(302), 1f));
        root.addView(content);
        setContentView(root);

        createPlayer();
    }

    private void createPlayer() {
        player = new ExoPlayer.Builder(this).build();
        preview.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_BUFFERING) info.setText("Loading video…");
                else if (state == Player.STATE_READY) info.setText("Video preview ready");
                else if (state == Player.STATE_ENDED) playButton.setText("▶ Play");
            }
            @Override public void onRenderedFirstFrame() {
                info.setText("Video preview ready");
                // Leave the decoded first frame visible while paused.
                if (player != null && player.getCurrentPosition() < 250) {
                    player.pause();
                    playButton.setText("▶ Play");
                }
            }
            @Override public void onPlayerError(androidx.media3.common.PlaybackException error) {
                info.setText("Cannot play this video format");
            }
        });
    }

    private void pickVideo() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, 7);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 7 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            selectedVideo = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(selectedVideo, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }
            info.setText("Preparing preview…");
            playButton.setText("▶ Play");
            player.setMediaItem(MediaItem.fromUri(selectedVideo));
            player.prepare();
            // Decode a real frame so the editor preview is not left as a black surface.
            player.play();
        }
    }

    private void togglePlayback() {
        if (selectedVideo == null) { pickVideo(); return; }
        if (player.isPlaying()) pausePlayback();
        else { player.play(); playButton.setText("Ⅱ Playing"); }
    }

    private void pausePlayback() {
        if (player != null) {
            player.pause();
            playButton.setText("▶ Play");
        }
    }

    private void stopPlayback() {
        if (player != null && selectedVideo != null) {
            player.pause();
            player.seekTo(0);
            playButton.setText("▶ Play");
        }
    }

    private void restartPlayback() {
        if (player != null && selectedVideo != null) {
            player.seekTo(0);
            player.play();
            playButton.setText("Ⅱ Playing");
        }
    }

    private void seekBy(long amount) {
        if (player != null && selectedVideo != null) {
            long target = Math.max(0, player.getCurrentPosition() + amount);
            player.seekTo(target);
        }
    }

    @Override protected void onStop() {
        super.onStop();
        if (player != null) player.pause();
    }

    @Override protected void onDestroy() {
        if (preview != null) preview.setPlayer(null);
        if (player != null) { player.release(); player = null; }
        super.onDestroy();
    }
}
