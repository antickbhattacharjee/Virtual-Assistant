package com.antick.virtualmanager;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;
import android.text.format.DateFormat;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ManageClassesActivity extends AppCompatActivity {

    private EditText etClassName;
    private Spinner spDay;
    private Button btnPickTime, btnAddClass;
    private ListView lvClasses;

    private int selectedHour = -1;
    private int selectedMinute = -1;

    private List<ClassItem> classList;
    private ArrayAdapter<String> adapter;
    private List<String> displayList;

    private static final String PREFS_NAME = "AssistantPrefs";
    private static final String KEY_CLASSES = "classes_list";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_classes);

        etClassName = findViewById(R.id.etClassName);
        spDay = findViewById(R.id.spDay);
        btnPickTime = findViewById(R.id.btnPickTime);
        btnAddClass = findViewById(R.id.btnAddClass);
        lvClasses = findViewById(R.id.lvClasses);

        setupSpinner();
        loadClasses();

        btnPickTime.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                selectedHour = hourOfDay;
                selectedMinute = minute;
                btnPickTime.setText(String.format("%02d:%02d", hourOfDay, minute));
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
        });

        btnAddClass.setOnClickListener(v -> addClass());

        displayList = new ArrayList<>();
        for (ClassItem item : classList) {
            displayList.add(item.getName() + " - " + item.getDayString() + " " + item.getTimeString());
        }
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        lvClasses.setAdapter(adapter);

        // Add long-click to delete
        lvClasses.setOnItemLongClickListener((parent, view, position, id) -> {
            showDeleteDialog(position);
            return true;
        });
    }

    private void showDeleteDialog(int position) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete Class")
                .setMessage("Do you want to delete this class?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    classList.remove(position);
                    displayList.remove(position);
                    adapter.notifyDataSetChanged();
                    saveClasses();
                    scheduleClassReminders();
                    Toast.makeText(this, "Class deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setupSpinner() {
        String[] days = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, days);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDay.setAdapter(dayAdapter);
    }

    private void addClass() {
        String name = etClassName.getText().toString();
        int dayIndex = spDay.getSelectedItemPosition() + 1; // Calendar.SUNDAY = 1

        if (name.isEmpty() || selectedHour == -1) {
            Toast.makeText(this, "Please enter name and pick time", Toast.LENGTH_SHORT).show();
            return;
        }

        ClassItem newItem = new ClassItem(name, dayIndex, selectedHour, selectedMinute);
        classList.add(newItem);
        saveClasses();

        displayList.add(newItem.getName() + " - " + newItem.getDayString() + " " + newItem.getTimeString());
        adapter.notifyDataSetChanged();

        scheduleClassReminders();
        
        etClassName.setText("");
        btnPickTime.setText("Pick Time");
        selectedHour = -1;
    }

    private void loadClasses() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_CLASSES, null);
        Gson gson = new Gson();
        if (json == null) {
            classList = new ArrayList<>();
        } else {
            Type type = new TypeToken<ArrayList<ClassItem>>() {}.getType();
            classList = gson.fromJson(json, type);
        }
    }

    private void saveClasses() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Gson gson = new Gson();
        String json = gson.toJson(classList);
        prefs.edit().putString(KEY_CLASSES, json).apply();
    }

    private void scheduleClassReminders() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarmManager == null) return;

        long now = System.currentTimeMillis();

        for (int i = 0; i < classList.size(); i++) {
            ClassItem item = classList.get(i);
            
            Intent intent = new Intent(this, ClassReminderReceiver.class);
            intent.putExtra("class_name", item.getName());
            
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this, i + 2000, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.DAY_OF_WEEK, item.getDayOfWeek());
            calendar.set(Calendar.HOUR_OF_DAY, item.getHour());
            calendar.set(Calendar.MINUTE, item.getMinute());
            calendar.set(Calendar.SECOND, 0);
            
            long classTime = calendar.getTimeInMillis();
            
            // Calculate reminder time (1 hour before class)
            calendar.add(Calendar.HOUR_OF_DAY, -1);
            long reminderTime = calendar.getTimeInMillis();

            // SMART LOGIC:
            if (reminderTime <= now) {
                if (classTime > now) {
                    // Class is less than 1 hour away! Remind in 5 seconds.
                    reminderTime = now + 5000;
                } else {
                    // Class already passed this week, schedule for next week.
                    calendar.add(Calendar.WEEK_OF_YEAR, 1);
                    reminderTime = calendar.getTimeInMillis();
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTime, pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTime, pendingIntent);
            }

            // Only show toast for the last added item to avoid spam
            if (i == classList.size() - 1) {
                SimpleDateFormat sdf = new SimpleDateFormat("EEEE HH:mm", Locale.getDefault());
                Toast.makeText(this, "Next Reminder: " + sdf.format(reminderTime), Toast.LENGTH_LONG).show();
            }
        }
    }
}