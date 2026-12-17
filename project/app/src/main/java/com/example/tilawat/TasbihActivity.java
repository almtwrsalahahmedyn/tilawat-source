package com.example.tilawat;

import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.Context;
import androidx.appcompat.app.AppCompatActivity;

public class TasbihActivity extends AppCompatActivity {
    private static final String TAG = "Tasbih";
    private static final String PREF = "tasbih_prefs";
    private static final String KEY_TOTAL = "total";
    private static final String KEY_ZIKR_IDX = "zekr_idx";

    private static final String[] AZKAR = {
            "سبحان الله",
            "الحمد لله",
            "لا إله إلا الله",
            "الله أكبر",
            "أستغفر الله",
            "صلِّ على محمد"
    };

    private TextView mainCount, totalValue, zekrText;
    private FrameLayout clickArea;
    private View resetModal;

    private int count = 0;
    private int total = 0;
    private int zekrIdx = 0;

    private ToneGenerator tone;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        try {
            setContentView(R.layout.activity_tasbih);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                getWindow().setStatusBarColor(0xFFE0E5EC);
                getWindow().setNavigationBarColor(0xFFE0E5EC);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                getWindow().getDecorView().setSystemUiVisibility(flags);
            }

            mainCount = findViewById(R.id.mainCount);
            totalValue = findViewById(R.id.totalValue);
            zekrText = findViewById(R.id.zekrText);
            clickArea = findViewById(R.id.clickArea);
            resetModal = findViewById(R.id.resetModal);

            // تحميل البيانات المحفوظة
            SharedPreferences sp = getSharedPreferences(PREF, Context.MODE_PRIVATE);
            total = sp.getInt(KEY_TOTAL, 0);
            zekrIdx = sp.getInt(KEY_ZIKR_IDX, 0);
            if (zekrIdx < 0 || zekrIdx >= AZKAR.length) zekrIdx = 0;

            totalValue.setText(String.valueOf(total));
            zekrText.setText(AZKAR[zekrIdx]);
            mainCount.setText("0");

            try {
                tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 40);
            } catch (Exception e) { Log.e(TAG, "tone", e); }

            try {
                vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            } catch (Exception ignored) {}

            // زر الرجوع
            findViewById(R.id.backBtn).setOnClickListener(v -> finish());

            // زر التصفير
            findViewById(R.id.trashBtn).setOnClickListener(v ->
                    resetModal.setVisibility(View.VISIBLE));

            // إلغاء
            findViewById(R.id.cancelBtn).setOnClickListener(v ->
                    resetModal.setVisibility(View.GONE));

            // تأكيد التصفير
            findViewById(R.id.confirmBtn).setOnClickListener(v -> {
                total = 0;
                count = 0;
                sp.edit().putInt(KEY_TOTAL, 0).apply();
                totalValue.setText("0");
                mainCount.setText("0");
                resetModal.setVisibility(View.GONE);
            });

            // إغلاق المودال بالنقر خارج الصندوق
            resetModal.setOnClickListener(v -> resetModal.setVisibility(View.GONE));

            // زر التسبيح
            clickArea.setOnClickListener(v -> increment());

            // إعادة
            findViewById(R.id.resetBtn).setOnClickListener(v -> resetCurrent());

            // التالي
            findViewById(R.id.nextBtn).setOnClickListener(v -> nextZekr());

        } catch (Exception e) {
            Log.e(TAG, "onCreate", e);
            finish();
        }
    }

    private void increment() {
        try {
            count++;
            total++;
            if (count > 33) count = 1;

            mainCount.setText(String.valueOf(count));
            totalValue.setText(String.valueOf(total));

            // حفظ
            SharedPreferences sp = getSharedPreferences(PREF, Context.MODE_PRIVATE);
            sp.edit().putInt(KEY_TOTAL, total).apply();

            // صوت
            try {
                if (tone != null) tone.startTone(ToneGenerator.TONE_PROP_BEEP, 40);
            } catch (Exception ignored) {}

            // اهتزاز
            try {
                if (vibrator != null && vibrator.hasVibrator()) {
                    if (count == 33) {
                        vibrator.vibrate(new long[]{0, 100, 60, 100}, -1);
                    } else {
                        vibrator.vibrate(20);
                    }
                }
            } catch (Exception ignored) {}

        } catch (Exception e) {
            Log.e(TAG, "increment", e);
        }
    }

    private void resetCurrent() {
        count = 0;
        mainCount.setText("0");
    }

    private void nextZekr() {
        zekrIdx = (zekrIdx + 1) % AZKAR.length;
        zekrText.setText(AZKAR[zekrIdx]);
        getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putInt(KEY_ZIKR_IDX, zekrIdx).apply();
        resetCurrent();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { if (tone != null) tone.release(); } catch (Exception ignored) {}
    }
}
