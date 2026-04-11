package com.namazwaqt.live.repository

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.firestore.FirebaseFirestore
import com.namazwaqt.live.model.Mosque
import com.namazwaqt.live.utils.Constants

class LiveRepository {

    private val _liveStreamsLiveData = MutableLiveData<List<Mosque>>()
    val liveStreamsLiveData: LiveData<List<Mosque>> = _liveStreamsLiveData

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun fetchLiveStreams() {
        _isLoading.postValue(true)

        firestore.collection(Constants.COLLECTION_MOSQUES)
            .whereNotEqualTo("streamUrl", "")
            .get()
            .addOnSuccessListener { querySnapshot ->
                val mosques = mutableListOf<Mosque>()
                for (doc in querySnapshot) {
                    val mosque = doc.toObject(Mosque::class.java).apply {
                        id = doc.id
                    }

                    // Only include mosques with a stream URL
                    if (!mosque.streamUrl.isNullOrEmpty()) {
                        mosque.isLive = true
                        mosques.add(mosque)
                    }
                }
                _liveStreamsLiveData.postValue(mosques)
                _isLoading.postValue(false)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error fetching live streams", e)
                _liveStreamsLiveData.postValue(emptyList())
                _isLoading.postValue(false)
            }
    }

    companion object {
        private const val TAG = "LiveRepository"
    }
}
