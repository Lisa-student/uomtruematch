package com.mcsp.truematch.service;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.mcsp.truematch.data.repository.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SocialsTrackerService extends BaseTrackerService {

    private UsageStatsManager usageStatsManager;
    private int updateCount = 0;

    // Social media package names with friendly names
    private final Map<String, String> socialApps = new HashMap<String, String>() {{
        put("com.instagram.android", "instagram");
        put("com.twitter.android", "twitter");
        put("com.zhiliaoapp.musically", "tiktok");
        put("com.tencent.mm", "wechat");
        put("com.facebook.katana", "facebook");
        put("com.google.android.youtube", "youtube");
        put("com.snapchat.android", "snapchat");
        put("com.whatsapp", "whatsapp");
        put("com.linkedin.android", "linkedin");
        put("com.pinterest", "pinterest");
        put("com.reddit.frontpage", "reddit");
        // Add more apps as needed
    }};

    @Override
    protected String getServiceName() {
        return "Social Media Tracker";
    }

    @Override
    protected int getNotificationId() {
        return 1002; // Unique ID for socials service
    }

    @Override
    protected long getIntervalMillis() {
        return 30000; // 30 seconds
    }

    @Override
    protected String getNotificationContent() {
        return "Tracking your social media usage periodically";
    }

    @Override
    public void onCreate() {
        // Initialize usage stats manager
        usageStatsManager = (UsageStatsManager) getApplicationContext().getSystemService(Context.USAGE_STATS_SERVICE);
        super.onCreate();
    }

    @Override
    protected void performTask() {
        updateCount++;
        Log.d("SocialsTrackerService", "📱 Checking social media usage #" + updateCount);
        trackSocialMediaUsage();
    }

    private void trackSocialMediaUsage() {
        long endTime = System.currentTimeMillis();
        long startTime = endTime - 1000 * 60 * 1; // last 1 minute

        List<UsageStats> stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, startTime, endTime);

        if (stats == null) {
            Log.d("SocialsTrackerService", "❌ No usage stats available");
            return;
        }

        if (SessionManager.isUserLoggedIn()) {
            String userId = SessionManager.getLoggedInUser().getUid();
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

            // Track total social media time for this minute
            long totalMinuteUsage = 0;
            Map<String, Long> appUsageThisMinute = new HashMap<>();

            for (UsageStats usage : stats) {
                String appName = socialApps.get(usage.getPackageName());
                if (appName != null) {
                    long timeUsed = usage.getTotalTimeInForeground() / 1000; // seconds

                    if (timeUsed > 0) {
                        appUsageThisMinute.put(appName, timeUsed);
                        totalMinuteUsage += timeUsed;
                        Log.d("SocialsTrackerService", "📱 " + appName + ": " + timeUsed + "s");
                    }
                }
            }

            // Update cumulative totals in Firestore - always call this to ensure all fields exist
            updateCumulativeUsage(userId, today, appUsageThisMinute, totalMinuteUsage);

            if (!appUsageThisMinute.isEmpty()) {
                updateNotification("Social media: " + totalMinuteUsage + "s used");
            } else {
                Log.d("SocialsTrackerService", "⏭️ No social media usage in the last minute");
                updateNotification("No social media usage detected");
            }

        } else {
            Log.d("SocialsTrackerService", "⚠️ User not logged in! Can't log app usage.");
            updateNotification("User not logged in");
        }
    }

    private void updateCumulativeUsage(String userId, String date, Map<String, Long> appUsage, long totalMinuteUsage) {
        String documentPath = "users/" + userId + "/socials_usage/" + date;

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Prepare the update operations
        Map<String, Object> updates = new HashMap<>();

        // Add individual app increments
        for (Map.Entry<String, Long> entry : appUsage.entrySet()) {
            updates.put(entry.getKey(), FieldValue.increment(entry.getValue()));
        }

        // Add total increment
        updates.put("totalSocialMedia", FieldValue.increment(totalMinuteUsage));
        updates.put("lastUpdated", FieldValue.serverTimestamp());
        updates.put("date", date); // Ensure date field exists

        // Use update with failure handler for first-time creation
        db.document(documentPath)
                .update(updates)
                .addOnFailureListener(e -> {
                    // Document doesn't exist yet, create it with ALL social media fields initialized to 0
                    Log.d("SocialsTrackerService", "📄 Creating new daily usage document with all fields initialized to 0");
                    Map<String, Object> initialData = createInitialSocialMediaDocument(appUsage, totalMinuteUsage, date);

                    db.document(documentPath)
                            .set(initialData, SetOptions.merge())
                            .addOnSuccessListener(aVoid ->
                                    Log.d("SocialsTrackerService", "✅ Created daily usage document with all social media fields"))
                            .addOnFailureListener(error ->
                                    Log.e("SocialsTrackerService", "❌ Failed to create document: " + error.getMessage()));
                })
                .addOnSuccessListener(aVoid ->
                        Log.d("SocialsTrackerService", "✅ Updated cumulative usage: " + totalMinuteUsage + "s"));
    }

    private Map<String, Object> createInitialSocialMediaDocument(Map<String, Long> appUsage, long totalMinuteUsage, String date) {
        Map<String, Object> initialData = new HashMap<>();

        // Initialize ALL social media apps to 0
        for (String appName : socialApps.values()) {
            initialData.put(appName, 0L);
        }

        // Now add the actual usage from this minute (overwrites the 0 for used apps)
        for (Map.Entry<String, Long> entry : appUsage.entrySet()) {
            initialData.put(entry.getKey(), entry.getValue());
        }

        // Add metadata fields
        initialData.put("totalSocialMedia", totalMinuteUsage);
        initialData.put("date", date);
        initialData.put("lastUpdated", FieldValue.serverTimestamp());
        initialData.put("createdAt", FieldValue.serverTimestamp());

        Log.d("SocialsTrackerService", "📊 Initialized document with " + socialApps.size() + " social media apps");

        return initialData;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d("SocialsTrackerService", "🔴 Social media tracking service destroyed");
    }
}