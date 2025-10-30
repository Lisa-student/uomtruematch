package com.example.datedemo;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class DateScheduler {

    public static final String SP = "date_prefs";
    public static final String KEY_UNLOCKED = "unlocked";
    public static final String KEY_SCHEDULED_AT = "scheduled_at"; // millis

    private static final String CHANNEL_ID = "date_unlock_channel";
    private static final int REQ_CODE = 1001;

    /** Build the PI consistently so cancel() can find the same one */
    private static PendingIntent buildPI(Context ctx) {
        Intent intent = new Intent(ctx, DateUnlockReceiver.class).setPackage(ctx.getPackageName());
        return PendingIntent.getBroadcast(
                ctx, REQ_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    /** Cancel any existing unlock alarm (safe if none exist) */
    public static void cancelUnlock(Context ctx) {
        PendingIntent pi = buildPI(ctx);
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pi);
    }

    /** Schedule an exact alarm (RTC_WAKEUP) at millis; cancels previous first */
    public static void scheduleUnlock(Context ctx, long triggerAtMillis) {
        ctx.getSharedPreferences(SP, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_UNLOCKED, false)
                .putLong(KEY_SCHEDULED_AT, triggerAtMillis)
                .apply();

        PendingIntent pi = buildPI(ctx);
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        // cancel any previous
        am.cancel(pi);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            }
        } catch (SecurityException se) {
            // Fallback: setAlarmClock (always allowed, but shows alarm indicator)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AlarmManager.AlarmClockInfo info =
                        new AlarmManager.AlarmClockInfo(triggerAtMillis, pi);
                am.setAlarmClock(info, pi);
            } else {
                // Last resort: inexact
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            }
            android.widget.Toast.makeText(ctx,
                    "Exact alarm not allowed; using fallback. Unlock may be a bit off.",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }


    /** BroadcastReceiver that runs at unlock time */
    public static class DateUnlockReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            // 1) Mark unlocked (do NOT clear scheduled_at; we want to show when it was planned)
            context.getSharedPreferences(SP, Context.MODE_PRIVATE)
                    .edit().putBoolean(KEY_UNLOCKED, true).apply();
//            context.sendBroadcast(new Intent("com.example.datedemo.ACTION_DATE_UNLOCKED"));
            // after setting KEY_UNLOCKED = true
            context.sendBroadcast(
                    new Intent("com.example.datedemo.ACTION_DATE_UNLOCKED")
                            .setPackage(context.getPackageName())   // keep it in-app
            );

            // 2) Post a notification if allowed; otherwise show a Toast
            createChannelIfNeeded(context);

            boolean canPost = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                canPost = ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED;
            }
            canPost = canPost && NotificationManagerCompat.from(context).areNotificationsEnabled();

            if (canPost) {
                try {
                    NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_ID)
                            .setContentTitle("Date session unlocked")
                            .setContentText("You can now Generate or Scan the date QR code.")
                            .setSmallIcon(android.R.drawable.ic_dialog_info)
                            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                            .setAutoCancel(true);
                    NotificationManagerCompat.from(context).notify(1, b.build());
                } catch (SecurityException ignored) {
                    Toast.makeText(context, "Date unlocked (notifications disabled)", Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(context, "Date unlocked", Toast.LENGTH_LONG).show();
            }
        }

        private void createChannelIfNeeded(Context ctx) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID, "Date Unlock", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription("Notifies when QR access is unlocked");
                NotificationManager nm = ctx.getSystemService(NotificationManager.class);
                if (nm != null) nm.createNotificationChannel(ch);
            }
        }
    }
}
