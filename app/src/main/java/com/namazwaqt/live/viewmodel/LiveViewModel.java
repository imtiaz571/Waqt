package com.namazwaqt.live.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.namazwaqt.live.model.Mosque;
import com.namazwaqt.live.repository.LiveRepository;

import java.util.List;

public class LiveViewModel extends AndroidViewModel {

    private final LiveRepository repository;
    private final MutableLiveData<Mosque> currentlyPlaying = new MutableLiveData<>();

    public LiveViewModel(@NonNull Application application) {
        super(application);
        repository = new LiveRepository();
    }

    public LiveData<List<Mosque>> getLiveStreams() {
        return repository.getLiveStreams();
    }

    public LiveData<Boolean> getIsLoading() {
        return repository.getIsLoading();
    }

    public LiveData<Mosque> getCurrentlyPlaying() {
        return currentlyPlaying;
    }

    public void loadLiveStreams() {
        repository.fetchLiveStreams();
    }

    public void setCurrentlyPlaying(Mosque mosque) {
        currentlyPlaying.setValue(mosque);
    }

    public void stopPlaying() {
        currentlyPlaying.setValue(null);
    }
}
