package com.example.datedemo;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;

public class UserIdStore {
    private static final String PREF = "user_prefs";
    private static final String KEY = "user_id";
    public static String get(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String id = sp.getString(KEY, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            sp.edit().putString(KEY, id).apply();
        }
        return id;
    }
}
