package com.example.founditapp;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "found_it_session";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_NAME = "user_name";
    private static final String KEY_AVATAR_PREFIX = "avatar_";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUserSession(String email, String fullName) {
        prefs.edit()
                .putString(KEY_EMAIL, email != null ? email.trim() : "")
                .putString(KEY_NAME, fullName != null ? fullName.trim() : "")
                .apply();
    }

    public String getUserEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getUserName() {
        return prefs.getString(KEY_NAME, "");
    }

    public void saveAvatarPath(String email, String path) {
        if (email == null || email.trim().isEmpty())
            return;
        prefs.edit().putString(KEY_AVATAR_PREFIX + email.trim().toLowerCase(), path != null ? path : "").apply();
    }

    public String getAvatarPath(String email) {
        if (email == null || email.trim().isEmpty())
            return "";
        return prefs.getString(KEY_AVATAR_PREFIX + email.trim().toLowerCase(), "");
    }

    public boolean isLoggedIn() {
        return !getUserEmail().isEmpty();
    }

    public void logout() {
        prefs.edit().remove(KEY_EMAIL).remove(KEY_NAME).apply();
    }
}
