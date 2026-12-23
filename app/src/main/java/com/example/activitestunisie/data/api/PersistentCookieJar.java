package com.example.activitestunisie.data.api;

import android.content.Context;
import com.example.activitestunisie.util.SessionManager;
import java.util.ArrayList;
import java.util.List;
import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;

public class PersistentCookieJar implements CookieJar {
    private final SessionManager sessionManager;
    private final List<Cookie> cookieCache = new ArrayList<>();

    public PersistentCookieJar(Context context) {
        this.sessionManager = SessionManager.getInstance(context);
        loadSavedCookies();
    }

    private void loadSavedCookies() {
        String saved = sessionManager.getCookies();
        if (saved != null && !saved.isEmpty()) {
            String[] parts = saved.split("; ");
            for (String part : parts) {
                if (part.contains("=")) {
                    String[] nameValue = part.split("=", 2);
                    Cookie.Builder builder = new Cookie.Builder()
                            .name(nameValue[0].trim())
                            .value(nameValue[1].trim())
                            .path("/");
                    try {
                        HttpUrl parsed = HttpUrl.parse(com.example.activitestunisie.BuildConfig.BASE_URL);
                        String host = parsed != null ? parsed.host() : "10.0.2.2";
                        builder.domain(host);
                    } catch (Exception e) {
                        builder.domain("10.0.2.2");
                    }
                    cookieCache.add(builder.build());
                }
            }
        }
    }

    @Override
    public synchronized void saveFromResponse(HttpUrl url, List<Cookie> cookies) {
        boolean changed = false;
        for (Cookie cookie : cookies) {
            for (int i = cookieCache.size() - 1; i >= 0; i--) {
                if (cookieCache.get(i).name().equals(cookie.name())) {
                    cookieCache.remove(i);
                }
            }
            cookieCache.add(cookie);
            changed = true;
        }

        if (changed) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < cookieCache.size(); i++) {
                if (i > 0) sb.append("; ");
                sb.append(cookieCache.get(i).name()).append("=").append(cookieCache.get(i).value());
            }
            sessionManager.saveCookies(sb.toString());
        }
    }

    @Override
    public synchronized List<Cookie> loadForRequest(HttpUrl url) {
        List<Cookie> validCookies = new ArrayList<>();
        for (Cookie cookie : cookieCache) {
            if (cookie.expiresAt() >= System.currentTimeMillis()) {
                validCookies.add(cookie);
            }
        }
        return validCookies;
    }

    public synchronized void clear() {
        cookieCache.clear();
        sessionManager.clearCookies();
    }
}
