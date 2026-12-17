package com.example.tilawat;

import android.app.AlertDialog;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private DrawerLayout drawer;
    private RecyclerView list;
    private SurahAdapter adapter;
    private EditText searchInput;
    private TextView pageTitle;
    private LinearLayout mainCard, miniPlayer, emptyBox;
    private ImageView miniPlay, miniPrev, miniNext, miniClose, emptyIcon;
    private TextView miniTitle, miniArtist, emptyTitle, emptyDesc;
    private LinearLayout navHome, navFav, navRecent;
    private TextView navHomeText, navFavText, navRecentText;
    private ImageView navHomeIcon, navFavIcon, navRecentIcon;

    private final List<Surah> allSurahs = Playlist.get(this);
    private final List<Surah> visible = new ArrayList<>();
    private int currentFilter = 0;
    private boolean miniHidden = false;
    private int lastPlayedIdx = -1;

    private final Handler h = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            boolean playing = intent.getBooleanExtra(AudioService.STATE_PLAYING, false);
            int idx = intent.getIntExtra(AudioService.STATE_INDEX, -1);

            if (idx >= 0 && idx < allSurahs.size()) {
                miniTitle.setText(allSurahs.get(idx).title);
                miniArtist.setText(allSurahs.get(idx).reader);
                adapter.setCurrentPos(idx);

                if (idx != lastPlayedIdx) {
                    lastPlayedIdx = idx;
                    miniHidden = false;
                }
                if (!miniHidden) miniPlayer.setVisibility(View.VISIBLE);
            }
            miniPlay.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        }
    };

    @Override
    protected void onCreate(Bundle s) {
        try {
            Thread.setDefaultUncaughtExceptionHandler(new CrashLogger(getApplicationContext()));
        } catch (Exception ignored) {}
        super.onCreate(s);
        setContentView(R.layout.activity_main);

        // شرائط بيضاء في الرئيسية
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(0xFFFFFFFF);
            getWindow().setNavigationBarColor(0xFFFFFFFF);
        }
        // أيقونات داكنة (شريط الحالة + شريط التنقل)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int flags = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }

        if (Build.VERSION.SDK_INT >= 33) {
            try { requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 99); } catch (Exception ignored) {}
        }

        drawer = findViewById(R.id.drawer);
        list = findViewById(R.id.list);
        searchInput = findViewById(R.id.searchInput);
        pageTitle = findViewById(R.id.pageTitle);
        mainCard = findViewById(R.id.mainCard);
        miniPlayer = findViewById(R.id.miniPlayer);
        miniPlay = findViewById(R.id.miniPlay);
        miniPrev = findViewById(R.id.miniPrev);
        miniNext = findViewById(R.id.miniNext);
        miniClose = findViewById(R.id.miniClose);
        miniTitle = findViewById(R.id.miniTitle);
        miniArtist = findViewById(R.id.miniArtist);
        emptyBox = findViewById(R.id.emptyBox);
        emptyIcon = findViewById(R.id.emptyIcon);
        emptyTitle = findViewById(R.id.emptyTitle);
        emptyDesc = findViewById(R.id.emptyDesc);
        navHome = findViewById(R.id.navHome);
        navFav = findViewById(R.id.navFav);
        navRecent = findViewById(R.id.navRecent);
        navHomeIcon = findViewById(R.id.navHomeIcon);
        navHomeText = findViewById(R.id.navHomeText);
        navFavIcon = findViewById(R.id.navFavIcon);
        navFavText = findViewById(R.id.navFavText);
        navRecentIcon = findViewById(R.id.navRecentIcon);
        navRecentText = findViewById(R.id.navRecentText);

        adapter = new SurahAdapter(this, visible, new SurahAdapter.Listener() {
            @Override public void onPlay(int position) {
                if (position < 0 || position >= visible.size()) return;
                Surah su = visible.get(position);
                int idx = allSurahs.indexOf(su);
                Intent i = new Intent(MainActivity.this, AudioService.class);
                i.setAction(AudioService.ACTION_PLAY);
                i.putExtra(AudioService.EXTRA_INDEX, idx);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
                else startService(i);
                Store.addRecent(MainActivity.this, su.id);
            }

            @Override public void onFavorite(int id, int adapterPos) {
                // الأيقونة تتحدث فوراً في Adapter
                // هنا فقط نحدّث إذا كنا في المفضلة (لأن العنصر يجب أن يختفي)
                if (currentFilter == 1) {
                    applyFilter();
                }
                // وإلا لا نفعل شيء، القلب تغيّر بالفعل
            }
        });

        list.setLayoutManager(new LinearLayoutManager(this));
        list.setHasFixedSize(true);
        list.setItemViewCacheSize(10);
        list.setAdapter(adapter);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { applyFilter(); }
        });

        findViewById(R.id.menuBtn).setOnClickListener(v -> drawer.openDrawer(GravityCompat.END));

        findViewById(R.id.randomPlay).setOnClickListener(v -> {
            if (allSurahs.isEmpty()) return;
            int idx = (int)(Math.random() * allSurahs.size());
            Intent i = new Intent(this, AudioService.class);
            i.setAction(AudioService.ACTION_PLAY);
            i.putExtra(AudioService.EXTRA_INDEX, idx);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        });

        miniPlay.setOnClickListener(v -> sendAction(AudioService.ACTION_TOGGLE));
        miniPrev.setOnClickListener(v -> sendAction(AudioService.ACTION_PREV));
        miniNext.setOnClickListener(v -> sendAction(AudioService.ACTION_NEXT));
        miniClose.setOnClickListener(v -> {
            miniHidden = true;
            miniPlayer.setVisibility(View.GONE);
        });
        findViewById(R.id.miniInfo).setOnClickListener(v -> startActivity(new Intent(this, PlayerActivity.class)));

        navHome.setOnClickListener(v -> { currentFilter = 0; applyFilter(); // تحديث الإصدار ديناميكياً
        try {
        } catch (Exception ignored) {}

        updateNav(); });
        navFav.setOnClickListener(v -> { currentFilter = 1; applyFilter(); updateNav(); });
        navRecent.setOnClickListener(v -> { currentFilter = 2; applyFilter(); updateNav(); });

        findViewById(R.id.sideQuran).setOnClickListener(v -> { currentFilter = 0; applyFilter(); updateNav(); drawer.closeDrawers(); });
        findViewById(R.id.sideFav).setOnClickListener(v -> { currentFilter = 1; applyFilter(); updateNav(); drawer.closeDrawers(); });
        findViewById(R.id.sideAbout).setOnClickListener(v -> { startActivity(new Intent(this, AboutActivity.class)); drawer.closeDrawers(); });
        findViewById(R.id.sideShare).setOnClickListener(v -> { startActivity(new Intent(this, ShareActivity.class)); drawer.closeDrawers(); });

        try { findViewById(R.id.sideAdditions).setOnClickListener(v -> { startActivity(new android.content.Intent(this, AdditionsActivity.class)); drawer.closeDrawers(); }); } catch (Exception ignored) {}


        updateNav();
        applyFilter();
        h.post(startQuery);
    }

    private final Runnable startQuery = new Runnable() {
        @Override public void run() {
            try {
                sendAction(AudioService.ACTION_QUERY);
            } catch (Exception ignored) {}
            h.postDelayed(this, 2000);
        }
    };

    private void sendAction(String action) {
        Intent i = new Intent(this, AudioService.class);
        i.setAction(action);
        try {
            // فقط للإجراءات اللي تحتاج foreground
            boolean needFG = action.equals(AudioService.ACTION_PLAY)
                    || action.equals(AudioService.ACTION_TOGGLE)
                    || action.equals(AudioService.ACTION_NEXT)
                    || action.equals(AudioService.ACTION_PREV);
            if (Build.VERSION.SDK_INT >= 26 && needFG) {
                startForegroundService(i);
            } else {
                // QUERY, SEEK, REPEAT, STOP → startService عادي
                startService(i);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void applyFilter() {
        visible.clear();
        String q = searchInput.getText().toString().trim();

        if (currentFilter == 0) {
            for (Surah s : allSurahs) {
                if (q.isEmpty() || s.title.contains(q) || s.reader.contains(q)) visible.add(s);
            }
        } else if (currentFilter == 1) {
            for (Surah s : allSurahs) {
                if (Store.isFavorite(this, s.id) && (q.isEmpty() || s.title.contains(q) || s.reader.contains(q))) {
                    visible.add(s);
                }
            }
        } else {
            int[] recents = Store.getRecent(this);
            for (int id : recents) {
                for (Surah s : allSurahs) {
                    if (s.id == id) { visible.add(s); break; }
                }
            }
        }

        adapter.notifyDataSetChanged();

        if (currentFilter == 0) {
            mainCard.setVisibility(View.VISIBLE);
            pageTitle.setText("الرئيسية");
        } else if (currentFilter == 1) {
            mainCard.setVisibility(View.GONE);
            pageTitle.setText("المفضلة");
        } else {
            mainCard.setVisibility(View.GONE);
            pageTitle.setText("الأخيرة");
        }

        if (visible.isEmpty()) {
            emptyBox.setVisibility(View.VISIBLE);
            list.setVisibility(View.GONE);
            if (currentFilter == 1) {
                emptyIcon.setImageResource(R.drawable.ic_empty_star);
                emptyTitle.setText("لا توجد تلاوات مفضلة");
                emptyDesc.setText("اضغط على القلب بجوار التلاوة لإضافتها للمفضلة");
            } else if (currentFilter == 2) {
                emptyIcon.setImageResource(R.drawable.ic_empty_clock);
                emptyTitle.setText("لا توجد تلاوات مستمع إليها");
                emptyDesc.setText("سيتم عرض التلاوات التي تستمع إليها هنا");
            } else {
                emptyIcon.setImageResource(R.drawable.ic_empty_star);
                emptyTitle.setText("لا توجد نتائج");
                emptyDesc.setText("جرّب البحث بكلمات أخرى");
            }
        } else {
            emptyBox.setVisibility(View.GONE);
            list.setVisibility(View.VISIBLE);
        }
    }

    private void updateNav() {
        int active = 0xFF0288d1;
        int inactive = 0xFF90a4ae;
        navHomeIcon.setColorFilter(currentFilter == 0 ? active : inactive);
        navHomeText.setTextColor(currentFilter == 0 ? active : inactive);
        navFavIcon.setImageResource(currentFilter == 1 ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
        navFavIcon.setColorFilter(currentFilter == 1 ? 0xFFFF4757 : inactive);
        navFavText.setTextColor(currentFilter == 1 ? 0xFFFF4757 : inactive);
        navRecentIcon.setColorFilter(currentFilter == 2 ? active : inactive);
        navRecentText.setTextColor(currentFilter == 2 ? active : inactive);
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter(AudioService.BROADCAST_STATE);
        LocalBroadcastManager.getInstance(this).registerReceiver(rx, f);
        applyFilter();
        h.post(startQuery);
    }

    @Override
    protected void onPause() {
        super.onPause();
        h.removeCallbacks(startQuery);
        try { LocalBroadcastManager.getInstance(this).unregisterReceiver(rx); } catch (Exception ignored) {}
    }

    private void showExitDialog() {
        new AlertDialog.Builder(this)
                .setTitle("خروج من التطبيق")
                .setMessage("هل تود الخروج من التطبيق؟")
                .setPositiveButton("نعم", (dialog, which) -> {
                    dialog.dismiss();
                    finishAffinity();
                })
                .setNegativeButton("لا", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    @Override
    public void onBackPressed() {
        // لو الـ drawer مفتوح
        if (drawer != null && drawer.isDrawerOpen(GravityCompat.END)) {
            drawer.closeDrawer(GravityCompat.END);
            return;
        }
        // لو في تبويب غير الرئيسية
        if (currentFilter != 0) {
            currentFilter = 0;
            applyFilter();
            updateNav();
            return;
        }
        // نافذة الخروج
        showExitDialog();
    }

}
