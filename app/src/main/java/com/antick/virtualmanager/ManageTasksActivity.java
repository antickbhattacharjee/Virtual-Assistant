package com.antick.virtualmanager;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class ManageTasksActivity extends AppCompatActivity {

    private EditText etTaskTitle, etProgress;
    private Button btnPickDueDate, btnAddTask;
    private ListView lvTasks;

    private String selectedDate = "";
    private List<TaskItem> taskList;
    private ArrayAdapter<TaskItem> adapter;

    private static final String PREFS_NAME = "AssistantPrefs";
    private static final String KEY_TASKS = "tasks_list";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_tasks);

        etTaskTitle = findViewById(R.id.etTaskTitle);
        etProgress = findViewById(R.id.etProgress);
        btnPickDueDate = findViewById(R.id.btnPickDueDate);
        btnAddTask = findViewById(R.id.btnAddTask);
        lvTasks = findViewById(R.id.lvTasks);

        loadTasks();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, taskList);
        lvTasks.setAdapter(adapter);

        btnPickDueDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                selectedDate = dayOfMonth + "/" + (month + 1) + "/" + year;
                btnPickDueDate.setText(selectedDate);
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        btnAddTask.setOnClickListener(v -> addTask());

        lvTasks.setOnItemLongClickListener((parent, view, position, id) -> {
            taskList.remove(position);
            adapter.notifyDataSetChanged();
            saveTasks();
            return true;
        });

        scheduleDailyNotification();
    }

    private void addTask() {
        String title = etTaskTitle.getText().toString();
        String progressStr = etProgress.getText().toString();

        if (title.isEmpty() || progressStr.isEmpty() || selectedDate.isEmpty()) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        int progress = Integer.parseInt(progressStr);
        TaskItem newTask = new TaskItem(title, progress, selectedDate);
        taskList.add(newTask);
        adapter.notifyDataSetChanged();
        saveTasks();

        etTaskTitle.setText("");
        etProgress.setText("");
        btnPickDueDate.setText("Pick Due Date");
        selectedDate = "";
    }

    private void loadTasks() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_TASKS, null);
        if (json == null) {
            taskList = new ArrayList<>();
        } else {
            Type type = new TypeToken<ArrayList<TaskItem>>() {}.getType();
            taskList = new Gson().fromJson(json, type);
        }
    }

    private void saveTasks() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = new Gson().toJson(taskList);
        prefs.edit().putString(KEY_TASKS, json).apply();
    }

    private void scheduleDailyNotification() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, DailyTaskReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 3000, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 9);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }
    }
}