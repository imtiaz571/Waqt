package com.namazwaqt.live.utils;

import android.location.Location;

import com.batoulapps.adhan.Prayer;
import com.namazwaqt.live.models.PrayerTime;
import com.namazwaqt.live.services.PrayerCalculationService;

/**
 * PrayerTimeCalculator — Convenience wrapper around PrayerCalculationService.
 * 
 * Provides static utility methods for quick prayer time calculations
 * without needing to create a service instance.
 */
public class PrayerTimeCalculator {

    private final PrayerCalculationService service;

    // ==================== Constructor ====================

    /**
     * Creates a calculator with default settings (Karachi method, Hanafi madhab).
     */
    public PrayerTimeCalculator() {
        this.service = new PrayerCalculationService();
    }

    /**
     * Creates a calculator with specific settings.
     * 
     * @param method Calculation method name
     * @param madhab Madhab name
     */
    public PrayerTimeCalculator(String method, String madhab) {
        this.service = new PrayerCalculationService();
        this.service.setCalculationMethod(method);
        this.service.setMadhab(madhab);
    }

    // ==================== Quick Calculation ====================

    /**
     * Quickly calculates prayer times for a location with default settings.
     * 
     * @param latitude  GPS latitude
     * @param longitude GPS longitude
     * @return PrayerTime model with all times
     */
    public PrayerTime calculate(double latitude, double longitude) {
        service.calculateForLocation(latitude, longitude);
        return service.getPrayerTimeModel();
    }

    /**
     * Quickly calculates prayer times from an Android Location.
     * 
     * @param location Android Location object
     * @return PrayerTime model with all times
     */
    public PrayerTime calculate(Location location) {
        if (location == null)
            return new PrayerTime();
        return calculate(location.getLatitude(), location.getLongitude());
    }

    /**
     * Calculates and returns the next prayer name for a location.
     */
    public String getNextPrayerName(double latitude, double longitude) {
        service.calculateForLocation(latitude, longitude);
        return service.getNextPrayerName();
    }

    /**
     * Calculates and returns the next prayer time for a location.
     */
    public String getNextPrayerTime(double latitude, double longitude) {
        service.calculateForLocation(latitude, longitude);
        return service.getNextPrayerTime();
    }

    /**
     * Gets the countdown to the next prayer in milliseconds.
     */
    public long getCountdownMillis(double latitude, double longitude) {
        service.calculateForLocation(latitude, longitude);
        return service.getCountdownToNextPrayerMillis();
    }

    /**
     * Gets the underlying PrayerCalculationService for advanced operations.
     */
    public PrayerCalculationService getService() {
        return service;
    }

    /**
     * Updates the calculation method.
     */
    public void setCalculationMethod(String method) {
        service.setCalculationMethod(method);
    }

    /**
     * Updates the madhab.
     */
    public void setMadhab(String madhab) {
        service.setMadhab(madhab);
    }
}
