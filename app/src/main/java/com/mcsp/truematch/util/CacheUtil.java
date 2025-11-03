// com/mcsp/truematch/util/CacheUtil.java
package com.mcsp.truematch.util;

import android.content.Context;
import android.content.SharedPreferences;
public class CacheUtil {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("local_cache", Context.MODE_PRIVATE);
    }

    public static void saveString(Context c, String key, String val) {
        prefs(c).edit().putString(key, val).apply();
    }

    public static String getString(Context c, String key) {
        return prefs(c).getString(key, null);
    }

    public static void clear(Context c, String key) {
        prefs(c).edit().remove(key).apply();
    }

}
