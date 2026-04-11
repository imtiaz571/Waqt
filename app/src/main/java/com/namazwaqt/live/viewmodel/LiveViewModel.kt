package com.namazwaqt.live.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.namazwaqt.live.model.Mosque
import com.namazwaqt.live.repository.LiveRepository

class LiveViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LiveRepository()
    private val _currentlyPlaying = MutableLiveData<Mosque?>()
    val currentlyPlaying: LiveData<Mosque?> = _currentlyPlaying

    val liveStreams: LiveData<List<Mosque>>
        get() = repository.liveStreamsLiveData

    val isLoading: LiveData<Boolean>
        get() = repository.isLoading

    fun loadLiveStreams() {
        repository.fetchLiveStreams()
    }

    fun setCurrentlyPlaying(mosque: Mosque?) {
        _currentlyPlaying.value = mosque
    }

    fun stopPlaying() {
        _currentlyPlaying.value = null
    }
}
