package com.example.tilawat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.widget.RemoteViews;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import java.util.List;

public class AudioService extends Service {
    public static final String ACTION_PLAY = "com.example.tilawat.PLAY";
    public static final String ACTION_TOGGLE = "com.example.tilawat.TOGGLE";
    public static final String ACTION_NEXT = "com.example.tilawat.NEXT";
    public static final String ACTION_PREV = "com.example.tilawat.PREV";
    public static final String ACTION_STOP = "com.example.tilawat.STOP";
    public static final String ACTION_QUERY = "com.example.tilawat.QUERY";
    public static final String ACTION_SEEK = "com.example.tilawat.SEEK";
    public static final String ACTION_REPEAT = "com.example.tilawat.REPEAT";
    public static final String EXTRA_INDEX = "index";
    public static final String EXTRA_POSITION = "position";

    public static final String BROADCAST_STATE = "com.example.tilawat.STATE";
    public static final String STATE_PLAYING = "playing";
    public static final String STATE_INDEX = "index";
    public static final String STATE_POS = "pos";
    public static final String STATE_DUR = "dur";
    public static final String STATE_REPEAT = "repeat";

    private static final String CH = "tilawat_playback";
    private static final int NOTIF_ID = 2001;

    private MediaSessionCompat mediaSession;
    private MediaPlayer player;
    private List<Surah> list;
    private int currentIndex = -1;
    private boolean prepared = false;
    private int repeatMode = 0;

    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            broadcastState();
            updateSessionState();
            h.postDelayed(this, 500);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        list = Playlist.get(this);
        repeatMode = Store.getRepeatMode(this);
        createChannel();

        mediaSession = new MediaSessionCompat(this, "TilawatPlayer");
        mediaSession.setActive(true);
        mediaSession.setCallback(new MediaSessionCompat.Callback() {
            @Override public void onPlay() { if (!isPlaying()) toggle(); }
            @Override public void onPause() { if (isPlaying()) toggle(); }
            @Override public void onSkipToNext() { next(); }
            @Override public void onSkipToPrevious() { prev(); }
            @Override public void onStop() { stopAll(); }
        });
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CH, "مشغل التلاوات", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            ch.setSound(null, null);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;
        String action = intent.getAction();
        if (action == null) return START_STICKY;

        // لو الخدمة تلقت startForegroundService، لازم نستدعي startForeground
        // خلال 5 ثواني، وإلا كراش
        try {
            if (!action.equals(ACTION_STOP) && !action.equals(ACTION_QUERY)
                    && !action.equals(ACTION_SEEK)) {
                // نشغل الـ foreground مع إشعار مؤقت حتى نبدأ التشغيل الفعلي
                Notification placeholder = buildPlaceholderNotification();
                startForeground(NOTIF_ID, placeholder);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        switch (action) {
            case ACTION_PLAY: playIndex(intent.getIntExtra(EXTRA_INDEX, 0)); break;
            case ACTION_TOGGLE: toggle(); break;
            case ACTION_NEXT: next(); break;
            case ACTION_PREV: prev(); break;
            case ACTION_REPEAT: cycleRepeat(); break;
            case ACTION_SEEK:
                if (player != null && prepared) player.seekTo(intent.getIntExtra(EXTRA_POSITION, 0));
                break;
            case ACTION_STOP: stopAll(); break;
            case ACTION_QUERY: broadcastState(); updateSessionState(); break;
        }
        return START_STICKY;
    }

    private void cycleRepeat() {
        repeatMode = (repeatMode + 1) % 3;
        Store.setRepeatMode(this, repeatMode);
        showNotification();
        broadcastState();
    }

    private void playIndex(int idx) {
        if (idx < 0 || idx >= list.size()) return;

        if (currentIndex == idx && player != null && prepared) {
            if (!player.isPlaying()) {
                player.start();
                showNotification();
                broadcastState();
                h.removeCallbacks(tick);
                h.post(tick);
            }
            return;
        }

        currentIndex = idx;
        Surah s = list.get(idx);

        if (player != null) {
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
        prepared = false;

        try {
            // استخدام getIdentifier للعثور على المورد في res/raw
            int resId = getResources().getIdentifier(s.rawName, "raw", getPackageName());
            if (resId == 0) {
                // ما لقى الملف - ننتقل للتالي
                h.postDelayed(() -> next(), 200);
                return;
            }

            // MediaPlayer.create() - الطريقة الأضمن
            player = MediaPlayer.create(this, resId);
            if (player == null) {
                h.postDelayed(() -> next(), 200);
                return;
            }

            prepared = true;
            player.setOnCompletionListener(mp -> onTrackEnded());
            player.setOnErrorListener((mp, what, extra) -> {
                h.postDelayed(() -> next(), 300);
                return true;
            });

            player.start();

            updateMetadata();
            updateSessionState();
            showNotification();
            broadcastState();
            h.removeCallbacks(tick);
            h.post(tick);

        } catch (Exception e) {
            e.printStackTrace();
            h.postDelayed(() -> next(), 300);
        }
    }

    private void onTrackEnded() {
        if (repeatMode == 2) {
            if (player != null) {
                try {
                    player.seekTo(0);
                    player.start();
                    return;
                } catch (Exception e) { e.printStackTrace(); }
            }
        }
        next();
    }

    private void updateMetadata() {
        if (currentIndex < 0 || currentIndex >= list.size()) return;
        Surah s = list.get(currentIndex);
        MediaMetadataCompat md = new MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, s.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, s.reader)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, (player != null && prepared) ? player.getDuration() : 0)
                .build();
        mediaSession.setMetadata(md);
    }

    private void updateSessionState() {
        int state = isPlaying() ? PlaybackStateCompat.STATE_PLAYING : (prepared ? PlaybackStateCompat.STATE_PAUSED : PlaybackStateCompat.STATE_NONE);
        long pos = (player != null && prepared) ? player.getCurrentPosition() : 0;
        PlaybackStateCompat ps = new PlaybackStateCompat.Builder()
                .setState(state, pos, 1f)
                .setActions(PlaybackStateCompat.ACTION_PLAY | PlaybackStateCompat.ACTION_PAUSE |
                            PlaybackStateCompat.ACTION_PLAY_PAUSE | PlaybackStateCompat.ACTION_SKIP_TO_NEXT |
                            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS | PlaybackStateCompat.ACTION_STOP |
                            PlaybackStateCompat.ACTION_SEEK_TO)
                .build();
        mediaSession.setPlaybackState(ps);
    }

    private void toggle() {
        if (player == null || !prepared) { playIndex(currentIndex >= 0 ? currentIndex : 0); return; }
        if (player.isPlaying()) player.pause(); else player.start();
        updateSessionState();
        showNotification();
        broadcastState();
    }

    private void next() {
        if (list.isEmpty()) return;
        playIndex(currentIndex < 0 ? 0 : (currentIndex + 1) % list.size());
    }

    private void prev() {
        if (list.isEmpty()) return;
        playIndex(currentIndex < 0 ? 0 : (currentIndex - 1 + list.size()) % list.size());
    }

    private void stopAll() {
        h.removeCallbacks(tick);
        if (player != null) { try { player.release(); } catch (Exception ignored) {} player = null; }
        prepared = false;
        currentIndex = -1;
        if (mediaSession != null) mediaSession.setActive(false);
        stopForeground(true);
        stopSelf();
        broadcastState();
    }

    private boolean isPlaying() { return player != null && prepared && player.isPlaying(); }

    private void broadcastState() {
        Intent i = new Intent(BROADCAST_STATE);
        i.putExtra(STATE_PLAYING, isPlaying());
        i.putExtra(STATE_INDEX, currentIndex);
        i.putExtra(STATE_REPEAT, repeatMode);
        try {
            i.putExtra(STATE_POS, (player != null && prepared) ? player.getCurrentPosition() : 0);
            i.putExtra(STATE_DUR, (player != null && prepared) ? player.getDuration() : 0);
        } catch (Exception ignored) {}
        LocalBroadcastManager.getInstance(this).sendBroadcast(i);
    }

    private void showNotification() {
        String title = "تلاوة";
        String sub = "";
        if (currentIndex >= 0 && currentIndex < list.size()) {
            title = list.get(currentIndex).title;
            sub = list.get(currentIndex).reader;
        }

        Intent open = new Intent(this, PlayerActivity.class);
        open.putExtra("index", currentIndex);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent piToggle = PendingIntent.getService(this, 1, new Intent(this, AudioService.class).setAction(ACTION_TOGGLE), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent piPrev = PendingIntent.getService(this, 2, new Intent(this, AudioService.class).setAction(ACTION_PREV), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent piNext = PendingIntent.getService(this, 3, new Intent(this, AudioService.class).setAction(ACTION_NEXT), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        RemoteViews bigView = new RemoteViews(getPackageName(), R.layout.notification_player);
        bigView.setTextViewText(R.id.nTitle, title);
        bigView.setTextViewText(R.id.nSub, sub);
        bigView.setImageViewResource(R.id.nPlay, isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
        bigView.setOnClickPendingIntent(R.id.nPlay, piToggle);
        bigView.setOnClickPendingIntent(R.id.nPrev, piPrev);
        bigView.setOnClickPendingIntent(R.id.nNext, piNext);

        RemoteViews smallView = new RemoteViews(getPackageName(), R.layout.notification_player_small);
        smallView.setTextViewText(R.id.nTitleSmall, title);
        smallView.setImageViewResource(R.id.nPlaySmall, isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
        smallView.setOnClickPendingIntent(R.id.nPlaySmall, piToggle);

        androidx.media.app.NotificationCompat.MediaStyle mediaStyle =
                new androidx.media.app.NotificationCompat.MediaStyle()
                        .setMediaSession(mediaSession.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2);

        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_mosque)
                .setColor(0xFF0288d1)
                .setContentTitle(title)
                .setContentText(sub)
                .setContentIntent(pi)
                .setOngoing(isPlaying())
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setStyle(mediaStyle)
                .setCustomContentView(smallView)
                .setCustomBigContentView(bigView)
                .setCustomHeadsUpContentView(smallView)
                .addAction(R.drawable.ic_prev, "السابق", piPrev)
                .addAction(isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play, isPlaying() ? "إيقاف" : "تشغيل", piToggle)
                .addAction(R.drawable.ic_next, "التالي", piNext);

        Notification n = b.build();
        try {
            if (isPlaying()) {
                startForeground(NOTIF_ID, n);
            } else {
                NotificationManager nm = getSystemService(NotificationManager.class);
                if (nm != null) nm.notify(NOTIF_ID, n);
            }
        } catch (Exception e) {
            e.printStackTrace();
            try {
                NotificationManager nm = getSystemService(NotificationManager.class);
                if (nm != null) nm.notify(NOTIF_ID, n);
            } catch (Exception ignored) {}
        }
    }

    @Nullable @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onDestroy() {
        h.removeCallbacks(tick);
        if (player != null) { try { player.release(); } catch (Exception ignored) {} }
        if (mediaSession != null) mediaSession.release();
        super.onDestroy();
    }

    private Notification buildPlaceholderNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return new NotificationCompat.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_play_circle_filled)
                .setColor(0xFF008FDF)
                .setContentTitle("تلاوات")
                .setContentText("جاري التحميل...")
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

}
