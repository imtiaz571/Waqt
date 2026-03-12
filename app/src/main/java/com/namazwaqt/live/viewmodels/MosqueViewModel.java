package com.namazwaqt.live.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.DocumentSnapshot;
import com.namazwaqt.live.models.LiveBroadcast;
import com.namazwaqt.live.models.Mosque;
import com.namazwaqt.live.services.FirestoreService;

import java.util.ArrayList;
import java.util.List;

/**
 * MosqueViewModel — ViewModel for mosque detail, admin dashboard,
 * and digital board screens.
 * 
 * Manages:
 * - Mosque data with real-time Firestore listener
 * - Prayer times for the mosque
 * - Live broadcasts
 * - User subscription state
 */
public class MosqueViewModel extends AndroidViewModel {

    private static final String TAG = "MosqueViewModel";

    // LiveData
    private final MutableLiveData<Mosque> mosque;
    private final MutableLiveData<List<LiveBroadcast>> broadcasts;
    private final MutableLiveData<Boolean> isSubscribed;
    private final MutableLiveData<Integer> subscriberCount;
    private final MutableLiveData<Boolean> isLoading;
    private final MutableLiveData<String> errorMessage;
    private final MutableLiveData<String> successMessage;

    // Firestore service
    private final FirestoreService firestoreService;

    // Listener keys
    private String mosqueListenerKey;
    private String broadcastsListenerKey;

    // ==================== Constructor ====================

    public MosqueViewModel(@NonNull Application application) {
        super(application);

        mosque = new MutableLiveData<>();
        broadcasts = new MutableLiveData<>(new ArrayList<>());
        isSubscribed = new MutableLiveData<>(false);
        subscriberCount = new MutableLiveData<>(0);
        isLoading = new MutableLiveData<>(false);
        errorMessage = new MutableLiveData<>();
        successMessage = new MutableLiveData<>();

        firestoreService = FirestoreService.getInstance();
    }

    // ==================== LiveData Getters ====================

    public LiveData<Mosque> getMosque() {
        return mosque;
    }

    public LiveData<List<LiveBroadcast>> getBroadcasts() {
        return broadcasts;
    }

    public LiveData<Boolean> getIsSubscribed() {
        return isSubscribed;
    }

    public LiveData<Integer> getSubscriberCount() {
        return subscriberCount;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<String> getSuccessMessage() {
        return successMessage;
    }

    // ==================== Load Mosque ====================

    /**
     * Loads a mosque and starts real-time listening for updates.
     * 
     * @param mosqueId The mosque document ID
     */
    public void loadMosque(String mosqueId) {
        isLoading.setValue(true);

        // Remove existing listeners
        removeListeners();

        // Add real-time listener for the mosque
        mosqueListenerKey = firestoreService.addMosqueListener(mosqueId,
                new FirestoreService.OnMosqueRealtimeListener() {
                    @Override
                    public void onMosqueUpdated(Mosque updatedMosque) {
                        mosque.setValue(updatedMosque);
                        isLoading.setValue(false);
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue(e.getMessage());
                        isLoading.setValue(false);
                    }
                });

        // Load broadcasts
        loadBroadcasts(mosqueId);

        // Check subscription status
        checkSubscription(mosqueId);

        // Load subscriber count
        loadSubscriberCount(mosqueId);
    }

    // ==================== Broadcasts ====================

    /**
     * Loads broadcasts and starts real-time listening.
     */
    public void loadBroadcasts(String mosqueId) {
        broadcastsListenerKey = firestoreService.addBroadcastsListener(mosqueId,
                new FirestoreService.OnBroadcastsLoadedListener() {
                    @Override
                    public void onBroadcastsLoaded(List<LiveBroadcast> broadcastList) {
                        broadcasts.setValue(broadcastList);
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue(e.getMessage());
                    }
                });
    }

    // ==================== Subscription ====================

    /**
     * Subscribes the current user to the mosque.
     */
    public void subscribeTo(String mosqueId) {
        firestoreService.subscribeToMosque(mosqueId,
                new FirestoreService.OnOperationCompleteListener() {
                    @Override
                    public void onSuccess() {
                        isSubscribed.setValue(true);
                        successMessage.setValue("Subscribed to mosque notifications");
                        loadSubscriberCount(mosqueId);
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue("Failed to subscribe: " + e.getMessage());
                    }
                });
    }

    /**
     * Unsubscribes the current user from the mosque.
     */
    public void unsubscribeFrom(String mosqueId) {
        firestoreService.unsubscribeFromMosque(mosqueId,
                new FirestoreService.OnOperationCompleteListener() {
                    @Override
                    public void onSuccess() {
                        isSubscribed.setValue(false);
                        successMessage.setValue("Unsubscribed from mosque notifications");
                        loadSubscriberCount(mosqueId);
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue("Failed to unsubscribe: " + e.getMessage());
                    }
                });
    }

    /**
     * Checks if the user is subscribed to the mosque.
     */
    private void checkSubscription(String mosqueId) {
        firestoreService.isSubscribed(mosqueId, task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot doc = task.getResult();
                isSubscribed.setValue(doc != null && doc.exists());
            }
        });
    }

    /**
     * Loads the subscriber count for the mosque.
     */
    private void loadSubscriberCount(String mosqueId) {
        firestoreService.getSubscriberCount(mosqueId, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                subscriberCount.setValue(task.getResult().size());
            }
        });
    }

    // ==================== Admin Operations ====================

    /**
     * Updates prayer times for the mosque (admin only).
     */
    public void updatePrayerTimes(String mosqueId, java.util.Map<String, String> prayerTimes) {
        isLoading.setValue(true);
        firestoreService.updatePrayerTimes(mosqueId, prayerTimes,
                new FirestoreService.OnOperationCompleteListener() {
                    @Override
                    public void onSuccess() {
                        isLoading.setValue(false);
                        successMessage.setValue("Prayer times updated successfully");
                    }

                    @Override
                    public void onError(Exception e) {
                        isLoading.setValue(false);
                        errorMessage.setValue("Failed to update: " + e.getMessage());
                    }
                });
    }

    /**
     * Sets the mosque to live broadcasting mode (admin only).
     */
    public void goLive(String mosqueId, String prayer, String newTime, String message) {
        firestoreService.setLiveOverride(mosqueId, prayer, newTime, message,
                new FirestoreService.OnOperationCompleteListener() {
                    @Override
                    public void onSuccess() {
                        successMessage.setValue("Live broadcast started!");
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue("Failed to go live: " + e.getMessage());
                    }
                });
    }

    /**
     * Stops live broadcasting (admin only).
     */
    public void stopLive(String mosqueId) {
        firestoreService.clearLiveOverride(mosqueId,
                new FirestoreService.OnOperationCompleteListener() {
                    @Override
                    public void onSuccess() {
                        successMessage.setValue("Live broadcast stopped");
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue("Failed to stop live: " + e.getMessage());
                    }
                });
    }

    /**
     * Pushes a broadcast to the mosque.
     */
    public void pushBroadcast(String mosqueId, LiveBroadcast broadcast) {
        firestoreService.pushBroadcast(mosqueId, broadcast,
                new FirestoreService.OnOperationCompleteListener() {
                    @Override
                    public void onSuccess() {
                        successMessage.setValue("Broadcast sent!");
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue("Failed to send broadcast: " + e.getMessage());
                    }
                });
    }

    // ==================== Cleanup ====================

    private void removeListeners() {
        if (mosqueListenerKey != null) {
            firestoreService.removeListener(mosqueListenerKey);
            mosqueListenerKey = null;
        }
        if (broadcastsListenerKey != null) {
            firestoreService.removeListener(broadcastsListenerKey);
            broadcastsListenerKey = null;
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        removeListeners();
    }
}
