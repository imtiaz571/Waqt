package com.namazwaqt.live.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * LiveBroadcast model class representing a broadcast from a mosque admin.
 * 
 * Firestore subcollection: mosques/{mosqueId}/broadcasts
 * Types: DELAY, ANNOUNCEMENT, CANCELLED
 */
public class LiveBroadcast implements Serializable {

    /** Broadcast type constants */
    public static final String TYPE_DELAY = "DELAY";
    public static final String TYPE_ANNOUNCEMENT = "ANNOUNCEMENT";
    public static final String TYPE_CANCELLED = "CANCELLED";

    /** Unique broadcast ID (auto-generated) */
    @PropertyName("broadcastId")
    private String broadcastId;

    /** Type of broadcast: DELAY, ANNOUNCEMENT, or CANCELLED */
    @PropertyName("type")
    private String type;

    /** Prayer name affected (e.g., "asr") — applicable for DELAY and CANCELLED */
    @PropertyName("prayer")
    private String prayer;

    /** New time for the prayer — applicable for DELAY type */
    @PropertyName("newTime")
    private String newTime;

    /** Broadcast message (e.g., "Delayed due to Jumma khutba") */
    @PropertyName("message")
    private String message;

    /** Timestamp when this broadcast was created */
    @ServerTimestamp
    @PropertyName("createdAt")
    private Timestamp createdAt;

    /** Timestamp when this broadcast expires */
    @PropertyName("expiresAt")
    private Timestamp expiresAt;

    // ==================== Constructors ====================

    /** Required empty constructor for Firestore deserialization */
    public LiveBroadcast() {
    }

    /**
     * Constructor for a DELAY broadcast.
     */
    public static LiveBroadcast createDelay(String prayer, String newTime, String message) {
        LiveBroadcast broadcast = new LiveBroadcast();
        broadcast.type = TYPE_DELAY;
        broadcast.prayer = prayer;
        broadcast.newTime = newTime;
        broadcast.message = message;
        return broadcast;
    }

    /**
     * Constructor for an ANNOUNCEMENT broadcast.
     */
    public static LiveBroadcast createAnnouncement(String message) {
        LiveBroadcast broadcast = new LiveBroadcast();
        broadcast.type = TYPE_ANNOUNCEMENT;
        broadcast.message = message;
        return broadcast;
    }

    /**
     * Constructor for a CANCELLED broadcast.
     */
    public static LiveBroadcast createCancelled(String prayer, String message) {
        LiveBroadcast broadcast = new LiveBroadcast();
        broadcast.type = TYPE_CANCELLED;
        broadcast.prayer = prayer;
        broadcast.message = message;
        return broadcast;
    }

    // ==================== Getters and Setters ====================

    @PropertyName("broadcastId")
    public String getBroadcastId() {
        return broadcastId;
    }

    @PropertyName("broadcastId")
    public void setBroadcastId(String broadcastId) {
        this.broadcastId = broadcastId;
    }

    @PropertyName("type")
    public String getType() {
        return type;
    }

    @PropertyName("type")
    public void setType(String type) {
        this.type = type;
    }

    @PropertyName("prayer")
    public String getPrayer() {
        return prayer;
    }

    @PropertyName("prayer")
    public void setPrayer(String prayer) {
        this.prayer = prayer;
    }

    @PropertyName("newTime")
    public String getNewTime() {
        return newTime;
    }

    @PropertyName("newTime")
    public void setNewTime(String newTime) {
        this.newTime = newTime;
    }

    @PropertyName("message")
    public String getMessage() {
        return message;
    }

    @PropertyName("message")
    public void setMessage(String message) {
        this.message = message;
    }

    @PropertyName("createdAt")
    public Timestamp getCreatedAt() {
        return createdAt;
    }

    @PropertyName("createdAt")
    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @PropertyName("expiresAt")
    public Timestamp getExpiresAt() {
        return expiresAt;
    }

    @PropertyName("expiresAt")
    public void setExpiresAt(Timestamp expiresAt) {
        this.expiresAt = expiresAt;
    }

    // ==================== Helper Methods ====================

    /**
     * Checks if this broadcast has expired.
     * 
     * @return true if current time is after expiresAt
     */
    public boolean isExpired() {
        if (expiresAt == null)
            return false;
        return Timestamp.now().compareTo(expiresAt) > 0;
    }

    /**
     * Gets a formatted display string for this broadcast.
     * 
     * @return Display string (e.g., "🔴 LIVE: Asr delayed to 4:15 PM — Gate 2
     *         entrance only")
     */
    public String getDisplayText() {
        StringBuilder sb = new StringBuilder();
        switch (type != null ? type : "") {
            case TYPE_DELAY:
                sb.append("🔴 LIVE: ");
                if (prayer != null) {
                    sb.append(capitalize(prayer));
                    sb.append(" delayed to ");
                    sb.append(newTime != null ? newTime : "?");
                }
                if (message != null && !message.isEmpty()) {
                    sb.append(" — ").append(message);
                }
                break;
            case TYPE_CANCELLED:
                sb.append("❌ ");
                if (prayer != null) {
                    sb.append(capitalize(prayer)).append(" CANCELLED");
                }
                if (message != null && !message.isEmpty()) {
                    sb.append(" — ").append(message);
                }
                break;
            case TYPE_ANNOUNCEMENT:
            default:
                sb.append("📢 ");
                if (message != null) {
                    sb.append(message);
                }
                break;
        }
        return sb.toString();
    }

    /**
     * Capitalizes the first letter of a string.
     */
    private String capitalize(String s) {
        if (s == null || s.isEmpty())
            return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    /**
     * Converts this broadcast to a Firestore-compatible map.
     * 
     * @return Map representation
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("broadcastId", broadcastId);
        map.put("type", type);
        map.put("prayer", prayer);
        map.put("newTime", newTime);
        map.put("message", message);
        map.put("createdAt", createdAt);
        map.put("expiresAt", expiresAt);
        return map;
    }
}
