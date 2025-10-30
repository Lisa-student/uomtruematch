package com.example.datedemo;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;

import androidx.core.content.ContextCompat;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.datedemo.databinding.ActivityMainBinding;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding b;

    private final ActivityResultLauncher<String> reqNotif =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});

    // Live UI refresh when DateScheduler fires
    private final BroadcastReceiver unlockReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { updateUi(); }
    };

    @Override protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter("com.example.datedemo.ACTION_DATE_UNLOCKED");
        // Always specify export flag via AndroidX helper
        ContextCompat.registerReceiver(
                this,
                unlockReceiver,
                f,
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
    }

    @Override protected void onStop() {
        super.onStop();
        try { unregisterReceiver(unlockReceiver); } catch (Exception ignored) {}
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        if (Build.VERSION.SDK_INT >= 33) {
            reqNotif.launch(android.Manifest.permission.POST_NOTIFICATIONS);
        }

        b.btnSchedule.setOnClickListener(v -> {
            if (ensureExactAlarmPermission()) {
                openDateTimePicker();
            }
        });

        b.btnGenerate.setOnClickListener(v -> {
            if (isUnlocked()) startActivity(new Intent(this, GenerateActivity.class));
            else Toast.makeText(this, "Locked until scheduled time.", Toast.LENGTH_SHORT).show();
        });

        b.btnScan.setOnClickListener(v -> {
            if (isUnlocked()) startActivity(new Intent(this, ScanActivity.class));
            else Toast.makeText(this, "Locked until scheduled time.", Toast.LENGTH_SHORT).show();
        });

        updateUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // If last invite is confirmed (status == CONFIRMED), lock and refresh.
        checkAndLockIfConfirmed();
    }

    // ------- Exact alarm permission (Android 12+) -------
    private boolean ensureExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(i);
                Toast.makeText(this, "Allow \"Alarms & reminders\", then schedule again.", Toast.LENGTH_LONG).show();
                return false;
            }
        }
        return true;
    }

    // ------- Scheduling -------
    private void openDateTimePicker() {
        final Calendar now = Calendar.getInstance();
        new DatePickerDialog(
                this,
                (view, y, m, d) -> openTimePicker(y, m, d),
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void openTimePicker(int y, int m, int d) {
        final Calendar now = Calendar.getInstance();
        new TimePickerDialog(
                this,
                (view, hour, minute) -> {
                    Calendar c = Calendar.getInstance();
                    c.set(Calendar.YEAR, y);
                    c.set(Calendar.MONTH, m);
                    c.set(Calendar.DAY_OF_MONTH, d);
                    c.set(Calendar.HOUR_OF_DAY, hour);
                    c.set(Calendar.MINUTE, minute);
                    c.set(Calendar.SECOND, 0);
                    c.set(Calendar.MILLISECOND, 0);

                    long when = c.getTimeInMillis();
                    long nowMs = System.currentTimeMillis();
                    if (when <= nowMs + 15_000) {
                        Toast.makeText(this, "Pick a time at least ~15s in the future.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    DateScheduler.scheduleUnlock(this, when);

                    Toast.makeText(
                            this,
                            "Scheduled for " + java.text.DateFormat.getDateTimeInstance().format(c.getTime()),
                            Toast.LENGTH_LONG
                    ).show();

                    updateUi();
                },
                now.get(Calendar.HOUR_OF_DAY),
                now.get(Calendar.MINUTE),
                true
        ).show();
    }

    // ------- UI state -------
    private void updateUi() {
        boolean unlocked = isUnlocked();
        b.btnGenerate.setEnabled(unlocked);
        b.btnScan.setEnabled(unlocked);
        b.btnGenerate.setAlpha(unlocked ? 1f : 0.4f);
        b.btnScan.setAlpha(unlocked ? 1f : 0.4f);

        long planned = getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                .getLong(DateScheduler.KEY_SCHEDULED_AT, 0L);
        if (planned > 0) {
            String when = java.text.DateFormat.getDateTimeInstance()
                    .format(new java.util.Date(planned));
            b.tvPlanned.setText((unlocked ? "Unlocked — scheduled at " : "Locked until ") + when);
        } else {
            b.tvPlanned.setText(unlocked ? "Unlocked" : "Not scheduled");
        }
    }

    private void checkAndLockIfConfirmed() {
        final String lastId = getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                .getString("last_invite_id", null);

        if (lastId == null || lastId.isEmpty()) {
            updateUi();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("dates")
                .document(lastId)
                .get()
                .addOnSuccessListener(this::handleInviteSnapshot)
                .addOnFailureListener(e -> updateUi());
    }

    private void handleInviteSnapshot(DocumentSnapshot snap) {
        if (snap != null && snap.exists()) {
            String status = snap.getString("status");
            if ("CONFIRMED".equals(status)) {
                getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                        .edit()
                        .putBoolean(DateScheduler.KEY_UNLOCKED, false)
                        .putLong(DateScheduler.KEY_SCHEDULED_AT, 0L)
                        .remove("last_invite_id") // stop re-checking the old invite
                        .apply();
            }
        }
        updateUi();
    }

    private boolean isUnlocked() {
        return getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                .getBoolean(DateScheduler.KEY_UNLOCKED, false);
    }
}
