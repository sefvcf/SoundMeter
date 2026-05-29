
package com.droid.soundmeter;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.app.ActivityCompat;

public class MainActivity extends Activity {
    private TextView dbView, infoView;
    private AudioRecord recorder;
    private boolean recording = false;
    private final Handler handler = new Handler();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("SoundMeter");
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(30,40,30,30);
        ll.setBackgroundColor(0xFF0D1117);

        dbView = new TextView(this);
        dbView.setText("-- dB");
        dbView.setTextSize(60);
        dbView.setTextColor(0xFF58A6FF);
        dbView.setGravity(android.view.Gravity.CENTER);
        dbView.setTypeface(null, android.graphics.Typeface.BOLD);
        ll.addView(dbView);

        infoView = new TextView(this);
        infoView.setPadding(0,20,0,0);
        infoView.setTextColor(0xFF8B949E);
        infoView.setTextSize(12);
        infoView.setGravity(android.view.Gravity.CENTER);
        infoView.setText("初始化...");
        ll.addView(infoView);

        setContentView(ll);

        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 1);
                return;
            }
        }
        startMeter();
    }

    private void startMeter() {
        int sampleRate = 44100;
        int bufferSize = AudioRecord.getMinBufferSize(sampleRate,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);

        if (bufferSize == AudioRecord.ERROR_BAD_VALUE) {
            infoView.setText("音频初始化失败");
            return;
        }

        recorder = new AudioRecord(MediaRecorder.AudioSource.MIC,
            sampleRate, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT, bufferSize * 2);

        if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
            infoView.setText("麦克风初始化失败");
            recorder.release();
            recorder = null;
            return;
        }

        recorder.startRecording();
        recording = true;
        infoView.setText("监听中...\n测量中，请靠近麦克风");

        final byte[] buffer = new byte[bufferSize];

        handler.post(new Runnable() {
            @Override public void run() {
                if (!recording) return;
                int read = recorder.read(buffer, 0, buffer.length);
                if (read > 0) {
                    double sum = 0;
                    for (int i = 0; i < read; i++) sum += Math.abs(buffer[i]);
                    double avg = sum / read;
                    double db = 20 * Math.log10(avg / 128.0 + 0.0001);
                    db = Math.max(0, Math.min(120, db + 90));

                    String label;
                    if (db < 30) label = "🔇 非常安静";
                    else if (db < 45) label = "🤫 安静";
                    else if (db < 60) label = "🗣️ 正常交谈";
                    else if (db < 70) label = "📢 有点吵闹";
                    else if (db < 85) label = "🔊 吵闹";
                    else if (db < 100) label = "📣 非常吵";
                    else label = "🚨 危险噪音!";

                    dbView.setText(String.format("%.1f dB", db));
                    infoView.setText(label);

                    int color;
                    if (db < 40) color = 0xFF00E676;
                    else if (db < 60) color = 0xFF58A6FF;
                    else if (db < 75) color = 0xFFFFD740;
                    else if (db < 85) color = 0xFFFF9800;
                    else color = 0xFFFF5252;
                    dbView.setTextColor(color);
                }
                handler.postDelayed(this, 200);
            }
        });
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        recording = false;
        handler.removeCallbacksAndMessages(null);
        if (recorder != null) {
            try { recorder.stop(); } catch (Exception e) {}
            recorder.release();
            recorder = null;
        }
    }
}
