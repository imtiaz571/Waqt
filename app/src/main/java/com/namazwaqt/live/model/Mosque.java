package com.namazwaqt.live.model;

import com.google.firebase.firestore.GeoPoint;

public class Mosque {
    private String id;
    private String name;
    private String address;
    private String contactNumber;
    private String streamUrl;
    private double latitude;
    private double longitude;
    private double distance;
    private double roadDistance; // distance in meters
    private int duration; // duration in seconds
    private boolean isLive;
    
    // Jamaat times
    private String fajrJamaat;
    private String dhuhrJamaat;
    private String asrJamaat;
    private String maghribJamaat;
    private String ishaJamaat;
    private String jummahJamaat;

    public Mosque() {}

    public Mosque(String id, String name, String address, double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }

    public String getStreamUrl() { return streamUrl; }
    public void setStreamUrl(String streamUrl) { this.streamUrl = streamUrl; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getDistance() { return distance; }
    public void setDistance(double distance) { this.distance = distance; }

    public double getRoadDistance() { return roadDistance; }
    public void setRoadDistance(double roadDistance) { this.roadDistance = roadDistance; }

    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }

    public boolean isLive() { return isLive; }
    public void setLive(boolean live) { isLive = live; }

    public String getFormattedDistance() {
        double distToUse = roadDistance > 0 ? roadDistance : distance;
        String label = roadDistance > 0 ? " (Road)" : "";
        
        if (distToUse < 1000) {
            return String.format("~ %.0f m%s", distToUse, label);
        } else {
            return String.format("~ %.1f km%s", distToUse / 1000, label);
        }
    }

    public String getFormattedDuration() {
        if (duration <= 0) return "";
        int mins = duration / 60;
        if (mins < 1) return "< 1 min";
        return mins + " mins";
    }

    public String getFajrJamaat() { return fajrJamaat; }
    public void setFajrJamaat(String fajrJamaat) { this.fajrJamaat = fajrJamaat; }

    public String getDhuhrJamaat() { return dhuhrJamaat; }
    public void setDhuhrJamaat(String dhuhrJamaat) { this.dhuhrJamaat = dhuhrJamaat; }

    public String getAsrJamaat() { return asrJamaat; }
    public void setAsrJamaat(String asrJamaat) { this.asrJamaat = asrJamaat; }

    public String getMaghribJamaat() { return maghribJamaat; }
    public void setMaghribJamaat(String maghribJamaat) { this.maghribJamaat = maghribJamaat; }

    public String getIshaJamaat() { return ishaJamaat; }
    public void setIshaJamaat(String ishaJamaat) { this.ishaJamaat = ishaJamaat; }

    public String getJummahJamaat() { return jummahJamaat; }
    public void setJummahJamaat(String jummahJamaat) { this.jummahJamaat = jummahJamaat; }
}
