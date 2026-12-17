package com.example.tilawat;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

public class Store {
    private static final String PREF = "tilawat_prefs";
    private static final String KEY_FAV = "favorites";
    private static final String KEY_RECENT = "recent";
    private static final String KEY_REPEAT = "repeat_mode";

    public static Set<Integer> getFavorites(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        Set<String> s = sp.getStringSet(KEY_FAV, new HashSet<>());
        Set<Integer> out = new HashSet<>();
        for (String x : s) try { out.add(Integer.parseInt(x)); } catch (Exception ignored) {}
        return out;
    }

    public static boolean isFavorite(Context ctx, int id) {
        return getFavorites(ctx).contains(id);
    }

    public static boolean toggleFavorite(Context ctx, int id) {
        Set<Integer> favs = getFavorites(ctx);
        boolean added;
        if (favs.contains(id)) { favs.remove(id); added = false; }
        else { favs.add(id); added = true; }
        Set<String> s = new HashSet<>();
        for (Integer x : favs) s.add(String.valueOf(x));
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putStringSet(KEY_FAV, s).commit();
        return added;
    }

    public static void addRecent(Context ctx, int id) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String data = sp.getString(KEY_RECENT, "");
        String[] parts = data.isEmpty() ? new String[0] : data.split(",");
        StringBuilder sb = new StringBuilder(String.valueOf(id));
        int count = 1;
        for (String p : parts) {
            if (count >= 10) break;
            if (!p.equals(String.valueOf(id)) && !p.isEmpty()) {
                sb.append(",").append(p);
                count++;
            }
        }
        sp.edit().putString(KEY_RECENT, sb.toString()).apply();
    }

    public static int[] getRecent(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String data = sp.getString(KEY_RECENT, "");
        if (data.isEmpty()) return new int[0];
        String[] parts = data.split(",");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try { out[i] = Integer.parseInt(parts[i]); } catch (Exception e) { out[i] = -1; }
        }
        return out;
    }

    // 0 = لا تكرار، 1 = تكرار الكل، 2 = تكرار واحدة
    public static int getRepeatMode(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_REPEAT, 0);
    }

    public static void setRepeatMode(Context ctx, int mode) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt(KEY_REPEAT, mode).commit();
    }
}
