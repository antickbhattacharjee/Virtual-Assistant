package com.antick.virtualmanager;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.core.app.NotificationCompat;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class DailyTaskReceiver extends BroadcastReceiver {
    private static final String PREFS_NAME = "AssistantPrefs";
    private static final String KEY_TASKS = "tasks_list";

    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean isActive = prefs.getBoolean("is_active", false);

        if (!isActive) return;

        String json = prefs.getString(KEY_TASKS, null);
        List<TaskItem> taskList;
        if (json == null) {
            taskList = new ArrayList<>();
        } else {
            Type type = new TypeToken<ArrayList<TaskItem>>() {}.getType();
            taskList = new Gson().fromJson(json, type);
        }

        if (taskList.isEmpty()) return;

        StringBuilder sb = new StringBuilder();
        for (TaskItem task : taskList) {
            sb.append("• ").append(task.getTitle())
              .append(" (").append(task.getProgress()).append("%)")
              .append(" - Due: ").append(task.getDueDate()).append("\n");
        }

        showNotification(context, sb.toString().trim());
    }

    private void showNotification(Context context, String taskSummary) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        
        Intent intent = new Intent(context, ManageTasksActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "TASK_REMINDER_CH")
                .setSmallIcon(android.R.drawable.ic_menu_agenda)
                .setContentTitle("Your Daily Tasks")
                .setContentText("Tap to see all tasks")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(taskSummary))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        manager.notify(3001, builder.build());
    }
}