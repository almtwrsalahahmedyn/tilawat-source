package com.example.tilawat;

import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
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

public class VerseChallengeActivity extends AppCompatActivity {
    private static final String TAG = "VerseChallenge";

    // بيانات
    private static class SurahData {
        String name;
        List<String> verses = new ArrayList<>();
    }

    private final List<SurahData> allData = new ArrayList<>();
    private int score = 0;
    private String correctWord = "";
    private final Random random = new Random();

    // Views
    private TextView verseText, verseInfo, scoreText;
    private TextView opt1, opt2, opt3, opt4;
    private TextView resultTitle, resultMsg;
    private ImageView resultIcon;
    private View resultModal;
    private TextView nextBtn;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        try {
            setContentView(R.layout.activity_verse_challenge);

            // Status bar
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

            // FindViews
            verseText = findViewById(R.id.verseText);
            verseInfo = findViewById(R.id.verseInfo);
            scoreText = findViewById(R.id.scoreText);
            opt1 = findViewById(R.id.opt1);
            opt2 = findViewById(R.id.opt2);
            opt3 = findViewById(R.id.opt3);
            opt4 = findViewById(R.id.opt4);
            resultModal = findViewById(R.id.resultModal);
            resultTitle = findViewById(R.id.resultTitle);
            resultMsg = findViewById(R.id.resultMsg);
            resultIcon = findViewById(R.id.resultIcon);
            nextBtn = findViewById(R.id.nextBtn);

            findViewById(R.id.backBtn).setOnClickListener(v -> finish());

            // اختيار الخيار
            View.OnClickListener optionClick = v -> {
                if (v instanceof TextView) {
                    checkAnswer(((TextView) v).getText().toString(), (TextView) v);
                }
            };
            opt1.setOnClickListener(optionClick);
            opt2.setOnClickListener(optionClick);
            opt3.setOnClickListener(optionClick);
            opt4.setOnClickListener(optionClick);

            nextBtn.setOnClickListener(v -> {
                resultModal.setVisibility(View.GONE);
                nextQuestion();
            });

            // تحميل البيانات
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
                    nextQuestion();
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

    private void nextQuestion() {
        try {
            if (allData.isEmpty()) return;

            // Reset
            verseText.setText("");
            verseInfo.setText("");
            resetOptionColors();

            // اختيار آية عشوائية
            SurahData surah = null;
            String[] words = null;
            int attempts = 0;
            while (attempts++ < 30) {
                surah = allData.get(random.nextInt(allData.size()));
                if (surah.verses.isEmpty()) continue;
                String verse = surah.verses.get(random.nextInt(surah.verses.size()));
                words = verse.split("\\s+");
                if (words.length >= 4) break;
                words = null;
            }
            if (words == null || words.length < 4) return;

            // اختيار كلمة عشوائية
            int missingIndex = 1 + random.nextInt(words.length - 2);
            correctWord = cleanWord(words[missingIndex]);
            if (correctWord.length() < 2) {
                nextQuestion();
                return;
            }

            // تجهيز النص
            StringBuilder display = new StringBuilder("﴿ ");
            for (int i = 0; i < words.length; i++) {
                if (i == missingIndex) {
                    display.append("______");
                } else {
                    display.append(words[i]);
                }
                if (i < words.length - 1) display.append(" ");
            }
            display.append(" ﴾");

            verseText.setText(display.toString());
            verseInfo.setText("سورة " + surah.name);

            // تجهيز الخيارات
            List<String> options = new ArrayList<>();
            options.add(correctWord);
            int tries = 0;
            while (options.size() < 4 && tries++ < 100) {
                SurahData rs = allData.get(random.nextInt(allData.size()));
                if (rs.verses.isEmpty()) continue;
                String rv = rs.verses.get(random.nextInt(rs.verses.size()));
                String[] rw = rv.split("\\s+");
                String cand = cleanWord(rw[random.nextInt(rw.length)]);
                if (cand.length() > 2 && !options.contains(cand)) {
                    options.add(cand);
                }
            }
            while (options.size() < 4) options.add("---");
            Collections.shuffle(options);

            opt1.setText(options.get(0));
            opt2.setText(options.get(1));
            opt3.setText(options.get(2));
            opt4.setText(options.get(3));

        } catch (Exception e) {
            Log.e(TAG, "nextQuestion", e);
        }
    }

    private String cleanWord(String w) {
        return w.replaceAll("[ۖۗۚۛۙۘـ]", "").trim();
    }

    private void resetOptionColors() {
        int defaultBg = R.drawable.bg_verse_option;
        opt1.setBackgroundResource(defaultBg);
        opt2.setBackgroundResource(defaultBg);
        opt3.setBackgroundResource(defaultBg);
        opt4.setBackgroundResource(defaultBg);
        opt1.setTextColor(0xFF37474F);
        opt2.setTextColor(0xFF37474F);
        opt3.setTextColor(0xFF37474F);
        opt4.setTextColor(0xFF37474F);
    }

    private void checkAnswer(String selected, TextView btn) {
        // تعطيل الخيارات
        opt1.setClickable(false);
        opt2.setClickable(false);
        opt3.setClickable(false);
        opt4.setClickable(false);

        boolean correct = selected.equals(correctWord);

        if (correct) {
            btn.setBackgroundResource(R.drawable.bg_verse_option_correct);
            btn.setTextColor(0xFFFFFFFF);
            score += 10;
            scoreText.setText("نقاط: " + score);
            showResult(true);
        } else {
            btn.setBackgroundResource(R.drawable.bg_verse_option_wrong);
            btn.setTextColor(0xFFFFFFFF);

            // إظهار الإجابة الصحيحة
            highlightCorrect();
            showResult(false);
        }

        // إعادة تمكين بعد لحظة
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            opt1.setClickable(true);
            opt2.setClickable(true);
            opt3.setClickable(true);
            opt4.setClickable(true);
        }, 2000);
    }

    private void highlightCorrect() {
        if (opt1.getText().toString().equals(correctWord)) {
            opt1.setBackgroundResource(R.drawable.bg_verse_option_correct);
            opt1.setTextColor(0xFFFFFFFF);
        }
        if (opt2.getText().toString().equals(correctWord)) {
            opt2.setBackgroundResource(R.drawable.bg_verse_option_correct);
            opt2.setTextColor(0xFFFFFFFF);
        }
        if (opt3.getText().toString().equals(correctWord)) {
            opt3.setBackgroundResource(R.drawable.bg_verse_option_correct);
            opt3.setTextColor(0xFFFFFFFF);
        }
        if (opt4.getText().toString().equals(correctWord)) {
            opt4.setBackgroundResource(R.drawable.bg_verse_option_correct);
            opt4.setTextColor(0xFFFFFFFF);
        }
    }

    private void showResult(boolean correct) {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            resultModal.setVisibility(View.VISIBLE);
            if (correct) {
                resultIcon.setImageResource(R.drawable.ic_verse_check);
                resultIcon.setColorFilter(0xFF4CAF50);
                resultTitle.setText("إجابة صحيحة!");
            } else {
                resultIcon.setImageResource(R.drawable.ic_verse_close);
                resultIcon.setColorFilter(0xFFF44336);
                resultTitle.setText("إجابة خاطئة");
            }
            resultMsg.setText("الكلمة الصحيحة: " + correctWord);
        }, 800);
    }
}
