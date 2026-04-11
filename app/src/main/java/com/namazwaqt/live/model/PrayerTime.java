package com.namazwaqt.live.model;

public class PrayerTime {
    private String name;
    private String time;
    private boolean isNext;
    private long timeInMillis;
    private String jamaatTime;
    private boolean isManual;

    public PrayerTime() {}

    public PrayerTime(String name, String time, long timeInMillis, boolean isNext) {
        this.name = name;
        this.time = time;
        this.timeInMillis = timeInMillis;
        this.isNext = isNext;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public boolean isNext() { return isNext; }
    public void setNext(boolean next) { isNext = next; }

    public long getTimeInMillis() { return timeInMillis; }
    public void setTimeInMillis(long timeInMillis) { this.timeInMillis = timeInMillis; }

    public String getJamaatTime() { return jamaatTime; }
    public void setJamaatTime(String jamaatTime) { this.jamaatTime = jamaatTime; }

    public boolean isManual() { return isManual; }
    public void setManual(boolean manual) { isManual = manual; }
}
