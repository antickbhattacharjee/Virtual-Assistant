package com.antick.virtualmanager;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import android.annotation.SuppressLint;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    Button btnActivate, btnDeactivate, btnWater, btnManageClasses, btnManageTasks;
    EditText etInterval;
    TextToSpeech tts;

    public static boolean isAssistantActive = false;
    private static final String PREFS_NAME = "AssistantPrefs";
    private static final String KEY_ACTIVE = "is_active";
    private static final String KEY_INTERVAL = "water_interval";
    private static final int AGENT_NOTIFICATION_ID = 1001;

    private static final long DEFAULT_INTERVAL = 60000; // 1 minute default

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Load state
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isAssistantActive = prefs.getBoolean(KEY_ACTIVE, false);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        btnActivate = findViewById(R.id.btnActivate);
        btnDeactivate = findViewById(R.id.btnDeactivate);
        btnWater = findViewById(R.id.btnWater);
        btnManageClasses = findViewById(R.id.btnManageClasses);
        btnManageTasks = findViewById(R.id.btnManageTasks);
        etInterval = findViewById(R.id.etInterval);

        // Load saved interval
        int savedInterval = prefs.getInt(KEY_INTERVAL, 60);
        etInterval.setText(String.valueOf(savedInterval));

        updateButtons();
        updateAgentNotification();

        btnActivate.setOnClickListener(v -> {
            setAssistantState(true);
            Toast.makeText(this, "Assistant Activated", Toast.LENGTH_SHORT).show();
        });

        btnDeactivate.setOnClickListener(v -> {
            setAssistantState(false);
            Toast.makeText(this, "Assistant Deactivated", Toast.LENGTH_SHORT).show();
        });

        btnWater.setOnClickListener(v -> startWaterReminder());

        btnManageClasses.setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageClassesActivity.class);
            startActivity(intent);
        });

        btnManageTasks.setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageTasksActivity.class);
            startActivity(intent);
        });

        // Initialize TTS
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) tts.setLanguage(Locale.US);
        });

        createNotificationChannel();
    }

    private void setAssistantState(boolean active) {
        isAssistantActive = active;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ACTIVE, active)
                .apply();
        updateButtons();
        updateAgentNotification();
    }

    private void updateAgentNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (isAssistantActive) {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "AGENT_STATUS_CH")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Virtual Manager Active")
                    .setContentText("Your assistant is running.")
                    .setOngoing(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW);

            manager.notify(AGENT_NOTIFICATION_ID, builder.build());
        } else {
            manager.cancel(AGENT_NOTIFICATION_ID);
        }
    }

    private void updateButtons() {
        btnActivate.setEnabled(!isAssistantActive);
        btnDeactivate.setEnabled(isAssistantActive);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) return;

            // Water Reminder Channel
            NotificationChannel waterChannel = new NotificationChannel(
                    "WATER_REMINDER_CH",
                    "Water Reminder",
                    NotificationManager.IMPORTANCE_HIGH
            );
            waterChannel.setDescription("Channel for water intake reminders");
            manager.createNotificationChannel(waterChannel);

            // Agent Status Channel
            NotificationChannel statusChannel = new NotificationChannel(
                    "AGENT_STATUS_CH",
                    "Agent Status",
                    NotificationManager.IMPORTANCE_LOW
            );
            statusChannel.setDescription("Shows if the assistant is active");
            manager.createNotificationChannel(statusChannel);

            // Task Reminder Channel
            NotificationChannel taskChannel = new NotificationChannel(
                    "TASK_REMINDER_CH",
                    "Daily Tasks",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            taskChannel.setDescription("Channel for daily task list");
            manager.createNotificationChannel(taskChannel);
        }
    }

    // ⏰ Start Water Reminder manually (or first time)
    private void startWaterReminder() {
        String intervalStr = etInterval.getText().toString();
        int intervalMinutes = 60;
        try {
            intervalMinutes = Integer.parseInt(intervalStr);
            if (intervalMinutes <= 0) intervalMinutes = 1;
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid interval, using 60 mins", Toast.LENGTH_SHORT).show();
        }

        // Save interval
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(KEY_INTERVAL, intervalMinutes)
                .apply();

        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarmManager == null) {
            Toast.makeText(this, "Alarm service not available", Toast.LENGTH_SHORT).show();
            return;
        }

        // Android 12+ exact alarm check
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Please allow exact alarm permission", Toast.LENGTH_LONG).show();
            return;
        }

        scheduleNextReminder(alarmManager, intervalMinutes * 60000L);
    }

    // 🔁 Schedule next reminder
    private void scheduleNextReminder(AlarmManager alarmManager, long intervalMillis) {
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        );

        long triggerTime = System.currentTimeMillis() + intervalMillis;

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );
            } else {
                // fallback to inexact
                alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );
            }
            Toast.makeText(this, "Water reminder scheduled (" + (intervalMillis / 60000) + " min)", Toast.LENGTH_SHORT).show();
        } catch (SecurityException e) {
            Toast.makeText(this, "Exact alarm permission denied", Toast.LENGTH_LONG).show();
            alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }
}