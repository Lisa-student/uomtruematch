package com.mcsp.truematch.service;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.mcsp.truematch.data.repository.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SleepTrackerService extends BaseTrackerService {

    private UsageStatsManager usageStatsManager;
    private static final long INACTIVITY_THRESHOLD = 3 * 60 * 60 * 1000; // 3 hours
    private static final long MIN_SLEEP_DURATION = 3 * 60 * 60 * 1000; // 3 hours
    private static final int BEDTIME_START = 21; // 9 PM
    private static final int BEDTIME_END = 8;    // 8 AM

    private long potentialSleepStart = 0;
    private boolean trackingPotentialSleep = false;
    private String lastProcessedDate = "";

    @Override
    protected String getServiceName() {
        return "Sleep Tracker";
    }

    @Override
    protected int getNotificationId() {
        return 1004; // Unique ID for sleep service
    }

    @Override
    protected long getIntervalMillis() {
        return 30 * 60 * 1000; // Check every 30 minutes
    }

    @Override
    protected String getNotificationContent() {
        return "Monitoring sleep patterns";
    }

    @Override
    public void onCreate() {
        usageStatsManager = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        super.onCreate();
    }

    @Override
    protected void performTask() {
        renewWakeLock();
        Log.d("SleepTracker", "🔍 Checking for sleep patterns...");
        advancedSleepDetection();
    }

    private void advancedSleepDetection() {
        long currentTime = System.currentTimeMillis();
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(currentTime);
        int currentHour = calendar.get(Calendar.HOUR_OF_DAY);

        // Get current date for tracking
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date(currentTime));

        // Factor 1: Phone inactivity
        long lastUsage = getLastPhoneUsageTime();
        long inactivityDuration = currentTime - lastUsage;

        // Factor 2: Time of day
        boolean inSleepHours = isInSleepHours(currentHour);

        Log.d("SleepTracker", "⏰ Current hour: " + currentHour +
                ", In sleep hours: " + inSleepHours +
                ", Inactivity: " + formatDuration(inactivityDuration));

        if (inSleepHours && inactivityDuration >= INACTIVITY_THRESHOLD) {
            if (!trackingPotentialSleep) {
                // Start tracking potential sleep
                potentialSleepStart = lastUsage;
                trackingPotentialSleep = true;
                Log.d("SleepTracker", "🌙 Potential sleep started at: " +
                        new Date(potentialSleepStart) + " (" + formatDuration(inactivityDuration) + " inactivity)");
                updateNotification("Potential sleep detected");
            } else {
                // Continue tracking - check if we have a confirmed sleep session
                long sleepDuration = currentTime - potentialSleepStart;
                if (sleepDuration >= MIN_SLEEP_DURATION) {
                    confirmSleepSession(potentialSleepStart, currentTime, currentDate);
                    trackingPotentialSleep = false;
                }
            }
        } else if (!inSleepHours && trackingPotentialSleep) {
            // User woke up or left sleep hours
            long sleepDuration = currentTime - potentialSleepStart;
            if (sleepDuration >= MIN_SLEEP_DURATION) {
                confirmSleepSession(potentialSleepStart, currentTime, currentDate);
            } else {
                Log.d("SleepTracker", "❌ Sleep session too short: " + formatDuration(sleepDuration));
            }
            trackingPotentialSleep = false;
        } else if (!inSleepHours) {
            // Reset during daytime if we're not tracking
            trackingPotentialSleep = false;
            updateNotification("Monitoring sleep patterns");
        }

        // Check if we've moved to a new day and need to reset
        if (!currentDate.equals(lastProcessedDate)) {
            lastProcessedDate = currentDate;
            trackingPotentialSleep = false; // Reset for new day
            Log.d("SleepTracker", "📅 New day detected: " + currentDate);
        }
    }

    private boolean isInSleepHours(int currentHour) {
        // Core sleep hours: 9 PM to 8 AM
        return currentHour >= BEDTIME_START || currentHour <= BEDTIME_END;
    }

    private void confirmSleepSession(long sleepStart, long wakeTime, String date) {
        Log.d("SleepTracker", "✅ Confirmed sleep session!");
        Log.d("SleepTracker", "   🛌 Sleep start: " + new Date(sleepStart));
        Log.d("SleepTracker", "   ☀️ Wake time: " + new Date(wakeTime));
        Log.d("SleepTracker", "   ⏱️ Duration: " + formatDuration(wakeTime - sleepStart));
        Log.d("SleepTracker", "   📅 Date: " + date);

        saveSleepTimestamp(sleepStart, date);
        updateNotification("Sleep: " + formatDurationShort(wakeTime - sleepStart));
    }

    private void saveSleepTimestamp(long sleepTimestamp, String date) {
        if (!SessionManager.isUserLoggedIn()) {
            Log.d("SleepTracker", "⚠️ User not logged in - skipping sleep save");
            return;
        }

        String userId = SessionManager.getLoggedInUser().getUid();
        String documentPath = "users/" + userId + "/sleep_time/" + date;

        Map<String, Object> sleepData = new HashMap<>();
        sleepData.put("sleep_time", sleepTimestamp); // Single Firebase-compatible timestamp
        sleepData.put("last_updated", FieldValue.serverTimestamp());

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.document(documentPath)
                .set(sleepData)
                .addOnSuccessListener(aVoid -> {
                    Log.d("SleepTracker", "✅ Sleep timestamp saved to: " + documentPath);
                    Log.d("SleepTracker", "   🕒 Sleep time: " + new Date(sleepTimestamp));
                })
                .addOnFailureListener(e -> {
                    Log.e("SleepTracker", "❌ Failed to save sleep timestamp: " + e.getMessage());
                });
    }

    private long getLastPhoneUsageTime() {
        try {
            long endTime = System.currentTimeMillis();
            long startTime = endTime - 24 * 60 * 60 * 1000; // 24 hours

            List<UsageStats> stats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY, startTime, endTime);

            long lastUsed = 0;
            for (UsageStats usage : stats) {
                if (usage.getLastTimeUsed() > lastUsed) {
                    lastUsed = usage.getLastTimeUsed();
                }
            }

            // If no usage found, return a time 24 hours ago as fallback
            return lastUsed > 0 ? lastUsed : (endTime - 24 * 60 * 60 * 1000);

        } catch (Exception e) {
            Log.e("SleepTracker", "❌ Error getting usage stats", e);
            return System.currentTimeMillis() - 24 * 60 * 60 * 1000; // 24 hours ago as fallback
        }
    }

    private String formatDuration(long duration) {
        long hours = duration / (60 * 60 * 1000);
        long minutes = (duration % (60 * 60 * 1000)) / (60 * 1000);
        return hours + "h " + minutes + "m";
    }

    private String formatDurationShort(long duration) {
        long hours = duration / (60 * 60 * 1000);
        return hours + "h";
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d("SleepTracker", "🔴 Sleep tracking service destroyed");
    }
}