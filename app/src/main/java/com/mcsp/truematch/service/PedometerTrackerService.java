package com.mcsp.truematch.service;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.data.repository.StepsRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Saves ONLY today's step total.
 *
 * How it works (no Google Fit):
 * - Reads TYPE_STEP_COUNTER (cumulative since boot).
 * - For each calendar day, we remember the first counter we see that day (initialStepsForToday).
 * - Today's steps = carryFromEarlierSegments + (currentCounter - initialStepsForToday).
 * - If the device reboots during the day (counter drops), we add the segment so far into "carry"
 *   and start a new segment without losing today's total.
 *
 * We save today's total every 30s; later saves overwrite earlier ones for the same date.
 */
public class PedometerTrackerService extends BaseTrackerService implements SensorEventListener {

    // ===== Sensors =====
    private SensorManager sensorManager;
    private Sensor stepCounterSensor;

    // ===== Storage / Repo =====
    private StepsRepository stepsRepository;

    // ===== Local persistence (so totals survive service restarts) =====
    private SharedPreferences prefs;
    private static final String PREFS = "pedometer_daily_prefs";
    private static final String KEY_DATE = "date";                 // yyyy-MM-dd for the last day we saw
    private static final String KEY_INITIAL = "initial_today";     // float: first TYPE_STEP_COUNTER seen that day
    private static final String KEY_CARRY = "carry_today";         // long: sum of prior segments (e.g., after reboot)

    // ===== In-memory state =====
    private float lastCounter = -1f;   // last TYPE_STEP_COUNTER observed
    private long cachedTodaySteps = 0; // most recent computed total for today
    private int updateCount = 0;

    // ===== Config for BaseTrackerService =====
    @Override protected String getServiceName() { return "Pedometer Tracker"; }
    @Override protected int getNotificationId() { return 1004; }
    @Override protected long getIntervalMillis() { return 30_000; } // 30s
    @Override protected String getNotificationContent() { return "Tracking today's steps"; }

    @Override
    public void onCreate() {
        stepsRepository = new StepsRepository(new FirestoreDataSource());
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        }

        registerStepSensor();
        super.onCreate(); // starts foreground + periodic performTask()
    }

    private void registerStepSensor() {
        if (!hasActivityPermission()) {
            Log.w("PedometerService", "⚠️ ACTIVITY_RECOGNITION permission missing; cannot register sensor");
            return;
        }
        if (sensorManager == null || stepCounterSensor == null) {
            Log.e("PedometerService", "❌ TYPE_STEP_COUNTER not available on this device");
            return;
        }
        boolean ok = sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_NORMAL);
        Log.d("PedometerService", "TYPE_STEP_COUNTER registered: " + ok);
    }

    private boolean hasActivityPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    // ===== Timer tick =====
    @Override
    protected void performTask() {
        updateCount++;

        long today = cachedTodaySteps; // what we've computed from the latest sensor event
        saveTodaySteps(today);
        updateNotification("Steps synced #" + updateCount + " • " + today + " today");
    }

    private void saveTodaySteps(long stepsForToday) {
        if (!SessionManager.isUserLoggedIn()) {
            Log.d("PedometerService", "⚠️ User not logged in - skipping step save");
            return;
        }
        String userId = SessionManager.getLoggedInUser().getUid();
        long timestamp = System.currentTimeMillis();

        // Your repository should upsert by (userId + date). Later calls overwrite earlier ones.
        stepsRepository.saveDailySteps(userId, stepsForToday, timestamp)
                .addOnSuccessListener(v -> Log.d("PedometerService", "👟 Saved today's steps: " + stepsForToday))
                .addOnFailureListener(e -> Log.e("PedometerService", "❌ Failed to save steps: " + e.getMessage(), e));
    }

    // ===== Sensor callback =====
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!hasActivityPermission()) return;
        if (event.sensor.getType() != Sensor.TYPE_STEP_COUNTER) return;

        float counter = event.values[0]; // cumulative since boot

        // 1) If this is our first reading in this process, ensure today's setup exists.
        if (lastCounter < 0f) {
            ensureTodaySetup(counter);
            lastCounter = counter;
        }

        // 2) Detect day change. If the date changed, start a fresh day (no carry).
        maybeRollToNewDay(counter);

        // 3) Detect reboot/reset (counter dropped vs last reading). Preserve progress for today.
        if (counter < lastCounter) {
            long carry = prefs.getLong(KEY_CARRY, 0L);
            float initial = prefs.getFloat(KEY_INITIAL, counter);
            long finishedSegment = Math.max(0, Math.round(lastCounter - initial));
            carry += finishedSegment;

            prefs.edit()
                    .putLong(KEY_CARRY, carry)
                    .putFloat(KEY_INITIAL, counter) // start a new segment from this reading
                    .apply();

            Log.d("PedometerService", "🔄 Reboot/reset detected. carry=" + carry + " newInitial=" + counter);
        }

        // 4) Compute today's total = carry + (counter - initial)
        float initial = prefs.getFloat(KEY_INITIAL, counter);
        long carry = prefs.getLong(KEY_CARRY, 0L);
        long segment = Math.max(0, Math.round(counter - initial));
        cachedTodaySteps = Math.max(0, carry + segment);

        lastCounter = counter;
        // (Optional) Log for debugging:
        // Log.d("PedometerService", "today=" + cachedTodaySteps + " carry=" + carry + " seg=" + segment);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }

    @Override
    public void onDestroy() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
        super.onDestroy();
    }

    // ===== Helpers =====

    private String todayKey() {
        // Uses device local time (e.g., Australia/Melbourne on your device)
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private void ensureTodaySetup(float firstCounter) {
        String today = todayKey();
        String storedDay = prefs.getString(KEY_DATE, null);
        if (!today.equals(storedDay)) {
            prefs.edit()
                    .putString(KEY_DATE, today)
                    .putFloat(KEY_INITIAL, firstCounter)
                    .putLong(KEY_CARRY, 0L)
                    .apply();
            // Log.d("PedometerService", "📅 New day init → initial=" + firstCounter + ", carry=0");
        }
    }

    private void maybeRollToNewDay(float currentCounter) {
        String today = todayKey();
        String storedDay = prefs.getString(KEY_DATE, null);
        if (!today.equals(storedDay)) {
            prefs.edit()
                    .putString(KEY_DATE, today)
                    .putFloat(KEY_INITIAL, currentCounter)
                    .putLong(KEY_CARRY, 0L)
                    .apply();
            cachedTodaySteps = 0L;
            Log.d("PedometerService", "📆 Day changed → reset for " + today);
        }
    }
}
