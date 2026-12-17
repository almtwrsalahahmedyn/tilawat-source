package com.example.tilawat;

import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class VerseDayActivity extends AppCompatActivity {
    private static final String TAG = "VerseDay";
    private static final int REQUEST_STORAGE = 100;

    private static final int[] THEME_COLORS = {
            0xFF008FDF, 0xFF0288D1, 0xFF4FC3F7, 0xFF01579B,
            0xFF2E7D32, 0xFF7B1FA2, 0xFFC2185B, 0xFF00796B,
            0xFFF57C00, 0xFFFFB300
    };

    private static class SurahData {
        String name;
        List<String> verses = new ArrayList<>();
        List<Integer> verseIds = new ArrayList<>();
    }

    private final List<SurahData> allData = new ArrayList<>();
    private final Random random = new Random();

    private TextView verseText, verseSource;
    private View quoteIconBox;
    private ImageView refreshIcon;
    private FrameLayout refreshBtn, saveBtn, captureArea;
    private LinearLayout themeBar;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        try {
            setContentView(R.layout.activity_verse_day);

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
            verseSource = findViewById(R.id.verseSource);
            quoteIconBox = findViewById(R.id.quoteIconBox);
            refreshIcon = findViewById(R.id.refreshIcon);
            refreshBtn = findViewById(R.id.refreshBtn);
            saveBtn = findViewById(R.id.saveBtn);
            themeBar = findViewById(R.id.themeBar);
            captureArea = findViewById(R.id.captureArea);

            findViewById(R.id.backBtn).setOnClickListener(v -> finish());
            refreshBtn.setOnClickListener(v -> loadVerse());
            saveBtn.setOnClickListener(v -> checkPermissionAndSave());

            buildThemeDots();

            new Thread(this::loadQuranData).start();

        } catch (Exception e) {
            Log.e(TAG, "onCreate", e);
            finish();
        }
    }

    private void buildThemeDots() {
        for (int i = 0; i < THEME_COLORS.length; i++) {
            final int color = THEME_COLORS[i];
            View dot = new View(this);
            int size = dp(18);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            dot.setLayoutParams(lp);

            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(color);
            gd.setStroke(dp(1), 0x10000000);
            dot.setBackground(gd);

            dot.setOnClickListener(v -> applyTheme(color));
            themeBar.addView(dot);
        }
        applyTheme(THEME_COLORS[0]);
    }

    private void applyTheme(int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dp(10));
        gd.setColor(color);
        quoteIconBox.setBackground(gd);

        verseSource.setTextColor(color);
        refreshIcon.setColorFilter(color);

        GradientDrawable saveGd = new GradientDrawable();
        saveGd.setShape(GradientDrawable.OVAL);
        saveGd.setColor(color);
        saveBtn.setBackground(saveGd);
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
                } else {
                    loadVerse();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "loadQuranData", e);
            runOnUiThread(() -> Toast.makeText(this, "خطأ في التحميل", Toast.LENGTH_LONG).show());
        }
    }

    private void loadVerse() {
        try {
            SurahData surah = allData.get(random.nextInt(allData.size()));
            if (surah.verses.isEmpty()) { loadVerse(); return; }
            int idx = random.nextInt(surah.verses.size());
            String text = surah.verses.get(idx);
            int verseNum = idx < surah.verseIds.size() ? surah.verseIds.get(idx) : (idx + 1);

            if (text.length() > 300) text = text.substring(0, 300) + "...";

            verseText.setText("﴿ " + text + " ﴾");
            verseSource.setText("سورة " + surah.name + " • آية " + verseNum);

        } catch (Exception e) {
            Log.e(TAG, "loadVerse", e);
        }
    }

    private void checkPermissionAndSave() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveImage();
            return;
        }
        String permission = Manifest.permission.WRITE_EXTERNAL_STORAGE;
        if (ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED) {
            saveImage();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{permission}, REQUEST_STORAGE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STORAGE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                saveImage();
            } else {
                Toast.makeText(this,
                        "نحتاج صلاحية التخزين لحفظ الصورة",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void saveImage() {
        try {
            View view = captureArea;
            Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            view.draw(canvas);

            String filename = "Ayah_" + System.currentTimeMillis() + ".png";
            boolean saved = false;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saved = saveViaMediaStore(bitmap, filename);
            } else {
                saved = saveViaFile(bitmap, filename);
            }

            if (saved) {
                Toast.makeText(this, "✅ تم الحفظ في Pictures/Tilawat", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "❌ فشل الحفظ", Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            Log.e(TAG, "saveImage", e);
            Toast.makeText(this, "❌ " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean saveViaMediaStore(Bitmap bitmap, String filename) {
        java.io.OutputStream os = null;
        android.net.Uri uri = null;
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Tilawat");
            cv.put(MediaStore.Images.Media.IS_PENDING, 1);

            uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) return false;

            os = getContentResolver().openOutputStream(uri);
            if (os == null) return false;

            bitmap.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.flush();
            os.close();
            os = null;

            cv.clear();
            cv.put(MediaStore.Images.Media.IS_PENDING, 0);
            getContentResolver().update(uri, cv, null, null);

            return true;

        } catch (Exception e) {
            Log.e(TAG, "saveViaMediaStore", e);
            return false;
        } finally {
            try { if (os != null) os.close(); } catch (Exception ignored) {}
        }
    }

    private boolean saveViaFile(Bitmap bitmap, String filename) {
        try {
            File picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
            File tilawatDir = new File(picturesDir, "Tilawat");
            if (!tilawatDir.exists()) {
                if (!tilawatDir.mkdirs()) return false;
            }

            File file = new File(tilawatDir, filename);
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            fos.close();

            try {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DATA, file.getAbsolutePath());
                getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            } catch (Exception ignored) {}

            return true;

        } catch (Exception e) {
            Log.e(TAG, "saveViaFile", e);
            return false;
        }
    }

    private int dp(int val) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, val, getResources().getDisplayMetrics());
    }
}
