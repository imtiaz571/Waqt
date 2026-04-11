package com.namazwaqt.live.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.namazwaqt.live.model.Mosque;
import com.namazwaqt.live.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class LiveRepository {

    private static final String TAG = "LiveRepository";

    private final MutableLiveData<List<Mosque>> liveStreamsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final FirebaseFirestore firestore;

    public LiveRepository() {
        firestore = FirebaseFirestore.getInstance();
    }

    public LiveData<List<Mosque>> getLiveStreams() {
        return liveStreamsLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public void fetchLiveStreams() {
        isLoading.postValue(true);

        firestore.collection(Constants.COLLECTION_MOSQUES)
                .whereNotEqualTo("streamUrl", "")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Mosque> mosques = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        Mosque mosque = doc.toObject(Mosque.class);
                        mosque.setId(doc.getId());

                        // Only include mosques with a stream URL
                        if (mosque.getStreamUrl() != null && !mosque.getStreamUrl().isEmpty()) {
                            mosque.setLive(true);
                            mosques.add(mosque);
                        }
                    }
                    liveStreamsLiveData.postValue(mosques);
                    isLoading.postValue(false);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching live streams", e);
                    liveStreamsLiveData.postValue(new ArrayList<>());
                    isLoading.postValue(false);
                });
    }
}
