package com.namazwaqt.live.services;

import android.location.Location;

import com.batoulapps.adhan.CalculationMethod;
import com.batoulapps.adhan.CalculationParameters;
import com.batoulapps.adhan.Coordinates;
import com.batoulapps.adhan.Madhab;
import com.batoulapps.adhan.Prayer;
import com.batoulapps.adhan.PrayerTimes;
import com.batoulapps.adhan.data.DateComponents;

import com.namazwaqt.live.models.PrayerTime;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * PrayerCalculationService — Calculates prayer times using the Adhan-Java
 * library.
 * 
 * Supports multiple calculation methods (Karachi, MWL, ISNA, Egyptian, etc.)
 * and both Hanafi and Shafi madhabs for Asr calculation.
 * 
 * Usage:
 * PrayerCalculationService service = new PrayerCalculationService();
 * service.setCalculationMethod("KARACHI");
 * service.setMadhab("HANAFI");
 * service.calculateForLocation(latitude, longitude);
 * String nextPrayer = service.getNextPrayerName();
 * String nextTime = service.getNextPrayerTime();
 */
public class PrayerCalculationService {

    private static final String TAG = "PrayerCalcService";

    // Default settings
    private String calculationMethodName = "KARACHI";
    private String madhabName = "HANAFI";

    // Calculated prayer times (from Adhan library)
    private PrayerTimes adhanPrayerTimes;

    // Current coordinates
    private double currentLatitude;
    private double currentLongitude;

    // Time formatter
    private final SimpleDateFormat timeFormat12h;
    private final SimpleDateFormat timeFormat24h;

    // ==================== Constructor ====================

    public PrayerCalculationService() {
        timeFormat12h = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
        timeFormat24h = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
    }

    // ==================== Configuration ====================

    /**
     * Sets the prayer calculation method.
     * 
     * @param method One of: "KARACHI", "MUSLIM_WORLD_LEAGUE", "ISNA", "EGYPTIAN",
     *               "MOON_SIGHTING_COMMITTEE", "DUBAI", "MAKKAH"
     */
    public void setCalculationMethod(String method) {
        this.calculationMethodName = method != null ? method.toUpperCase() : "KARACHI";
    }

    /**
     * Sets the madhab for Asr time calculation.
     * 
     * @param madhab Either "HANAFI" or "SHAFI"
     */
    public void setMadhab(String madhab) {
        this.madhabName = madhab != null ? madhab.toUpperCase() : "HANAFI";
    }

    /**
     * Gets the CalculationParameters from a method name string.
     * 
     * @return CalculationParameters configured with the selected method and madhab
     */
    private CalculationParameters getCalculationParameters() {
        CalculationParameters params;

        switch (calculationMethodName) {
            case "MUSLIM_WORLD_LEAGUE":
                params = CalculationMethod.MUSLIM_WORLD_LEAGUE.getParameters();
                break;
            case "ISNA":
            case "NORTH_AMERICA":
                params = CalculationMethod.NORTH_AMERICA.getParameters();
                break;
            case "EGYPTIAN":
                params = CalculationMethod.EGYPTIAN.getParameters();
                break;
            case "MOON_SIGHTING_COMMITTEE":
                params = CalculationMethod.MOON_SIGHTING_COMMITTEE.getParameters();
                break;
            case "DUBAI":
                params = CalculationMethod.DUBAI.getParameters();
                break;
            case "MAKKAH":
            case "UMM_AL_QURA":
                params = CalculationMethod.UMM_AL_QURA.getParameters();
                break;
            case "SINGAPORE":
                params = CalculationMethod.SINGAPORE.getParameters();
                break;
            case "KUWAIT":
                params = CalculationMethod.KUWAIT.getParameters();
                break;
            case "QATAR":
                params = CalculationMethod.QATAR.getParameters();
                break;
            case "KARACHI":
            default:
                params = CalculationMethod.KARACHI.getParameters();
                break;
        }

        // Set madhab for Asr calculation
        if ("SHAFI".equals(madhabName)) {
            params.madhab = Madhab.SHAFI;
        } else {
            params.madhab = Madhab.HANAFI;
        }

        return params;
    }

    // ==================== Calculation ====================

    /**
     * Calculates prayer times for the given location and today's date.
     * 
     * @param latitude  GPS latitude
     * @param longitude GPS longitude
     */
    public void calculateForLocation(double latitude, double longitude) {
        this.currentLatitude = latitude;
        this.currentLongitude = longitude;

        Coordinates coordinates = new Coordinates(latitude, longitude);
        DateComponents dateComponents = DateComponents.from(new Date());
        CalculationParameters params = getCalculationParameters();

        this.adhanPrayerTimes = new PrayerTimes(coordinates, dateComponents, params);
    }

    /**
     * Calculates prayer times for a specific location using a Location object.
     * 
     * @param location Android Location object
     */
    public void calculateForLocation(Location location) {
        if (location != null) {
            calculateForLocation(location.getLatitude(), location.getLongitude());
        }
    }

    /**
     * Calculates prayer times for a specific date and location.
     * 
     * @param latitude  GPS latitude
     * @param longitude GPS longitude
     * @param date      The date to calculate for
     */
    public void calculateForDate(double latitude, double longitude, Date date) {
        this.currentLatitude = latitude;
        this.currentLongitude = longitude;

        Coordinates coordinates = new Coordinates(latitude, longitude);
        DateComponents dateComponents = DateComponents.from(date);
        CalculationParameters params = getCalculationParameters();

        this.adhanPrayerTimes = new PrayerTimes(coordinates, dateComponents, params);
    }

    // ==================== Getting Prayer Times ====================

    /**
     * Returns the calculated prayer times as a PrayerTime model object.
     * 
     * @return PrayerTime with all formatted time strings
     */
    public PrayerTime getPrayerTimeModel() {
        if (adhanPrayerTimes == null)
            return new PrayerTime();

        return new PrayerTime(
                formatTime(adhanPrayerTimes.fajr),
                formatTime(adhanPrayerTimes.sunrise),
                formatTime(adhanPrayerTimes.dhuhr),
                formatTime(adhanPrayerTimes.asr),
                formatTime(adhanPrayerTimes.maghrib),
                formatTime(adhanPrayerTimes.isha),
                null // Jumuah is mosque-specific, set by admin
        );
    }

    /**
     * Returns the Fajr time as a formatted string.
     */
    public String getFajrTime() {
        return adhanPrayerTimes != null ? formatTime(adhanPrayerTimes.fajr) : "--:--";
    }

    /**
     * Returns the Sunrise time as a formatted string.
     */
    public String getSunriseTime() {
        return adhanPrayerTimes != null ? formatTime(adhanPrayerTimes.sunrise) : "--:--";
    }

    /**
     * Returns the Dhuhr time as a formatted string.
     */
    public String getDhuhrTime() {
        return adhanPrayerTimes != null ? formatTime(adhanPrayerTimes.dhuhr) : "--:--";
    }

    /**
     * Returns the Asr time as a formatted string.
     */
    public String getAsrTime() {
        return adhanPrayerTimes != null ? formatTime(adhanPrayerTimes.asr) : "--:--";
    }

    /**
     * Returns the Maghrib time as a formatted string.
     */
    public String getMaghribTime() {
        return adhanPrayerTimes != null ? formatTime(adhanPrayerTimes.maghrib) : "--:--";
    }

    /**
     * Returns the Isha time as a formatted string.
     */
    public String getIshaTime() {
        return adhanPrayerTimes != null ? formatTime(adhanPrayerTimes.isha) : "--:--";
    }

    /**
     * Gets the time for a specific prayer by its Adhan Prayer enum.
     * 
     * @param prayer The Adhan Prayer enum value
     * @return Formatted time string
     */
    public String getTimeForPrayer(Prayer prayer) {
        if (adhanPrayerTimes == null || prayer == null)
            return "--:--";
        Date time = adhanPrayerTimes.timeForPrayer(prayer);
        return time != null ? formatTime(time) : "--:--";
    }

    // ==================== Next Prayer ====================

    /**
     * Gets the name of the next upcoming prayer.
     * 
     * @return Prayer name string (e.g., "Asr") or "None" if all prayers have passed
     */
    public String getNextPrayerName() {
        if (adhanPrayerTimes == null)
            return "None";

        Prayer nextPrayer = adhanPrayerTimes.nextPrayer();
        if (nextPrayer == null || nextPrayer == Prayer.NONE)
            return "None";

        return prayerToDisplayName(nextPrayer);
    }

    /**
     * Gets the formatted time of the next upcoming prayer.
     * 
     * @return Time string (e.g., "3:45 PM") or "--:--"
     */
    public String getNextPrayerTime() {
        if (adhanPrayerTimes == null)
            return "--:--";

        Prayer nextPrayer = adhanPrayerTimes.nextPrayer();
        if (nextPrayer == null || nextPrayer == Prayer.NONE)
            return "--:--";

        Date time = adhanPrayerTimes.timeForPrayer(nextPrayer);
        return time != null ? formatTime(time) : "--:--";
    }

    /**
     * Gets the Adhan Prayer enum for the next prayer.
     * 
     * @return Prayer enum value or Prayer.NONE
     */
    public Prayer getNextPrayer() {
        if (adhanPrayerTimes == null)
            return Prayer.NONE;
        Prayer next = adhanPrayerTimes.nextPrayer();
        return next != null ? next : Prayer.NONE;
    }

    /**
     * Gets the current (most recently passed) prayer.
     * 
     * @return Prayer enum value or Prayer.NONE
     */
    public Prayer getCurrentPrayer() {
        if (adhanPrayerTimes == null)
            return Prayer.NONE;
        Prayer current = adhanPrayerTimes.currentPrayer();
        return current != null ? current : Prayer.NONE;
    }

    /**
     * Gets the current prayer display name.
     * 
     * @return Display name string
     */
    public String getCurrentPrayerName() {
        return prayerToDisplayName(getCurrentPrayer());
    }

    // ==================== Countdown ====================

    /**
     * Gets the countdown in milliseconds until the next prayer.
     * 
     * @return Milliseconds until next prayer, or 0 if no more prayers today
     */
    public long getCountdownToNextPrayerMillis() {
        if (adhanPrayerTimes == null)
            return 0;

        Prayer nextPrayer = adhanPrayerTimes.nextPrayer();
        if (nextPrayer == null || nextPrayer == Prayer.NONE)
            return 0;

        Date nextTime = adhanPrayerTimes.timeForPrayer(nextPrayer);
        if (nextTime == null)
            return 0;

        long diff = nextTime.getTime() - System.currentTimeMillis();
        return Math.max(0, diff);
    }

    /**
     * Gets a formatted countdown string (e.g., "01:18:42").
     * 
     * @return Formatted countdown HH:MM:SS
     */
    public String getFormattedCountdown() {
        long millis = getCountdownToNextPrayerMillis();
        if (millis <= 0)
            return "00:00:00";

        long seconds = (millis / 1000) % 60;
        long minutes = (millis / (1000 * 60)) % 60;
        long hours = millis / (1000 * 60 * 60);

        return String.format(Locale.ENGLISH, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    /**
     * Gets a short countdown string (e.g., "18 min" or "1h 18m").
     * 
     * @return Short formatted countdown
     */
    public String getShortCountdown() {
        long millis = getCountdownToNextPrayerMillis();
        if (millis <= 0)
            return "now";

        long totalMinutes = millis / (1000 * 60);

        if (totalMinutes < 1) {
            return "< 1 min";
        } else if (totalMinutes < 60) {
            return totalMinutes + " min";
        } else {
            long hours = totalMinutes / 60;
            long minutes = totalMinutes % 60;
            return hours + "h " + minutes + "m";
        }
    }

    // ==================== Utility Methods ====================

    /**
     * Checks if a specific prayer time has passed today.
     * 
     * @param prayer The Prayer to check
     * @return true if the prayer time has already passed
     */
    public boolean hasPrayerPassed(Prayer prayer) {
        if (adhanPrayerTimes == null || prayer == null)
            return false;

        Date prayerTime = adhanPrayerTimes.timeForPrayer(prayer);
        if (prayerTime == null)
            return false;

        return new Date().after(prayerTime);
    }

    /**
     * Checks if it's within N minutes before a prayer.
     * 
     * @param prayer        The Prayer to check
     * @param minutesBefore Number of minutes before the prayer
     * @return true if current time is within the window
     */
    public boolean isWithinMinutesBefore(Prayer prayer, int minutesBefore) {
        if (adhanPrayerTimes == null || prayer == null)
            return false;

        Date prayerTime = adhanPrayerTimes.timeForPrayer(prayer);
        if (prayerTime == null)
            return false;

        long now = System.currentTimeMillis();
        long prayerMillis = prayerTime.getTime();
        long windowStart = prayerMillis - (minutesBefore * 60 * 1000L);

        return now >= windowStart && now < prayerMillis;
    }

    /**
     * Converts a Prayer enum to a display name string.
     * 
     * @param prayer Prayer enum
     * @return Display name (e.g., "Fajr", "Asr")
     */
    public static String prayerToDisplayName(Prayer prayer) {
        if (prayer == null)
            return "None";
        switch (prayer) {
            case FAJR:
                return "Fajr";
            case SUNRISE:
                return "Sunrise";
            case DHUHR:
                return "Dhuhr";
            case ASR:
                return "Asr";
            case MAGHRIB:
                return "Maghrib";
            case ISHA:
                return "Isha";
            default:
                return "None";
        }
    }

    /**
     * Converts a prayer name string to a Prayer enum.
     * 
     * @param name Prayer name (case-insensitive)
     * @return Prayer enum
     */
    public static Prayer nameToPrayer(String name) {
        if (name == null)
            return Prayer.NONE;
        switch (name.toLowerCase()) {
            case "fajr":
                return Prayer.FAJR;
            case "sunrise":
                return Prayer.SUNRISE;
            case "dhuhr":
                return Prayer.DHUHR;
            case "asr":
                return Prayer.ASR;
            case "maghrib":
                return Prayer.MAGHRIB;
            case "isha":
                return Prayer.ISHA;
            default:
                return Prayer.NONE;
        }
    }

    /**
     * Formats a Date to a 12-hour time string.
     * 
     * @param date The date to format
     * @return Formatted time (e.g., "05:10 AM")
     */
    public String formatTime(Date date) {
        if (date == null)
            return "--:--";
        timeFormat12h.setTimeZone(TimeZone.getDefault());
        return timeFormat12h.format(date);
    }

    /**
     * Formats a Date to a 24-hour time string.
     * 
     * @param date The date to format
     * @return Formatted time (e.g., "05:10")
     */
    public String formatTime24h(Date date) {
        if (date == null)
            return "--:--";
        timeFormat24h.setTimeZone(TimeZone.getDefault());
        return timeFormat24h.format(date);
    }

    /**
     * Returns the raw Adhan PrayerTimes object for advanced use.
     * 
     * @return Adhan PrayerTimes or null if not yet calculated
     */
    public PrayerTimes getRawPrayerTimes() {
        return adhanPrayerTimes;
    }

    /**
     * Returns the current calculation method name.
     */
    public String getCalculationMethodName() {
        return calculationMethodName;
    }

    /**
     * Returns the current madhab name.
     */
    public String getMadhabName() {
        return madhabName;
    }

    /**
     * Recalculates prayer times (e.g., at midnight for the new day).
     * Uses the last known coordinates.
     */
    public void recalculate() {
        if (currentLatitude != 0 || currentLongitude != 0) {
            calculateForLocation(currentLatitude, currentLongitude);
        }
    }
}
