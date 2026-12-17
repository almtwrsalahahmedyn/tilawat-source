package com.example.tilawat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.ImageViewCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import java.util.List;
import java.util.Locale;

public class PlayerActivity extends AppCompatActivity {

    private List<Surah> list;
    private int index = 0;
    private boolean userSeeking = false;
    private boolean isPlaying = false;
    private int repeatMode = 0;

    private ImageView playIcon, favBtn, repeatBtn;
    private TextView titleView, artistView, timeCurrent, timeTotal;
    private SeekBar seekBar;
    private LinearLayout playBtn;

    private final Handler h = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            boolean playing = intent.getBooleanExtra(AudioService.STATE_PLAYING, false);
            int idx = intent.getIntExtra(AudioService.STATE_INDEX, -1);
            int pos = intent.getIntExtra(AudioService.STATE_POS, 0);
            int dur = intent.getIntExtra(AudioService.STATE_DUR, 0);

            isPlaying = playing;
            updatePlayIcon();

            if (idx >= 0 && idx < list.size()) {
                index = idx;
                titleView.setText(list.get(index).title);
                artistView.setText(list.get(index).reader);
                updateFavIcon();
            }

            if (dur > 0 && !userSeeking) {
                seekBar.setMax(dur);
                seekBar.setProgress(pos);
                timeCurrent.setText(fmt(pos));
                timeTotal.setText(fmt(dur));
            }
        }
    };

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_player);

        // شريط الحالة أزرق في المشغل
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(0xFF008FDF);
            getWindow().setNavigationBarColor(0xFF008FDF);
        }
        // أيقونات بيضاء (شريط الحالة + شريط التنقل)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(0);
        }
        // Android 8.0+ أيقونات الشريط السفلي بيضاء
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getWindow().getDecorView().setSystemUiVisibility(0);
        }

        list = Playlist.get(this);
        int start = getIntent().getIntExtra("index", 0);
        if (start >= 0 && start < list.size()) index = start;

        playIcon = findViewById(R.id.playIcon);
        favBtn = findViewById(R.id.favBtn);
        repeatBtn = findViewById(R.id.repeatBtn);
        titleView = findViewById(R.id.title);
        artistView = findViewById(R.id.artist);
        timeCurrent = findViewById(R.id.timeCurrent);
        timeTotal = findViewById(R.id.timeTotal);
        seekBar = findViewById(R.id.seek);
        playBtn = findViewById(R.id.playBtn);

        titleView.setText(list.get(index).title);
        artistView.setText(list.get(index).reader);

        updateFavIcon();
        updatePlayIcon();
        repeatMode = Store.getRepeatMode(this);
        updateRepeatIcon();

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        playBtn.setOnClickListener(v -> {
            isPlaying = !isPlaying;
            updatePlayIcon();
            sendAction(AudioService.ACTION_TOGGLE);
        });

        findViewById(R.id.prevBtn).setOnClickListener(v -> sendAction(AudioService.ACTION_PREV));
        findViewById(R.id.nextBtn).setOnClickListener(v -> sendAction(AudioService.ACTION_NEXT));

        favBtn.setOnClickListener(v -> {
            Store.toggleFavorite(this, list.get(index).id);
            updateFavIcon();
        });

        // زر التكرار - عرض Toast فوري (بدون Broadcast)
        repeatBtn.setOnClickListener(v -> {
            repeatMode = (repeatMode + 1) % 3;
            Store.setRepeatMode(this, repeatMode);
            updateRepeatIcon();

            String msg;
            if (repeatMode == 0) msg = "إيقاف التكرار";
            else if (repeatMode == 1) msg = "تكرار كل التلاوات";
            else msg = "تكرار التلاوة الحالية";

            // Toast فوري - لا ينتظر
            ToastHelper.repeat(PlayerActivity.this, msg);

            // إعلام الخدمة لتغيير الوضع
            Intent i = new Intent(this, AudioService.class);
            i.setAction(AudioService.ACTION_REPEAT);
            i.putExtra("silent", true); // لا ترسل Toast من الخدمة
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) {
                if (u) timeCurrent.setText(fmt(p));
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { userSeeking = true; }
            @Override public void onStopTrackingTouch(SeekBar sb) {
                Intent i = new Intent(PlayerActivity.this, AudioService.class);
                i.setAction(AudioService.ACTION_SEEK);
                i.putExtra(AudioService.EXTRA_POSITION, sb.getProgress());
                startService(i);
                userSeeking = false;
            }
        });

        IntentFilter f = new IntentFilter(AudioService.BROADCAST_STATE);
        LocalBroadcastManager.getInstance(this).registerReceiver(rx, f);
        h.post(query);
    }

    private void updatePlayIcon() {
        if (playIcon == null) return;
        playIcon.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        ImageViewCompat.setImageTintList(playIcon, ColorStateList.valueOf(0xFF0288d1));
    }

    private void updateFavIcon() {
        if (favBtn == null) return;
        boolean isFav = Store.isFavorite(this, list.get(index).id);
        if (isFav) {
            favBtn.setImageResource(R.drawable.ic_heart_filled);
            ImageViewCompat.setImageTintList(favBtn, null);
        } else {
            favBtn.setImageResource(R.drawable.ic_heart_outline);
            ImageViewCompat.setImageTintList(favBtn, ColorStateList.valueOf(0xFFFFFFFF));
        }
    }

    private void updateRepeatIcon() {
        if (repeatBtn == null) return;
        if (repeatMode == 0) {
            repeatBtn.setImageResource(R.drawable.ic_repeat);
            repeatBtn.setAlpha(0.5f);
        } else if (repeatMode == 1) {
            repeatBtn.setImageResource(R.drawable.ic_repeat);
            repeatBtn.setAlpha(1.0f);
        } else {
            repeatBtn.setImageResource(R.drawable.ic_repeat_one);
            repeatBtn.setAlpha(1.0f);
        }
    }

    private final Runnable query = new Runnable() {
        @Override public void run() {
            sendAction(AudioService.ACTION_QUERY);
            h.postDelayed(this, 500);
        }
    };

    private void sendAction(String action) {
        Intent i = new Intent(this, AudioService.class);
        i.setAction(action);
        try {
            boolean needFG = action.equals(AudioService.ACTION_PLAY)
                    || action.equals(AudioService.ACTION_TOGGLE)
                    || action.equals(AudioService.ACTION_NEXT)
                    || action.equals(AudioService.ACTION_PREV);
            if (Build.VERSION.SDK_INT >= 26 && needFG) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String fmt(int ms) {
        int sec = ms / 1000;
        int m = sec / 60;
        int s = sec % 60;
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            IntentFilter f = new IntentFilter(AudioService.BROADCAST_STATE);
            LocalBroadcastManager.getInstance(this).registerReceiver(rx, f);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { LocalBroadcastManager.getInstance(this).unregisterReceiver(rx); } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacks(query);
        super.onDestroy();
    }
}
