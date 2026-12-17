package com.example.tilawat;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import com.google.android.flexbox.FlexboxLayout;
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

public class MemoryGameActivity extends AppCompatActivity {
    private static final String TAG = "MemoryGame";

    private static class SurahData {
        String name;
        List<String> verses = new ArrayList<>();
    }

    // عنصر كلمة: يحتوي النص + المرجع للـ chip في الأسفل
    private static class WordItem {
        String text;
        String id; // معرف فريد لكل نسخة
        TextView chipView;
        WordItem(String text, String id) {
            this.text = text;
            this.id = id;
        }
    }

    private final List<SurahData> allData = new ArrayList<>();
    private final List<WordItem> originalWords = new ArrayList<>();
    private final List<WordItem> currentAnswers = new ArrayList<>();
    private final Random random = new Random();

    private TextView verseText, hintText, hintBtn, refText, loseRef;
    private FlexboxLayout targetArea, sourceArea;
    private View winModal, loseModal;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean dataLoaded = false;
    private String currentSurahName = "";
    private int currentVerseNum = 0;
    private String currentFullVerse = "";
    private int wordCounter = 0;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        try {
            setContentView(R.layout.activity_memory_game);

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
            hintText = findViewById(R.id.hintText);
            hintBtn = findViewById(R.id.hintBtn);
            refText = findViewById(R.id.refText);
            loseRef = findViewById(R.id.loseRef);
            targetArea = findViewById(R.id.targetArea);
            sourceArea = findViewById(R.id.sourceArea);
            winModal = findViewById(R.id.winModal);
            loseModal = findViewById(R.id.loseModal);

            findViewById(R.id.backBtn).setOnClickListener(v -> finish());
            findViewById(R.id.nextBtn).setOnClickListener(v -> {
                winModal.setVisibility(View.GONE);
                initGame();
            });
            findViewById(R.id.loseBtn).setOnClickListener(v -> {
                loseModal.setVisibility(View.GONE);
                initGame();
            });

            hintBtn.setOnClickListener(v -> {
                hintBtn.setVisibility(View.GONE);
                verseText.setText(currentFullVerse);
                verseText.setAlpha(0f);
                verseText.animate().alpha(1f).setDuration(300).start();
                handler.postDelayed(() -> {
                    verseText.animate().alpha(0f).setDuration(300)
                            .withEndAction(() -> verseText.setText("")).start();
                }, 2000);
            });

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

            dataLoaded = true;
            runOnUiThread(() -> {
                if (allData.isEmpty()) {
                    Toast.makeText(this, "لا توجد بيانات", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    initGame();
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

    private void initGame() {
        if (!dataLoaded || allData.isEmpty()) return;

        winModal.setVisibility(View.GONE);
        loseModal.setVisibility(View.GONE);
        targetArea.removeAllViews();
        sourceArea.removeAllViews();
        originalWords.clear();
        currentAnswers.clear();
        wordCounter = 0;

        String[] words = null;
        int attempts = 0;
        while (attempts++ < 50) {
            SurahData s = allData.get(random.nextInt(allData.size()));
            if (s.verses.isEmpty()) continue;
            int vIdx = random.nextInt(s.verses.size());
            String verse = s.verses.get(vIdx);
            String[] tmp = verse.split("\\s+");
            if (tmp.length >= 4 && tmp.length <= 7) {
                words = tmp;
                currentSurahName = s.name;
                currentVerseNum = vIdx + 1;
                break;
            }
        }
        if (words == null) {
            Toast.makeText(this, "لم نجد آية مناسبة", Toast.LENGTH_SHORT).show();
            return;
        }

        // إنشاء عناصر الكلمات
        for (String w : words) {
            WordItem item = new WordItem(w, "w_" + (wordCounter++));
            originalWords.add(item);
        }

        // الآية الكاملة
        StringBuilder full = new StringBuilder("﴿ ");
        for (int i = 0; i < words.length; i++) {
            full.append(words[i]);
            if (i < words.length - 1) full.append(" ");
        }
        full.append(" ﴾");
        currentFullVerse = full.toString();

        verseText.setText(currentFullVerse);
        verseText.setAlpha(1f);
        hintText.setText("استعد.. ستظهر الآية وتختفي فوراً!");
        hintBtn.setVisibility(View.GONE);

        handler.postDelayed(() -> {
            verseText.animate().alpha(0f).setDuration(500).start();
            scatterWords();
        }, 1500);
    }

    private void scatterWords() {
        try {
            // خلط نسخة للعرض
            List<WordItem> display = new ArrayList<>(originalWords);
            Collections.shuffle(display);

            sourceArea.removeAllViews();
            for (WordItem item : display) {
                TextView chip = createChip(item.text);
                item.chipView = chip;
                chip.setOnClickListener(v -> {
                    if (item.chipView == null) return;
                    // اخفاء الـ chip
                    item.chipView.setVisibility(View.GONE);
                    pushWord(item);
                });
                sourceArea.addView(chip);
            }

            hintText.setText("اضغط على أي كلمة لوضعها في الأعلى (اضغط عليها هناك للحذف)");
            hintBtn.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            Log.e(TAG, "scatterWords", e);
        }
    }

    private TextView createChip(String text) {
        TextView chip = new TextView(this);
        chip.setText(text);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        chip.setTextColor(0xFF37474F);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setBackgroundResource(R.drawable.bg_word_chip);
        chip.setPadding(dp(14), dp(8), dp(14), dp(8));
        android.view.ViewGroup.MarginLayoutParams lp = new android.view.ViewGroup.MarginLayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));
        chip.setLayoutParams(lp);
        chip.setElevation(dp(2));
        chip.setClickable(true);
        return chip;
    }

    private void pushWord(WordItem item) {
        currentAnswers.add(item);

        TextView tag = new TextView(this);
        tag.setText(item.text);
        tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tag.setTextColor(0xFF008FDF);
        tag.setTypeface(null, Typeface.BOLD);
        tag.setGravity(Gravity.CENTER);
        tag.setBackgroundResource(R.drawable.bg_word_chip);
        tag.setPadding(dp(10), dp(6), dp(10), dp(6));
        android.view.ViewGroup.MarginLayoutParams lp = new android.view.ViewGroup.MarginLayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        tag.setLayoutParams(lp);
        tag.setElevation(dp(2));
        tag.setClickable(true);

        // ↪️ الزر في منطقة التجميع: عند الضغط → إرجاع الكلمة
        tag.setOnClickListener(v -> {
            targetArea.removeView(tag);
            currentAnswers.remove(item);
            if (item.chipView != null) {
                item.chipView.setVisibility(View.VISIBLE);
            }
        });

        targetArea.addView(tag);

        // التحقق التلقائي عند اكتمال الترتيب
        if (currentAnswers.size() == originalWords.size()) {
            handler.postDelayed(this::checkAnswer, 400);
        }
    }

    private void checkAnswer() {
        boolean correct = true;
        for (int i = 0; i < originalWords.size(); i++) {
            if (!originalWords.get(i).text.equals(currentAnswers.get(i).text)) {
                correct = false;
                break;
            }
        }

        if (correct) showWin();
        else showLose();
    }

    private void showWin() {
        refText.setText("سورة " + currentSurahName + " - آية " + currentVerseNum);
        winModal.setVisibility(View.VISIBLE);
    }

    private void showLose() {
        loseRef.setText(currentFullVerse + "\n\nسورة " + currentSurahName + " - آية " + currentVerseNum);
        loseModal.setVisibility(View.VISIBLE);
    }

    private int dp(int val) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, val, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
