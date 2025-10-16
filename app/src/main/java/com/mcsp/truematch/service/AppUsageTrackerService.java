package com.mcsp.truematch.service;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.data.repository.UsageRepository;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class AppUsageTrackerService extends BaseTrackerService implements DefaultLifecycleObserver {


    private volatile boolean initialLoadDone = false;

    private static final String TAG = "AppUsageService";

    private UsageRepository usageRepository;

    // Tracking state
    private boolean isForeground = false;
    private long usageStartMs = -1L;        // when user brought app to foreground
    private long todaysAccumulatedMs = 0L;  // total so far today
    private String currentDayKey;           // "yyyy-MM-dd" for local tz

    private int updateCount = 0;

    @Override
    protected String getServiceName() {
        return "App Usage Tracker";
    }

    @Override
    protected int getNotificationId() {
        return 1005; // unique
    }

    @Override
    protected long getIntervalMillis() {
        return 30_000; // flush every 30s
    }

    @Override
    protected String getNotificationContent() {
        return "Tracking your daily in-app time";
    }

    @Override
    public void onCreate() {
        usageRepository = new UsageRepository(new FirestoreDataSource());

        long now = System.currentTimeMillis();
        currentDayKey = dayKey(now);

        // PRELOAD today's existing total from Firestore
        if (SessionManager.isUserLoggedIn()) {
            String userId = SessionManager.getLoggedInUser().getUid();
            usageRepository.getDailyUsageTotal(userId, now)
                    .addOnSuccessListener(total -> {
                        todaysAccumulatedMs = Math.max(0L, total);
                        initialLoadDone = true;
                        Log.d(TAG, "☁️ Loaded today's total from Firestore: " + todaysAccumulatedMs + " ms");

                        // If the app is currently in foreground, start a fresh segment from 'now'
                        if (ProcessLifecycleOwner.get().getLifecycle().getCurrentState()
                                .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                            isForeground = true;
                            usageStartMs = System.currentTimeMillis();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.w(TAG, "⚠️ Failed to load today's total; starting from 0", e);
                        initialLoadDone = true; // allow periodic writes anyway
                    });
        } else {
            // Not logged in; allow service to run but writes will no-op
            initialLoadDone = true;
        }

        // Observe app lifecycle
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);

        // If already foreground when service starts, mark foreground (baseline may be adjusted after load)
        if (ProcessLifecycleOwner.get().getLifecycle().getCurrentState()
                .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
            onStart(ProcessLifecycleOwner.get());
        }

        super.onCreate();
    }

    // ------------------- Lifecycle (app-level) -------------------

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        // App entered foreground
        if (!isForeground) {
            isForeground = true;
            usageStartMs = System.currentTimeMillis();
            Log.d(TAG, "▶️ app foreground at " + usageStartMs);
        }
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        // App went background
        if (isForeground) {
            long now = System.currentTimeMillis();
            rollAndAccumulate(now);
            isForeground = false;
            usageStartMs = -1L;
            Log.d(TAG, "⏸ app background at " + now + " (today=" + todaysAccumulatedMs + " ms)");
        }
    }

    // ------------------- Periodic flush -------------------

    @Override
    protected void performTask() {
        // Skip first flush until we seeded today's value, to avoid overwriting with 0
        if (!initialLoadDone) {
            Log.d(TAG, "⏳ Waiting for initial Firestore load before first write");
            return;
        }

        updateCount++;
        renewWakeLock();

        long now = System.currentTimeMillis();

        if (isForeground) {
            rollAndAccumulate(now);
            usageStartMs = now; // continue the running segment
        } else {
            maybeRolloverWithoutActiveSegment(now);
        }

        saveDailyUsage(todaysAccumulatedMs, now);
        updateNotification("Usage synced #" + updateCount + " • " + formatDuration(todaysAccumulatedMs));
    }

    // ------------------- Persistence -------------------

    private void saveDailyUsage(long totalMs, long timestampMs) {
        if (!SessionManager.isUserLoggedIn()) {
            Log.d(TAG, "⚠️ User not logged in - skip save");
            return;
        }
        String userId = SessionManager.getLoggedInUser().getUid();
        usageRepository.saveDailyUsage(userId, totalMs, timestampMs)
                .addOnSuccessListener(v -> Log.d(TAG, "💾 Saved daily usage " + formatDuration(totalMs) + " for " + currentDayKey))
                .addOnFailureListener(e -> Log.e(TAG, "❌ Save failed: " + e.getMessage(), e));
    }

    // ------------------- Day rollover logic -------------------

    /**
     * Accumulates elapsed time since usageStartMs into the correct day(s),
     * splitting at midnight if needed, and updates currentDayKey.
     */
    private void rollAndAccumulate(long now) {
        if (usageStartMs < 0) return;

        String startDay = dayKey(usageStartMs);
        String nowDay = dayKey(now);

        if (startDay.equals(nowDay)) {
            // Same day -> simple add
            todaysAccumulatedMs += (now - usageStartMs);
        } else {
            // Crossed midnight: add remainder to previous day, save it, then reset for new day
            long midnightMs = startOfDayMillis(now); // start of "now" day
            long prevDayPortion = midnightMs - usageStartMs; // >= 0
            todaysAccumulatedMs += Math.max(0, prevDayPortion);

            // Save/overwrite previous day final total
            long prevDayTimestamp = midnightMs - 1;
            saveDailyUsage(todaysAccumulatedMs, prevDayTimestamp);

            // Reset counters for new day
            currentDayKey = nowDay;
            todaysAccumulatedMs = 0L;

            // Carry over the remaining running segment from midnight to now into the new day
            todaysAccumulatedMs += (now - midnightMs);
        }
    }

    /**
     * If midnight passed while we were in background, just roll day key.
     */
    private void maybeRolloverWithoutActiveSegment(long now) {
        String nowDay = dayKey(now);
        if (!nowDay.equals(currentDayKey)) {
            long prevDayTimestamp = startOfDayMillis(now) - 1;
            saveDailyUsage(todaysAccumulatedMs, prevDayTimestamp);

            currentDayKey = nowDay;
            todaysAccumulatedMs = 0L;

            // Optional: re-seed from Firestore for the new day (usually 0)
            if (SessionManager.isUserLoggedIn()) {
                String userId = SessionManager.getLoggedInUser().getUid();
                usageRepository.getDailyUsageTotal(userId, now)
                        .addOnSuccessListener(total -> {
                            todaysAccumulatedMs = Math.max(0L, total);
                            Log.d(TAG, "☁️ New day preload total: " + todaysAccumulatedMs + " ms");
                        })
                        .addOnFailureListener(e -> Log.w(TAG, "⚠️ New day preload failed", e));
            }
        }
    }

    // ------------------- Helpers -------------------

    private static String dayKey(long timeMs) {
        // Use device timezone; change to specific TZ if you want
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(timeMs);
    }

    private static long startOfDayMillis(long timeMs) {
        Calendar cal = Calendar.getInstance(TimeZone.getDefault());
        cal.setTimeInMillis(timeMs);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private static String formatDuration(long ms) {
        long totalSec = ms / 1000;
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        if (h > 0) return String.format(Locale.getDefault(), "%dh %02dm", h, m);
        if (m > 0) return String.format(Locale.getDefault(), "%dm %02ds", m, s);
        return String.format(Locale.getDefault(), "%ds", s);
    }

}
