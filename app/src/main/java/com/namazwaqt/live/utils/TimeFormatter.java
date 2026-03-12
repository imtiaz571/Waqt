package com.namazwaqt.live.utils;

import com.github.msarhan.ummalqura.calendar.UmmalquraCalendar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * TimeFormatter — Utility class for time formatting, countdown display,
 * and Hijri (Islamic) calendar date formatting.
 * 
 * Provides:
 * - 12/24 hour time formatting
 * - Countdown formatting (HH:MM:SS and short form)
 * - Relative time ("5 min ago", "in 18 min")
 * - Hijri date using UmmAlQura calendar
 * - Gregorian date formatting
 */
public class TimeFormatter {

    // Hijri month names in Arabic
    private static final String[] HIJRI_MONTHS_AR = {
            "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    // Hijri month names in English
    private static final String[] HIJRI_MONTHS_EN = {
            "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
            "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhul Qi'dah", "Dhul Hijjah"
    };

    // Day names in Arabic
    private static final String[] DAY_NAMES_AR = {
            "الأحد", "الإثنين", "الثلاثاء", "الأربعاء",
            "الخميس", "الجمعة", "السبت"
    };

    // ==================== Time Formatting ====================

    /**
     * Formats a Date to 12-hour time (e.g., "3:45 PM").
     */
    public static String format12h(Date date) {
        if (date == null)
            return "--:--";
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.ENGLISH);
        return sdf.format(date);
    }

    /**
     * Formats a Date to 24-hour time (e.g., "15:45").
     */
    public static String format24h(Date date) {
        if (date == null)
            return "--:--";
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
        return sdf.format(date);
    }

    /**
     * Formats a time string from "HH:mm" to "h:mm a" (12-hour).
     * Example: "15:45" → "3:45 PM"
     */
    public static String to12Hour(String time24h) {
        if (time24h == null || !time24h.contains(":"))
            return time24h;
        try {
            String[] parts = time24h.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            String amPm = hour >= 12 ? "PM" : "AM";
            if (hour > 12)
                hour -= 12;
            if (hour == 0)
                hour = 12;

            return String.format(Locale.ENGLISH, "%d:%02d %s", hour, minute, amPm);
        } catch (NumberFormatException e) {
            return time24h;
        }
    }

    /**
     * Formats current time as a digital clock string (e.g., "10:45:32 PM").
     */
    public static String getCurrentTimeFormatted() {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss a", Locale.ENGLISH);
        return sdf.format(new Date());
    }

    /**
     * Formats current time as a 24h digital clock string (e.g., "22:45:32").
     */
    public static String getCurrentTime24h() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.ENGLISH);
        return sdf.format(new Date());
    }

    // ==================== Countdown Formatting ====================

    /**
     * Formats milliseconds to a countdown string "HH:MM:SS".
     * 
     * @param millis Milliseconds remaining
     * @return Formatted countdown (e.g., "01:18:42")
     */
    public static String formatCountdown(long millis) {
        if (millis <= 0)
            return "00:00:00";

        long hours = TimeUnit.MILLISECONDS.toHours(millis);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;
        long seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60;

        return String.format(Locale.ENGLISH, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    /**
     * Formats milliseconds to a short countdown string.
     * 
     * @param millis Milliseconds remaining
     * @return Short form (e.g., "18 min", "1h 18m", "< 1 min")
     */
    public static String formatCountdownShort(long millis) {
        if (millis <= 0)
            return "now";

        long totalMinutes = TimeUnit.MILLISECONDS.toMinutes(millis);

        if (totalMinutes < 1) {
            return "< 1 min";
        } else if (totalMinutes < 60) {
            return totalMinutes + " min";
        } else {
            long hours = totalMinutes / 60;
            long minutes = totalMinutes % 60;
            if (minutes == 0) {
                return hours + "h";
            }
            return hours + "h " + minutes + "m";
        }
    }

    // ==================== Relative Time ====================

    /**
     * Formats a timestamp as relative time (e.g., "5 min ago", "in 18 min").
     * 
     * @param timestamp The timestamp to format
     * @return Relative time string
     */
    public static String getRelativeTime(Date timestamp) {
        if (timestamp == null)
            return "";

        long diffMs = timestamp.getTime() - System.currentTimeMillis();
        boolean isFuture = diffMs > 0;
        long absDiffMs = Math.abs(diffMs);

        long minutes = TimeUnit.MILLISECONDS.toMinutes(absDiffMs);
        long hours = TimeUnit.MILLISECONDS.toHours(absDiffMs);
        long days = TimeUnit.MILLISECONDS.toDays(absDiffMs);

        String text;
        if (minutes < 1) {
            text = "just now";
        } else if (minutes < 60) {
            text = minutes + " min";
        } else if (hours < 24) {
            text = hours + " hour" + (hours > 1 ? "s" : "");
        } else {
            text = days + " day" + (days > 1 ? "s" : "");
        }

        if (isFuture && minutes >= 1) {
            return "in " + text;
        } else if (!isFuture && minutes >= 1) {
            return text + " ago";
        }
        return text;
    }

    // ==================== Hijri Date ====================

    /**
     * Gets the current Hijri date formatted in English.
     * Example: "15 Ramadan 1445 AH"
     * 
     * @return Formatted Hijri date string
     */
    public static String getHijriDateEnglish() {
        try {
            UmmalquraCalendar hijriCal = new UmmalquraCalendar();
            hijriCal.setTime(new Date());

            int day = hijriCal.get(Calendar.DAY_OF_MONTH);
            int month = hijriCal.get(Calendar.MONTH);
            int year = hijriCal.get(Calendar.YEAR);

            String monthName = (month >= 0 && month < HIJRI_MONTHS_EN.length)
                    ? HIJRI_MONTHS_EN[month]
                    : "Unknown";

            return String.format(Locale.ENGLISH, "%d %s %d AH", day, monthName, year);
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Gets the current Hijri date formatted in Arabic.
     * Example: "١٥ رمضان ١٤٤٥ هـ"
     * 
     * @return Formatted Hijri date string in Arabic
     */
    public static String getHijriDateArabic() {
        try {
            UmmalquraCalendar hijriCal = new UmmalquraCalendar();
            hijriCal.setTime(new Date());

            int day = hijriCal.get(Calendar.DAY_OF_MONTH);
            int month = hijriCal.get(Calendar.MONTH);
            int year = hijriCal.get(Calendar.YEAR);

            String monthName = (month >= 0 && month < HIJRI_MONTHS_AR.length)
                    ? HIJRI_MONTHS_AR[month]
                    : "";

            return String.format(Locale.ENGLISH, "%d %s %d هـ", day, monthName, year);
        } catch (Exception e) {
            return "";
        }
    }

    // ==================== Gregorian Date ====================

    /**
     * Gets the current Gregorian date formatted.
     * Example: "Wednesday, March 4, 2026"
     */
    public static String getGregorianDateFull() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.ENGLISH);
        return sdf.format(new Date());
    }

    /**
     * Gets the current Gregorian date (short form).
     * Example: "Mar 4, 2026"
     */
    public static String getGregorianDateShort() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH);
        return sdf.format(new Date());
    }

    /**
     * Gets today's day name in Arabic.
     * 
     * @return Arabic day name (e.g., "الجمعة")
     */
    public static String getDayNameArabic() {
        Calendar cal = Calendar.getInstance();
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1; // Sunday=0
        if (dayOfWeek >= 0 && dayOfWeek < DAY_NAMES_AR.length) {
            return DAY_NAMES_AR[dayOfWeek];
        }
        return "";
    }

    /**
     * Formats a distance in meters to a readable string.
     * 
     * @param meters Distance in meters
     * @return e.g., "850m" or "1.2 km"
     */
    public static String formatDistance(float meters) {
        if (meters < 1000) {
            return String.format(Locale.ENGLISH, "%.0fm", meters);
        } else {
            return String.format(Locale.ENGLISH, "%.1f km", meters / 1000f);
        }
    }
}
