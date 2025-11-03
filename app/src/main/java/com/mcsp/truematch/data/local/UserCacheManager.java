package com.mcsp.truematch.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.mcsp.truematch.data.model.UserDto;

public class UserCacheManager {

    private static final String PREF_NAME = "user_cache";
    private static final String KEY_USER = "cached_user";
    private static final String KEY_TIMESTAMP = "cached_timestamp";

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public UserCacheManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUser(UserDto user) {
        prefs.edit()
                .putString(KEY_USER, gson.toJson(user))
                .putLong(KEY_TIMESTAMP, System.currentTimeMillis())
                .apply();
    }

    public UserDto getCachedUser() {
        String json = prefs.getString(KEY_USER, null);
        if (json == null) return null;
        try {
            return gson.fromJson(json, UserDto.class);
        } catch (Exception e) {
            return null;
        }
    }

    public boolean isCacheFresh(long maxAgeMs) {
        long ts = prefs.getLong(KEY_TIMESTAMP, 0);
        return System.currentTimeMillis() - ts < maxAgeMs;
    }

    public void clearCache() {
        prefs.edit().clear().apply();
    }
}
