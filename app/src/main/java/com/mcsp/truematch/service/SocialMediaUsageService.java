package com.mcsp.truematch.service;

import android.content.Context;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.firestore.FirebaseFirestore;
import com.mcsp.truematch.data.repository.SessionManager;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SocialMediaUsageService extends Worker {

    public SocialMediaUsageService(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        UsageStatsManager usageStatsManager = (UsageStatsManager) getApplicationContext().getSystemService(Context.USAGE_STATS_SERVICE);

        long endTime = System.currentTimeMillis();
        long startTime = endTime - 1000 * 60 * 1; // last 1 minute

        List<UsageStats> stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, startTime, endTime);

        if (stats == null) return Result.success();

        // Social media package names
        Set<String> socialApps = new HashSet<>(Arrays.asList(
                "com.instagram.android",
                "com.twitter.android",
                "com.zhiliaoapp.musically", // TikTok
                "com.tencent.mm",           // WeChat
                "com.facebook.katana",
                "com.google.android.youtube"
        ));

        if(SessionManager.isUserLoggedIn()) {
            for (UsageStats usage : stats) {
                if (socialApps.contains(usage.getPackageName())) {
                    long timeUsed = usage.getTotalTimeInForeground() / 1000; // seconds

                    // Save to Firestore (pseudo code)
                    Map<String, Object> data = new HashMap<>();
                    data.put("package", usage.getPackageName());
                    data.put("timeUsed", timeUsed);
                    data.put("timestamp", new Date());

                    FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(SessionManager.getLoggedInUser().getUid())
                            .collection("social_media_usage")
                            .add(data);
                    Log.d("AppUsageService", "✅ Logged app usage for " + usage.getPackageName());
                }
            }
        } else {
            Log.d("AppUsageService", "⚠️ User not logged in! Can't logg users app usage.");
        }

        return Result.success();
    }

}

