package com.namazwaqt.live.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.adapters.MosqueListAdapter;
import com.namazwaqt.live.activities.MosqueDetailActivity;
import com.namazwaqt.live.viewmodels.MapViewModel;

import android.content.Intent;

/**
 * PrayerListFragment — Horizontal mosque card carousel.
 * Shows nearby mosques as scrollable cards with prayer info.
 */
public class PrayerListFragment extends Fragment {

    private MapViewModel mapViewModel;
    private MosqueListAdapter adapter;
    private RecyclerView rvMosques;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mapViewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_prayer_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvMosques = view.findViewById(R.id.rv_mosques);
        adapter = new MosqueListAdapter(mosque -> {
            Intent intent = new Intent(requireContext(), MosqueDetailActivity.class);
            intent.putExtra("mosqueId", mosque.getMosqueId());
            startActivity(intent);
        });

        rvMosques.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvMosques.setAdapter(adapter);

        // Observe mosques
        mapViewModel.getNearbyMosques().observe(getViewLifecycleOwner(), mosques -> {
            if (mosques != null) {
                adapter.setMosques(mosques);
            }
        });
    }
}
