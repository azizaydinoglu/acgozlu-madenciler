package com.madenciler.oyun;

import android.content.Context;
import android.content.SharedPreferences;

public class FirebaseConfig {
    // 1. ADIM: Firebase Realtime Database URL'nizi buraya yapistirin (sonda "/" olmadan).
    // Ornek: "https://acgozlu-madenciler-default-rtdb.europe-west1.firebasedatabase.app"
    // Dilerseniz APK icindeki "Ayarlar" butonundan da degistirebilirsiniz.
    public static final String DEFAULT_FIREBASE_URL =
            "https://udemyegitim2-24b6d-default-rtdb.firebaseio.com";

    private static final String PREFS_NAME = "madenciler_prefs";
    private static final String KEY_FIREBASE_URL = "firebase_url";
    private static final String KEY_PLAYER_ID = "player_id";
    private static final String KEY_PLAYER_NAME = "player_name";
    private static final String KEY_PLAYER_AVATAR = "player_avatar";

    public static String getBaseUrl(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_FIREBASE_URL, DEFAULT_FIREBASE_URL);
        return cleanUrl(saved);
    }

    public static void setBaseUrl(Context context, String url) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_FIREBASE_URL, cleanUrl(url)).apply();
    }

    public static boolean isConfigured(Context context) {
        String url = getBaseUrl(context);
        return url != null
                && url.startsWith("https://")
                && !url.contains("BURAYA-FIREBASE-ADRESINIZ");
    }

    public static String cleanUrl(String url) {
        if (url == null) return "";
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    public static String getOrCreatePlayerId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String id = prefs.getString(KEY_PLAYER_ID, null);
        if (id == null || id.isEmpty()) {
            id = "p_" + Long.toHexString(System.currentTimeMillis()) + "_" + (int) (Math.random() * 9000 + 1000);
            prefs.edit().putString(KEY_PLAYER_ID, id).apply();
        }
        return id;
    }

    public static String getSavedName(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PLAYER_NAME, "");
    }

    public static void saveName(Context context, String name) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_PLAYER_NAME, name).apply();
    }

    public static int getSavedAvatarIndex(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_PLAYER_AVATAR, 0);
    }

    public static void saveAvatarIndex(Context context, int index) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putInt(KEY_PLAYER_AVATAR, index).apply();
    }
}
