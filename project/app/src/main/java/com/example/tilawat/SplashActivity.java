package com.example.tilawat;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY = 2500; // 2.5 ثانية

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_splash);

        // شريط الحالة أزرق
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(0xFF008FDF);
        }
        // أيقونات بيضاء
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(0);
        }

        ImageView icon = findViewById(R.id.splashIcon);
        TextView title = findViewById(R.id.splashTitle);
        TextView subtitle = findViewById(R.id.splashSubtitle);

        // تأثير Fade In + Scale للأيقونة
        Animation fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
        fadeIn.setDuration(800);
        icon.startAnimation(fadeIn);

        // تأثير للأيقونة (نبض)
        icon.animate()
                .scaleX(1.1f)
                .scaleY(1.1f)
                .setDuration(700)
                .withEndAction(() -> icon.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(700)
                        .start())
                .start();

        // تأثير النص
        title.setAlpha(0f);
        title.animate().alpha(1f).setStartDelay(400).setDuration(600).start();

        subtitle.setAlpha(0f);
        subtitle.animate().alpha(1f).setStartDelay(700).setDuration(600).start();

        // الانتقال للنشاط الرئيسي بعد التأخير
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, SPLASH_DELAY);
    }

    @Override
    public void onBackPressed() {
        // منع الرجوع أثناء الـ splash
    }
}
