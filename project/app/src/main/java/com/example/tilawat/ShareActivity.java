package com.example.tilawat;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class ShareActivity extends AppCompatActivity {
    private static final String APP_LINK = "https://salahahmedyn.free.nf/recitations/telewat.apk";

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_share);

        // شرائط بيضاء
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(0xFFFFFFFF);
            getWindow().setNavigationBarColor(0xFFFFFFFF);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int flags = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }

        ImageView back = findViewById(R.id.backBtn);
        back.setOnClickListener(v -> finish());

        LinearLayout wa = findViewById(R.id.whatsappShare);
        LinearLayout tg = findViewById(R.id.telegramShare);
        LinearLayout link = findViewById(R.id.linkShare);

        wa.setOnClickListener(v -> {
            String text = "تطبيق تلاوات خاشعة - استمع إلى أجمل تلاوات القرآن الكريم\n\n" + APP_LINK;
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=" + Uri.encode(text)));
            startActivity(i);
        });

        tg.setOnClickListener(v -> {
            String text = "تطبيق تلاوات خاشعة - استمع إلى أجمل تلاوات القرآن الكريم";
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/share/url?url=" + Uri.encode(APP_LINK) + "&text=" + Uri.encode(text)));
            startActivity(i);
        });

        link.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("link", APP_LINK));
            Toast.makeText(this, "تم نسخ الرابط", Toast.LENGTH_SHORT).show();
        });
    }
}
