package com.example.tilawat;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class WheelActivity extends AppCompatActivity {
    private static final String TAG = "Wheel";
    private static final int SECTORS = 60;

    private static class SurahData {
        String name;
        List<String> verses = new ArrayList<>();
        List<Integer> verseIds = new ArrayList<>();
    }

    private final List<SurahData> allData = new ArrayList<>();
    private final Random random = new Random();

    private View wheel;
    private LinearLayout spinBtn;
    private TextView spinText, verseText, verseMeta;
    private View resultModal;
    private ImageView closeModal, copyBtn;

    private float currentRotation = 0f;
    private boolean spinning = false;
    private ToneGenerator tone;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        try {
            setContentView(R.layout.activity_wheel);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                getWindow().setStatusBarColor(0xFFFFFFFF);
                getWindow().setNavigationBarColor(0xFFFFFFFF);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                getWindow().getDecorView().setSystemUiVisibility(flags);
            }

            wheel = findViewById(R.id.wheel);
            spinBtn = findViewById(R.id.spinBtn);
            spinText = findViewById(R.id.spinText);
            verseText = findViewById(R.id.verseText);
            verseMeta = findViewById(R.id.verseMeta);
            resultModal = findViewById(R.id.resultModal);
            closeModal = findViewById(R.id.closeModal);
            copyBtn = findViewById(R.id.copyBtn);

            findViewById(R.id.backBtn).setOnClickListener(v -> finish());
            closeModal.setOnClickListener(v -> resultModal.setVisibility(View.GONE));
            resultModal.setOnClickListener(v -> resultModal.setVisibility(View.GONE));
            copyBtn.setOnClickListener(v -> copyVerse());
            spinBtn.setOnClickListener(v -> spin());

            try {
                tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 40);
            } catch (Exception e) {
                Log.e(TAG, "tone init", e);
            }

            new Thread(this::loadQuranData).start();

        } catch (Exception e) {
            Log.e(TAG, "onCreate", e);
            finish();
        }
    }

    private void loadQuranData() {
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(getAssets().open("quran.txt"), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();

            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                SurahData sd = new SurahData();
                sd.name = obj.optString("name", obj.optString("surah", ""));

                JSONArray versesArr = obj.optJSONArray("verses");
                if (versesArr == null) versesArr = obj.optJSONArray("ayahs");
                if (versesArr != null) {
                    for (int j = 0; j < versesArr.length(); j++) {
                        Object v = versesArr.get(j);
                        if (v instanceof JSONObject) {
                            JSONObject vo = (JSONObject) v;
                            sd.verses.add(vo.optString("text", ""));
                            sd.verseIds.add(vo.optInt("id", j + 1));
                        } else {
                            sd.verses.add(String.valueOf(v));
                            sd.verseIds.add(j + 1);
                        }
                    }
                }
                allData.add(sd);
            }

            runOnUiThread(() -> {
                if (allData.isEmpty()) {
                    Toast.makeText(this, "لا توجد بيانات", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "loadQuranData", e);
            runOnUiThread(() -> Toast.makeText(this, "خطأ في التحميل", Toast.LENGTH_LONG).show());
        }
    }

    private void spin() {
        if (spinning || allData.isEmpty()) return;
        spinning = true;
        spinBtn.setBackgroundResource(R.drawable.bg_spin_btn_disabled);
        spinText.setText("جاري التدوير...");

        float extraDegrees = random.nextInt(360) + 3600; // 10 لفات +
        final float startRot = currentRotation;
        final float endRot = currentRotation + extraDegrees;

        final float sectorAngle = 360f / SECTORS;
        final float[] lastTick = {0};

        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(5000);
        anim.setInterpolator(new DecelerateInterpolator(2f));

        anim.addUpdateListener(animation -> {
            float p = (float) animation.getAnimatedValue();
            float eased = 1f - (1f - p) * (1f - p) * (1f - p);
            float rotation = startRot + extraDegrees * eased;
            wheel.setRotation(rotation);
            float traveled = rotation - startRot;
            if (traveled - lastTick[0] >= sectorAngle) {
                lastTick[0] = traveled;
                playTick();
            }
        });

        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                currentRotation = endRot % 360;
                spinning = false;
                spinBtn.setBackgroundResource(R.drawable.bg_spin_btn);
                spinText.setText("تدوير العجلة");
                showRandomVerse();
            }
        });

        anim.start();
    }

    private void playTick() {
        try {
            if (tone != null) tone.startTone(ToneGenerator.TONE_PROP_BEEP, 30);
        } catch (Exception ignored) {}
    }

    private void showRandomVerse() {
        try {
            SurahData s = allData.get(random.nextInt(allData.size()));
            if (s.verses.isEmpty()) { showRandomVerse(); return; }
            int idx = random.nextInt(s.verses.size());
            String text = s.verses.get(idx);
            int verseNum = idx < s.verseIds.size() ? s.verseIds.get(idx) : (idx + 1);

            verseText.setText("﴿ " + text + " ﴾");
            verseMeta.setText("سورة " + s.name + " - آية " + verseNum);
            resultModal.setVisibility(View.VISIBLE);

        } catch (Exception e) {
            Log.e(TAG, "showRandomVerse", e);
        }
    }

    private void copyVerse() {
        try {
            String content = verseText.getText().toString() + " [" + verseMeta.getText().toString() + "]";
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("verse", content));
                Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { if (tone != null) tone.release(); } catch (Exception ignored) {}
    }
}
