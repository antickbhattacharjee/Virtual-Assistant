package com.antick.virtualmanager;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import androidx.core.app.NotificationCompat;

import java.util.Locale;

public class ReminderReceiver extends BroadcastReceiver {

    private static final long INTERVAL = 60000; // 1 minute
    private static TextToSpeech tts;

    @Override
    public void onReceive(Context context, Intent intent) {

        // Check if active
        SharedPreferences prefs = context.getSharedPreferences("AssistantPrefs", Context.MODE_PRIVATE);
        boolean isActive = prefs.getBoolean("is_active", false);
        int intervalMinutes = prefs.getInt("water_interval", 60);

        if (isActive) {
            showNotification(context);
            speak(context, "Please drink some water");
        }

        // Schedule next reminder
        scheduleNext(context, intervalMinutes * 60000L);
    }

    private void showNotification(Context context) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "WATER_REMINDER_CH")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Water Reminder")
                .setContentText("It's time to drink water!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(1, builder.build());
        }
    }

    private void speak(Context context, String text) {
        if (tts == null) {
            tts = new TextToSpeech(context.getApplicationContext(), status -> {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setLanguage(Locale.US);
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "water_reminder");
                }
            });
        } else {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "water_reminder");
        }
    }

    private void scheduleNext(Context context, long intervalMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent newIntent = new Intent(context, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, 0, newIntent, PendingIntent.FLAG_IMMUTABLE
        );

        long nextTime = System.currentTimeMillis() + intervalMillis;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime, pendingIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime, pendingIntent);
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime, pendingIntent);
        }
    }
}