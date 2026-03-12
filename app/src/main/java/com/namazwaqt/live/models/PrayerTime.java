package com.namazwaqt.live.models;

import com.google.firebase.firestore.PropertyName;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * PrayerTime model class representing the prayer schedule for a mosque.
 * 
 * This can be used standalone or as part of the Mosque.prayerTimes map.
 * Stores all 5 daily prayers plus sunrise and Jumu'ah times.
 */
public class PrayerTime implements Serializable {

    /** Fajr prayer time (e.g., "05:10") */
    @PropertyName("fajr")
    private String fajr;

    /** Sunrise time (e.g., "06:25") */
    @PropertyName("sunrise")
    private String sunrise;

    /** Dhuhr prayer time (e.g., "12:15") */
    @PropertyName("dhuhr")
    private String dhuhr;

    /** Asr prayer time (e.g., "15:45") */
    @PropertyName("asr")
    private String asr;

    /** Maghrib prayer time (e.g., "18:20") */
    @PropertyName("maghrib")
    private String maghrib;

    /** Isha prayer time (e.g., "19:45") */
    @PropertyName("isha")
    private String isha;

    /** Jumu'ah (Friday) prayer time (e.g., "13:00") */
    @PropertyName("jumuah")
    private String jumuah;

    // ==================== Constructors ====================

    /** Required empty constructor for Firestore deserialization */
    public PrayerTime() {
    }

    /**
     * Full constructor with all prayer times.
     */
    public PrayerTime(String fajr, String sunrise, String dhuhr,
            String asr, String maghrib, String isha, String jumuah) {
        this.fajr = fajr;
        this.sunrise = sunrise;
        this.dhuhr = dhuhr;
        this.asr = asr;
        this.maghrib = maghrib;
        this.isha = isha;
        this.jumuah = jumuah;
    }

    // ==================== Getters and Setters ====================

    @PropertyName("fajr")
    public String getFajr() {
        return fajr;
    }

    @PropertyName("fajr")
    public void setFajr(String fajr) {
        this.fajr = fajr;
    }

    @PropertyName("sunrise")
    public String getSunrise() {
        return sunrise;
    }

    @PropertyName("sunrise")
    public void setSunrise(String sunrise) {
        this.sunrise = sunrise;
    }

    @PropertyName("dhuhr")
    public String getDhuhr() {
        return dhuhr;
    }

    @PropertyName("dhuhr")
    public void setDhuhr(String dhuhr) {
        this.dhuhr = dhuhr;
    }

    @PropertyName("asr")
    public String getAsr() {
        return asr;
    }

    @PropertyName("asr")
    public void setAsr(String asr) {
        this.asr = asr;
    }

    @PropertyName("maghrib")
    public String getMaghrib() {
        return maghrib;
    }

    @PropertyName("maghrib")
    public void setMaghrib(String maghrib) {
        this.maghrib = maghrib;
    }

    @PropertyName("isha")
    public String getIsha() {
        return isha;
    }

    @PropertyName("isha")
    public void setIsha(String isha) {
        this.isha = isha;
    }

    @PropertyName("jumuah")
    public String getJumuah() {
        return jumuah;
    }

    @PropertyName("jumuah")
    public void setJumuah(String jumuah) {
        this.jumuah = jumuah;
    }

    // ==================== Helper Methods ====================

    /**
     * Gets a prayer time by its name.
     * 
     * @param prayerName One of: fajr, sunrise, dhuhr, asr, maghrib, isha, jumuah
     * @return The time string or null
     */
    public String getTimeByName(String prayerName) {
        if (prayerName == null)
            return null;
        switch (prayerName.toLowerCase()) {
            case "fajr":
                return fajr;
            case "sunrise":
                return sunrise;
            case "dhuhr":
                return dhuhr;
            case "asr":
                return asr;
            case "maghrib":
                return maghrib;
            case "isha":
                return isha;
            case "jumuah":
                return jumuah;
            default:
                return null;
        }
    }

    /**
     * Sets a prayer time by its name.
     * 
     * @param prayerName The prayer name
     * @param time       The time string (e.g., "05:10")
     */
    public void setTimeByName(String prayerName, String time) {
        if (prayerName == null)
            return;
        switch (prayerName.toLowerCase()) {
            case "fajr":
                this.fajr = time;
                break;
            case "sunrise":
                this.sunrise = time;
                break;
            case "dhuhr":
                this.dhuhr = time;
                break;
            case "asr":
                this.asr = time;
                break;
            case "maghrib":
                this.maghrib = time;
                break;
            case "isha":
                this.isha = time;
                break;
            case "jumuah":
                this.jumuah = time;
                break;
        }
    }

    /**
     * Returns an array of prayer names in chronological order.
     * 
     * @return Array of prayer name strings
     */
    public static String[] getPrayerNames() {
        return new String[] { "fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha" };
    }

    /**
     * Returns an array of display names (capitalized) in chronological order.
     * 
     * @return Array of display name strings
     */
    public static String[] getDisplayNames() {
        return new String[] { "Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha" };
    }

    /**
     * Returns an array of Arabic names in chronological order.
     * 
     * @return Array of Arabic name strings
     */
    public static String[] getArabicNames() {
        return new String[] { "الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء" };
    }

    /**
     * Converts this PrayerTime to a map (for Firestore storage).
     * 
     * @return Map representation
     */
    public Map<String, String> toMap() {
        Map<String, String> map = new HashMap<>();
        map.put("fajr", fajr);
        map.put("sunrise", sunrise);
        map.put("dhuhr", dhuhr);
        map.put("asr", asr);
        map.put("maghrib", maghrib);
        map.put("isha", isha);
        map.put("jumuah", jumuah);
        return map;
    }

    /**
     * Creates a PrayerTime from a map (for Firestore deserialization).
     * 
     * @param map Map with prayer time strings
     * @return PrayerTime instance
     */
    public static PrayerTime fromMap(Map<String, String> map) {
        if (map == null)
            return new PrayerTime();
        PrayerTime pt = new PrayerTime();
        pt.setFajr(map.get("fajr"));
        pt.setSunrise(map.get("sunrise"));
        pt.setDhuhr(map.get("dhuhr"));
        pt.setAsr(map.get("asr"));
        pt.setMaghrib(map.get("maghrib"));
        pt.setIsha(map.get("isha"));
        pt.setJumuah(map.get("jumuah"));
        return pt;
    }
}
