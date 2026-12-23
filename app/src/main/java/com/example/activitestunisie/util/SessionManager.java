package com.example.activitestunisie.util;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.activitestunisie.data.model.User;
import com.google.gson.Gson;

public class SessionManager {
    private static final String PREF_NAME = "activites_tunisie_prefs";
    private static final String KEY_USER = "current_user";
    private static final String KEY_COOKIES = "session_cookies";
    private static final String KEY_NIGHT_MODE = "night_mode";
    private static final String KEY_GPS_RADIUS = "gps_radius";
    private static final String KEY_LAST_SYNC = "last_sync_time";

    private static SessionManager instance;
    private final SharedPreferences prefs;
    private final Gson gson;

    private SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        gson = GsonProvider.getGson();
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    public void saveUser(User user) {
        if (user == null) {
            prefs.edit().remove(KEY_USER).apply();
        } else {
            prefs.edit().putString(KEY_USER, gson.toJson(user)).apply();
        }
    }

    public User getUser() {
        String json = prefs.getString(KEY_USER, null);
        if (json == null) return null;
        try {
            return gson.fromJson(json, User.class);
        } catch (Exception e) {
            return null;
        }
    }

    public boolean isLoggedIn() {
        return getUser() != null;
    }

    public void logout() {
        prefs.edit().remove(KEY_USER).remove(KEY_COOKIES).apply();
    }

    public void saveCookies(String cookies) {
        prefs.edit().putString(KEY_COOKIES, cookies).apply();
    }

    public String getCookies() {
        return prefs.getString(KEY_COOKIES, null);
    }

    public void clearCookies() {
        prefs.edit().remove(KEY_COOKIES).apply();
    }

    public void setNightMode(boolean nightMode) {
        prefs.edit().putBoolean(KEY_NIGHT_MODE, nightMode).apply();
    }

    public boolean isNightMode() {
        return prefs.getBoolean(KEY_NIGHT_MODE, false);
    }

    public void setGpsRadius(int radiusKm) {
        prefs.edit().putInt(KEY_GPS_RADIUS, radiusKm).apply();
    }

    public int getGpsRadius() {
        return prefs.getInt(KEY_GPS_RADIUS, 10);
    }

    public void setLastSyncTime(String time) {
        prefs.edit().putString(KEY_LAST_SYNC, time).apply();
    }

    public String getLastSyncTime() {
        return prefs.getString(KEY_LAST_SYNC, "Jamais");
    }
}
