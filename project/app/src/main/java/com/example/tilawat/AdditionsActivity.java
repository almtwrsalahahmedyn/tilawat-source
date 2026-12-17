package com.example.tilawat;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class AdditionsActivity extends AppCompatActivity {
    private static final String TAG = "AdditionsActivity";

    public static class Addition {
        public String title;
        public int iconRes;
        public Class<?> target;
        public Addition(String title, int iconRes, Class<?> target) {
            this.title = title;
            this.iconRes = iconRes;
            this.target = target;
        }
    }

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        try {
            setContentView(R.layout.activity_additions);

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

            View back = findViewById(R.id.backBtn);
            if (back != null) back.setOnClickListener(v -> finish());

            List<Addition> items = new ArrayList<>();
            items.add(new Addition("تحدي إكمال الآية", R.drawable.ic_challenge, VerseChallengeActivity.class));
            items.add(new Addition("محرك البحث الذكي", R.drawable.ic_search, null));
            items.add(new Addition("ذاكرة الآيات السريعة", R.drawable.ic_memory, MemoryGameActivity.class));
            items.add(new Addition("تخمين السورة", R.drawable.ic_question, GuessSurahActivity.class));
            items.add(new Addition("عجلة الآيات", R.drawable.ic_wheel, WheelActivity.class));
            items.add(new Addition("المسبحة الاحترافية", R.drawable.ic_beads, TasbihActivity.class));
            items.add(new Addition("آية اليوم", R.drawable.ic_verse_day, VerseDayActivity.class));

            RecyclerView list = findViewById(R.id.additionsList);
            if (list != null) {
                list.setLayoutManager(new LinearLayoutManager(this));
                list.setAdapter(new Adapter(items));
            }
        } catch (Exception e) {
            Log.e(TAG, "onCreate error", e);
            try { Toast.makeText(this, "حدث خطأ", Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
            finish();
        }
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final List<Addition> items;
        Adapter(List<Addition> items) { this.items = items; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(AdditionsActivity.this)
                    .inflate(R.layout.item_addition, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Addition a = items.get(position);
            h.title.setText(a.title);
            h.icon.setImageResource(a.iconRes);
            h.itemView.setOnClickListener(v -> {
                try {
                    if (a.target != null) {
                        startActivity(new android.content.Intent(AdditionsActivity.this, a.target));
                    } else {
                        Toast.makeText(AdditionsActivity.this, a.title + " - قيد الإنشاء", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception ignored) {}
            });
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView icon;
            TextView title;
            VH(@NonNull View v) {
                super(v);
                icon = v.findViewById(R.id.itemIcon);
                title = v.findViewById(R.id.itemTitle);
            }
        }
    }
}
