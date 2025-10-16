package com.mcsp.truematch.service;

import android.Manifest;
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

public class PedometerTrackerService extends BaseTrackerService implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private Sensor stepDetectorSensor;

    private StepsRepository stepsRepository;
    private int updateCount = 0;

    private float lastTotalSinceBoot = -1f;  // baseline reading from TYPE_STEP_COUNTER
    private long sessionSteps = 0L;          // steps since this service started

    @Override
    protected String getServiceName() {
        return "Pedometer Tracker";
    }

    @Override
    protected int getNotificationId() {
        return 1004; // unique ID for notification
    }

    @Override
    protected long getIntervalMillis() {
        return 30_000; // update every 30 seconds
    }

    @Override
    protected String getNotificationContent() {
        return "Tracking your daily steps";
    }

    @Override
    public void onCreate() {
        stepsRepository = new StepsRepository(new FirestoreDataSource());
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        if (sensorManager != null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        }

        registerStepSensors();
        super.onCreate(); // starts foreground + periodic tracking
    }

    private void registerStepSensors() {
        if (!hasActivityPermission()) {
            Log.w("PedometerService", "⚠️ ACTIVITY_RECOGNITION permission missing; cannot register sensors");
            return;
        }

        if (sensorManager == null) return;

        boolean registered = false;

        if (stepCounterSensor != null) {
            registered = sensorManager.registerListener(
                    this,
                    stepCounterSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
            Log.d("PedometerService", "TYPE_STEP_COUNTER registered: " + registered);
        }

        if (!registered && stepDetectorSensor != null) {
            registered = sensorManager.registerListener(
                    this,
                    stepDetectorSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
            Log.d("PedometerService", "TYPE_STEP_DETECTOR fallback registered: " + registered);
        }

        if (!registered) {
            Log.e("PedometerService", "❌ No step sensor available on this device");
        }
    }

    private boolean hasActivityPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    @Override
    protected void performTask() {
        updateCount++;
        renewWakeLock();

        saveSteps(sessionSteps);
        updateNotification("Steps synced #" + updateCount + " • " + sessionSteps + " total today");
    }

    private void saveSteps(long totalSteps) {
        if (!SessionManager.isUserLoggedIn()) {
            Log.d("PedometerService", "⚠️ User not logged in - skipping step save");
            return;
        }

        String userId = SessionManager.getLoggedInUser().getUid();
        long timestamp = System.currentTimeMillis();

        stepsRepository.saveDailySteps(userId, totalSteps, timestamp)
                .addOnSuccessListener(v ->
                        Log.d("PedometerService", "👟 Saved total daily steps: " + totalSteps))
                .addOnFailureListener(e ->
                        Log.e("PedometerService", "❌ Failed to save steps: " + e.getMessage(), e));
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!hasActivityPermission()) return;

        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            float currentTotalSinceBoot = event.values[0];

            if (lastTotalSinceBoot < 0f) {
                lastTotalSinceBoot = currentTotalSinceBoot;
                Log.d("PedometerService", "📏 Baseline set: " + lastTotalSinceBoot);
                return;
            }

            long delta = Math.max(0, Math.round(currentTotalSinceBoot - lastTotalSinceBoot));
            if (delta > 0) {
                sessionSteps += delta;
                lastTotalSinceBoot = currentTotalSinceBoot;
                Log.d("PedometerService", "👟 +" + delta + " steps (total: " + sessionSteps + ")");
            }
        } else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            sessionSteps += 1;
            Log.d("PedometerService", "👟 +1 step (detector) (total: " + sessionSteps + ")");
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }

    @Override
    public void onDestroy() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        super.onDestroy();
    }
}
