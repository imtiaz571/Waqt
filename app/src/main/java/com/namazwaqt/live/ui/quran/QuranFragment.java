package com.namazwaqt.live.ui.quran;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.api.QuranApiService;
import com.namazwaqt.live.model.quran.Surah;
import com.namazwaqt.live.model.quran.SurahListResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class QuranFragment extends Fragment implements SurahAdapter.OnSurahClickListener {

    private static final String TAG = "QuranFragment";
    private static final String BASE_URL = "http://api.alquran.cloud/";

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView textError;
    private EditText searchInput;
    private SurahAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_quran, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recycler_surahs);
        progressBar = view.findViewById(R.id.progress_bar);
        textError = view.findViewById(R.id.text_error);
        searchInput = view.findViewById(R.id.search_input);

        adapter = new SurahAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        // Search filtering
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        fetchSurahs();
    }

    private void fetchSurahs() {
        progressBar.setVisibility(View.VISIBLE);
        textError.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        QuranApiService service = retrofit.create(QuranApiService.class);

        service.getAllSurahs().enqueue(new Callback<SurahListResponse>() {
            @Override
            public void onResponse(Call<SurahListResponse> call, Response<SurahListResponse> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    recyclerView.setVisibility(View.VISIBLE);
                    adapter.setSurahList(response.body().getData());
                } else {
                    showError("Failed to load Surahs. Please try again.");
                }
            }

            @Override
            public void onFailure(Call<SurahListResponse> call, Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Error fetching surahs", t);
                showError("Network error. Please check your connection.");
            }
        });
    }

    private void showError(String message) {
        textError.setVisibility(View.VISIBLE);
        textError.setText(message);
    }

    @Override
    public void onSurahClick(Surah surah) {
        Bundle args = new Bundle();
        args.putInt("surah_number", surah.getNumber());
        args.putString("surah_name", surah.getEnglishName());
        args.putString("surah_arabic_name", surah.getName());
        args.putString("surah_translation", surah.getEnglishNameTranslation());
        args.putInt("surah_ayah_count", surah.getNumberOfAyahs());
        args.putString("surah_revelation", surah.getRevelationType());
        Navigation.findNavController(requireView()).navigate(R.id.action_quran_to_surah_read, args);
    }
}
