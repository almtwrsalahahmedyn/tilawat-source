package com.example.tilawat;

import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GuessSurahActivity extends AppCompatActivity {
    private static final String TAG = "GuessSurah";
    private static final int TOTAL_TIME_MS = 10000; // 10 ثواني

    private static class SurahData {
        String name;
        List<String> verses = new ArrayList<>();
    }

    private final List<SurahData> allData = new ArrayList<>();
    private final Random random = new Random();

    private TextView verseText, levelText, resTitle, resSub;
    private ImageView resIcon;
    private TextView opt1, opt2, opt3, opt4;
    private View timerFill, resultModal, nextBtn;

    private String correctSurah = "";
    private int level = 1;
    private boolean answered = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;
    private long startTime = 0;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        try {
            setContentView(R.layout.activity_guess_surah);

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

            verseText = findViewById(R.id.verseText);
            levelText = findViewById(R.id.levelText);
            timerFill = findViewById(R.id.timerFill);
            resultModal = findViewById(R.id.resultModal);
            resTitle = findViewById(R.id.resTitle);
            resSub = findViewById(R.id.resSub);
            resIcon = findViewById(R.id.resIcon);
            nextBtn = findViewById(R.id.nextBtn);
            opt1 = findViewById(R.id.opt1);
            opt2 = findViewById(R.id.opt2);
            opt3 = findViewById(R.id.opt3);
            opt4 = findViewById(R.id.opt4);

            findViewById(R.id.backBtn).setOnClickListener(v -> finish());
            nextBtn.setOnClickListener(v -> {
                resultModal.setVisibility(View.GONE);
                startGame();
            });

            View.OnClickListener click = v -> {
                if (v instanceof TextView && !answered) {
                    checkAnswer(((TextView) v).getText().toString(), (TextView) v);
                }
            };
            opt1.setOnClickListener(click);
            opt2.setOnClickListener(click);
            opt3.setOnClickListener(click);
            opt4.setOnClickListener(click);

            new Thread(this::loadQuranData).start();

        } catch (Exception e) {
            Log.e(TAG, "onCreate error", e);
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
                            sd.verses.add(((JSONObject) v).optString("text", ""));
                        } else {
                            sd.verses.add(String.valueOf(v));
                        }
                    }
                }
                allData.add(sd);
            }

            runOnUiThread(() -> {
                if (allData.isEmpty()) {
                    Toast.makeText(this, "لا توجد بيانات", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    startGame();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "loadQuranData", e);
            runOnUiThread(() -> {
                Toast.makeText(this, "خطأ في تحميل البيانات", Toast.LENGTH_LONG).show();
                finish();
            });
        }
    }

    private void startGame() {
        try {
            answered = false;
            resultModal.setVisibility(View.GONE);
            resetOptions();

            // اختيار آية
            SurahData surah = null;
            String verse = null;
            int attempts = 0;
            while (attempts++ < 30) {
                surah = allData.get(random.nextInt(allData.size()));
                if (surah.verses.isEmpty()) continue;
                verse = surah.verses.get(random.nextInt(surah.verses.size()));
                if (verse.split("\\s+").length >= 3) break;
            }
            if (verse == null) return;

            correctSurah = surah.name;

            String display = "﴿ " + verse + " ﴾";
            if (display.length() > 250) {
                display = display.substring(0, 250) + "... ﴾";
            }
            verseText.setText(display);
            levelText.setText("المستوى: " + level);

            // توليد خيارات
            List<String> options = new ArrayList<>();
            options.add(correctSurah);
            int tries = 0;
            while (options.size() < 4 && tries++ < 100) {
                String r = allData.get(random.nextInt(allData.size())).name;
                if (!options.contains(r) && !r.isEmpty()) options.add(r);
            }
            Collections.shuffle(options);

            opt1.setText("سورة " + options.get(0));
            opt2.setText("سورة " + options.get(1));
            opt3.setText("سورة " + options.get(2));
            opt4.setText("سورة " + options.get(3));

            // بدء المؤقت
            startTimer();

        } catch (Exception e) {
            Log.e(TAG, "startGame", e);
        }
    }

    private void resetOptions() {
        int bg = R.drawable.bg_guess_option;
        int color = 0xFF37474F;
        for (TextView tv : new TextView[]{opt1, opt2, opt3, opt4}) {
            tv.setBackgroundResource(bg);
            tv.setTextColor(color);
            tv.setClickable(true);
        }
    }

    private void startTimer() {
        try {
            if (timerRunnable != null) handler.removeCallbacks(timerRunnable);
            startTime = System.currentTimeMillis();
            if (timerFill.getLayoutParams() != null) {
                timerFill.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
                timerFill.requestLayout();
            }

            timerRunnable = new Runnable() {
                @Override
                public void run() {
                    if (answered) return;
                    long elapsed = System.currentTimeMillis() - startTime;
                    float progress = 1f - ((float) elapsed / TOTAL_TIME_MS);
                    if (progress < 0) progress = 0;

                    try {
                        View parent = (View) timerFill.getParent();
                        int w = parent.getWidth();
                        ViewGroup.LayoutParams lp = timerFill.getLayoutParams();
                        lp.width = (int) (w * progress);
                        timerFill.setLayoutParams(lp);
                    } catch (Exception ignored) {}

                    if (progress <= 0) {
                        if (!answered) {
                            answered = true;
                            endGame(false, "انتهى الوقت!");
                        }
                        return;
                    }
                    handler.postDelayed(this, 100);
                }
            };
            handler.post(timerRunnable);
        } catch (Exception e) {
            Log.e(TAG, "startTimer", e);
        }
    }

    private void checkAnswer(String selected, TextView btn) {
        if (answered) return;
        answered = true;

        if (timerRunnable != null) handler.removeCallbacks(timerRunnable);

        boolean correct = selected.contains(correctSurah);

        if (correct) {
            btn.setBackgroundResource(R.drawable.bg_guess_correct);
            btn.setTextColor(0xFFFFFFFF);
            level++;
            handler.postDelayed(() -> endGame(true, "إجابة صحيحة! 🎉"), 500);
        } else {
            btn.setBackgroundResource(R.drawable.bg_guess_wrong);
            btn.setTextColor(0xFFFFFFFF);
            highlightCorrect();
            handler.postDelayed(() -> endGame(false, "إجابة خاطئة"), 500);
        }
    }

    private void highlightCorrect() {
        for (TextView tv : new TextView[]{opt1, opt2, opt3, opt4}) {
            if (tv.getText().toString().contains(correctSurah)) {
                tv.setBackgroundResource(R.drawable.bg_guess_correct);
                tv.setTextColor(0xFFFFFFFF);
            }
        }
    }

    private void endGame(boolean win, String title) {
        resultModal.setVisibility(View.VISIBLE);
        if (win) {
            resIcon.setImageResource(R.drawable.ic_verse_check);
            resIcon.setColorFilter(0xFF66BB6A);
        } else {
            resIcon.setImageResource(R.drawable.ic_verse_close);
            resIcon.setColorFilter(0xFFEF5350);
        }
        resTitle.setText(title);
        resSub.setText("هذه الآية من سورة " + correctSurah);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timerRunnable != null) handler.removeCallbacks(timerRunnable);
        handler.removeCallbacksAndMessages(null);
    }
}
