package com.antick.virtualmanager;

public class ClassItem {
    private String name;
    private int dayOfWeek; // Calendar.MONDAY, etc.
    private int hour; // 0-23
    private int minute; // 0-59

    public ClassItem(String name, int dayOfWeek, int hour, int minute) {
        this.name = name;
        this.dayOfWeek = dayOfWeek;
        this.hour = hour;
        this.minute = minute;
    }

    public String getName() { return name; }
    public int getDayOfWeek() { return dayOfWeek; }
    public int getHour() { return hour; }
    public int getMinute() { return minute; }

    public String getTimeString() {
        return String.format("%02d:%02d", hour, minute);
    }

    public String getDayString() {
        switch (dayOfWeek) {
            case 1: return "Sunday";
            case 2: return "Monday";
            case 3: return "Tuesday";
            case 4: return "Wednesday";
            case 5: return "Thursday";
            case 6: return "Friday";
            case 7: return "Saturday";
            default: return "Unknown";
        }
    }
}