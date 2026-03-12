package com.namazwaqt.live.services;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import com.namazwaqt.live.models.LiveBroadcast;
import com.namazwaqt.live.models.Mosque;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FirestoreService — Handles all Firebase Firestore CRUD operations
 * and real-time listeners for mosques, prayer times, and broadcasts.
 * 
 * Provides:
 * - Mosque CRUD (create, read, update, delete)
 * - Real-time mosque listeners via addSnapshotListener
 * - Broadcast subcollection operations (push, query, listen)
 * - User subscription management
 * - Admin mosque management
 */
public class FirestoreService {

    private static final String TAG = "FirestoreService";

    // Firestore collection names
    private static final String COLLECTION_MOSQUES = "mosques";
    private static final String COLLECTION_BROADCASTS = "broadcasts";
    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_SUBSCRIPTIONS = "subscriptions";

    // Singleton instance
    private static FirestoreService instance;

    // Firestore reference
    private final FirebaseFirestore db;

    // Active listeners (to clean up when not needed)
    private final Map<String, ListenerRegistration> activeListeners;

    // ==================== Singleton ====================

    private FirestoreService() {
        db = FirebaseFirestore.getInstance();
        activeListeners = new HashMap<>();
    }

    /**
     * Gets the singleton instance of FirestoreService.
     */
    public static synchronized FirestoreService getInstance() {
        if (instance == null) {
            instance = new FirestoreService();
        }
        return instance;
    }

    // ==================== Callback Interfaces ====================

    public interface OnMosquesLoadedListener {
        void onMosquesLoaded(List<Mosque> mosques);

        void onError(Exception e);
    }

    public interface OnMosqueLoadedListener {
        void onMosqueLoaded(Mosque mosque);

        void onError(Exception e);
    }

    public interface OnBroadcastsLoadedListener {
        void onBroadcastsLoaded(List<LiveBroadcast> broadcasts);

        void onError(Exception e);
    }

    public interface OnOperationCompleteListener {
        void onSuccess();

        void onError(Exception e);
    }

    public interface OnMosqueRealtimeListener {
        void onMosqueUpdated(Mosque mosque);

        void onError(Exception e);
    }

    public interface OnMosquesRealtimeListener {
        void onMosquesUpdated(List<Mosque> mosques);

        void onError(Exception e);
    }

    // ==================== MOSQUE CRUD ====================

    /**
     * Creates a new mosque document in Firestore.
     * Auto-generates the document ID and sets it as mosqueId.
     * 
     * @param mosque   The Mosque object to create
     * @param listener Callback for success/failure
     */
    public void createMosque(Mosque mosque, OnOperationCompleteListener listener) {
        DocumentReference docRef = db.collection(COLLECTION_MOSQUES).document();
        mosque.setMosqueId(docRef.getId());
        mosque.setUpdatedAt(Timestamp.now());

        docRef.set(mosque.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mosque created: " + mosque.getMosqueId());
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating mosque", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Gets a single mosque by its ID.
     * 
     * @param mosqueId The mosque document ID
     * @param listener Callback with the Mosque object
     */
    public void getMosque(String mosqueId, OnMosqueLoadedListener listener) {
        db.collection(COLLECTION_MOSQUES).document(mosqueId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Mosque mosque = documentSnapshot.toObject(Mosque.class);
                        if (mosque != null) {
                            mosque.setMosqueId(documentSnapshot.getId());
                        }
                        if (listener != null)
                            listener.onMosqueLoaded(mosque);
                    } else {
                        if (listener != null)
                            listener.onError(new Exception("Mosque not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting mosque", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Gets all mosques from Firestore.
     * 
     * @param listener Callback with list of mosques
     */
    public void getAllMosques(OnMosquesLoadedListener listener) {
        db.collection(COLLECTION_MOSQUES)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Mosque> mosques = parseMosqueQuery(querySnapshot);
                    if (listener != null)
                        listener.onMosquesLoaded(mosques);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting all mosques", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Updates an existing mosque document.
     * 
     * @param mosque   The updated Mosque object
     * @param listener Callback for success/failure
     */
    public void updateMosque(Mosque mosque, OnOperationCompleteListener listener) {
        if (mosque.getMosqueId() == null) {
            if (listener != null)
                listener.onError(new Exception("Mosque ID is null"));
            return;
        }

        mosque.setUpdatedAt(Timestamp.now());

        db.collection(COLLECTION_MOSQUES).document(mosque.getMosqueId())
                .set(mosque.toMap(), SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mosque updated: " + mosque.getMosqueId());
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating mosque", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Deletes a mosque document.
     * 
     * @param mosqueId The mosque document ID to delete
     * @param listener Callback for success/failure
     */
    public void deleteMosque(String mosqueId, OnOperationCompleteListener listener) {
        db.collection(COLLECTION_MOSQUES).document(mosqueId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mosque deleted: " + mosqueId);
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting mosque", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    // ==================== PRAYER TIME UPDATES ====================

    /**
     * Updates the prayer times for a mosque.
     * 
     * @param mosqueId    The mosque document ID
     * @param prayerTimes Map of prayer name to time string
     * @param listener    Callback for success/failure
     */
    public void updatePrayerTimes(String mosqueId, Map<String, String> prayerTimes,
            OnOperationCompleteListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("prayerTimes", prayerTimes);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection(COLLECTION_MOSQUES).document(mosqueId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Prayer times updated for mosque: " + mosqueId);
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating prayer times", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    // ==================== LIVE OVERRIDE / BROADCAST ====================

    /**
     * Sets the live override for a mosque (admin goes live).
     * Updates both the liveOverride field and isLiveBroadcasting flag.
     * 
     * @param mosqueId The mosque ID
     * @param prayer   The prayer being overridden
     * @param newTime  The new time for the prayer
     * @param message  The broadcast message
     * @param listener Callback
     */
    public void setLiveOverride(String mosqueId, String prayer, String newTime,
            String message, OnOperationCompleteListener listener) {
        Map<String, Object> liveOverride = new HashMap<>();
        liveOverride.put("active", true);
        liveOverride.put("prayer", prayer);
        liveOverride.put("newTime", newTime);
        liveOverride.put("message", message);
        liveOverride.put("updatedAt", FieldValue.serverTimestamp());

        Map<String, Object> updates = new HashMap<>();
        updates.put("liveOverride", liveOverride);
        updates.put("isLiveBroadcasting", true);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection(COLLECTION_MOSQUES).document(mosqueId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Live override set for mosque: " + mosqueId);
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error setting live override", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Clears the live override for a mosque (admin stops broadcasting).
     * 
     * @param mosqueId The mosque ID
     * @param listener Callback
     */
    public void clearLiveOverride(String mosqueId, OnOperationCompleteListener listener) {
        Map<String, Object> liveOverride = new HashMap<>();
        liveOverride.put("active", false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("liveOverride", liveOverride);
        updates.put("isLiveBroadcasting", false);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        db.collection(COLLECTION_MOSQUES).document(mosqueId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Live override cleared for mosque: " + mosqueId);
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error clearing live override", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Pushes a broadcast to the mosque's broadcasts subcollection.
     * 
     * @param mosqueId  The mosque ID
     * @param broadcast The LiveBroadcast to push
     * @param listener  Callback
     */
    public void pushBroadcast(String mosqueId, LiveBroadcast broadcast,
            OnOperationCompleteListener listener) {
        DocumentReference docRef = db.collection(COLLECTION_MOSQUES)
                .document(mosqueId)
                .collection(COLLECTION_BROADCASTS)
                .document();

        broadcast.setBroadcastId(docRef.getId());

        docRef.set(broadcast.toMap())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Broadcast pushed: " + broadcast.getBroadcastId());
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error pushing broadcast", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Gets broadcasts for a mosque, ordered by creation time (newest first).
     * 
     * @param mosqueId The mosque ID
     * @param limit    Maximum number of broadcasts to retrieve
     * @param listener Callback with list of broadcasts
     */
    public void getBroadcasts(String mosqueId, int limit, OnBroadcastsLoadedListener listener) {
        db.collection(COLLECTION_MOSQUES)
                .document(mosqueId)
                .collection(COLLECTION_BROADCASTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<LiveBroadcast> broadcasts = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        LiveBroadcast broadcast = doc.toObject(LiveBroadcast.class);
                        broadcast.setBroadcastId(doc.getId());
                        broadcasts.add(broadcast);
                    }
                    if (listener != null)
                        listener.onBroadcastsLoaded(broadcasts);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting broadcasts", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    // ==================== REAL-TIME LISTENERS ====================

    /**
     * Adds a real-time snapshot listener for a single mosque.
     * The listener fires immediately and then on every change.
     * 
     * @param mosqueId The mosque ID to listen to
     * @param listener Callback for updates
     * @return Listener key for cleanup
     */
    public String addMosqueListener(String mosqueId, OnMosqueRealtimeListener listener) {
        String key = "mosque_" + mosqueId;

        ListenerRegistration registration = db.collection(COLLECTION_MOSQUES)
                .document(mosqueId)
                .addSnapshotListener((documentSnapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Mosque listener error", error);
                        if (listener != null)
                            listener.onError(error);
                        return;
                    }
                    if (documentSnapshot != null && documentSnapshot.exists()) {
                        Mosque mosque = documentSnapshot.toObject(Mosque.class);
                        if (mosque != null) {
                            mosque.setMosqueId(documentSnapshot.getId());
                        }
                        if (listener != null)
                            listener.onMosqueUpdated(mosque);
                    }
                });

        activeListeners.put(key, registration);
        return key;
    }

    /**
     * Adds a real-time snapshot listener for all mosques.
     * Useful for the map view to show live updates.
     * 
     * @param listener Callback for updates
     * @return Listener key for cleanup
     */
    public String addAllMosquesListener(OnMosquesRealtimeListener listener) {
        String key = "mosques_all";

        ListenerRegistration registration = db.collection(COLLECTION_MOSQUES)
                .addSnapshotListener((querySnapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Mosques listener error", error);
                        if (listener != null)
                            listener.onError(error);
                        return;
                    }
                    if (querySnapshot != null) {
                        List<Mosque> mosques = parseMosqueQuery(querySnapshot);
                        if (listener != null)
                            listener.onMosquesUpdated(mosques);
                    }
                });

        activeListeners.put(key, registration);
        return key;
    }

    /**
     * Adds a real-time listener for broadcasts of a mosque.
     * 
     * @param mosqueId The mosque ID
     * @param listener Callback for updates
     * @return Listener key for cleanup
     */
    public String addBroadcastsListener(String mosqueId, OnBroadcastsLoadedListener listener) {
        String key = "broadcasts_" + mosqueId;

        ListenerRegistration registration = db.collection(COLLECTION_MOSQUES)
                .document(mosqueId)
                .collection(COLLECTION_BROADCASTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .addSnapshotListener((querySnapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Broadcasts listener error", error);
                        if (listener != null)
                            listener.onError(error);
                        return;
                    }
                    if (querySnapshot != null) {
                        List<LiveBroadcast> broadcasts = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : querySnapshot) {
                            LiveBroadcast broadcast = doc.toObject(LiveBroadcast.class);
                            broadcast.setBroadcastId(doc.getId());
                            broadcasts.add(broadcast);
                        }
                        if (listener != null)
                            listener.onBroadcastsLoaded(broadcasts);
                    }
                });

        activeListeners.put(key, registration);
        return key;
    }

    /**
     * Removes a specific listener by its key.
     * 
     * @param key The listener key returned by addXxxListener methods
     */
    public void removeListener(String key) {
        ListenerRegistration registration = activeListeners.remove(key);
        if (registration != null) {
            registration.remove();
            Log.d(TAG, "Listener removed: " + key);
        }
    }

    /**
     * Removes all active listeners.
     * Call this when the activity/fragment is destroyed.
     */
    public void removeAllListeners() {
        for (ListenerRegistration reg : activeListeners.values()) {
            reg.remove();
        }
        activeListeners.clear();
        Log.d(TAG, "All listeners removed");
    }

    // ==================== USER SUBSCRIPTIONS ====================

    /**
     * Subscribes the current user to a mosque's notifications.
     * 
     * @param mosqueId The mosque ID to subscribe to
     * @param listener Callback
     */
    public void subscribeToMosque(String mosqueId, OnOperationCompleteListener listener) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            if (listener != null)
                listener.onError(new Exception("User not logged in"));
            return;
        }

        Map<String, Object> subscription = new HashMap<>();
        subscription.put("mosqueId", mosqueId);
        subscription.put("subscribedAt", FieldValue.serverTimestamp());

        db.collection(COLLECTION_USERS)
                .document(user.getUid())
                .collection(COLLECTION_SUBSCRIPTIONS)
                .document(mosqueId)
                .set(subscription)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Subscribed to mosque: " + mosqueId);
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error subscribing", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Unsubscribes the current user from a mosque's notifications.
     * 
     * @param mosqueId The mosque ID
     * @param listener Callback
     */
    public void unsubscribeFromMosque(String mosqueId, OnOperationCompleteListener listener) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            if (listener != null)
                listener.onError(new Exception("User not logged in"));
            return;
        }

        db.collection(COLLECTION_USERS)
                .document(user.getUid())
                .collection(COLLECTION_SUBSCRIPTIONS)
                .document(mosqueId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Unsubscribed from mosque: " + mosqueId);
                    if (listener != null)
                        listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error unsubscribing", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    /**
     * Checks if the current user is subscribed to a mosque.
     * 
     * @param mosqueId The mosque ID
     * @param callback Callback with boolean result
     */
    public void isSubscribed(String mosqueId, OnCompleteListener<DocumentSnapshot> callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null)
            return;

        db.collection(COLLECTION_USERS)
                .document(user.getUid())
                .collection(COLLECTION_SUBSCRIPTIONS)
                .document(mosqueId)
                .get()
                .addOnCompleteListener(callback);
    }

    /**
     * Gets the subscriber count for a mosque.
     * This requires a counter field or aggregation query.
     * 
     * @param mosqueId The mosque ID
     * @param callback Callback with the count
     */
    public void getSubscriberCount(String mosqueId, OnCompleteListener<QuerySnapshot> callback) {
        db.collectionGroup(COLLECTION_SUBSCRIPTIONS)
                .whereEqualTo("mosqueId", mosqueId)
                .get()
                .addOnCompleteListener(callback);
    }

    // ==================== ADMIN METHODS ====================

    /**
     * Gets mosques administered by a specific user.
     * 
     * @param adminUID The admin's UID
     * @param listener Callback with list of mosques
     */
    public void getMosquesByAdmin(String adminUID, OnMosquesLoadedListener listener) {
        db.collection(COLLECTION_MOSQUES)
                .whereEqualTo("adminUID", adminUID)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Mosque> mosques = parseMosqueQuery(querySnapshot);
                    if (listener != null)
                        listener.onMosquesLoaded(mosques);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting admin mosques", e);
                    if (listener != null)
                        listener.onError(e);
                });
    }

    // ==================== Helper Methods ====================

    /**
     * Parses a Firestore query snapshot into a list of Mosque objects.
     */
    private List<Mosque> parseMosqueQuery(QuerySnapshot querySnapshot) {
        List<Mosque> mosques = new ArrayList<>();
        if (querySnapshot == null)
            return mosques;

        for (QueryDocumentSnapshot doc : querySnapshot) {
            Mosque mosque = doc.toObject(Mosque.class);
            mosque.setMosqueId(doc.getId());
            mosques.add(mosque);
        }
        return mosques;
    }

    /**
     * Gets the Firestore database instance.
     */
    public FirebaseFirestore getDb() {
        return db;
    }
}
