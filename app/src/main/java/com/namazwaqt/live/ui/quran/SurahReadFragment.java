package com.namazwaqt.live.ui.quran;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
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
import com.namazwaqt.live.model.quran.SurahDetailResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SurahReadFragment extends Fragment {

    private static final String TAG = "SurahReadFragment";
    private static final String BASE_URL = "http://api.alquran.cloud/";

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView textSurahName;
    private TextView textSurahArabic;
    private TextView textSurahInfo;
    private TextView textBismillah;
    private ImageButton btnBack;
    private AyahAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_surah_read, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recycler_ayahs);
        progressBar = view.findViewById(R.id.progress_bar);
        textSurahName = view.findViewById(R.id.text_surah_name);
        textSurahArabic = view.findViewById(R.id.text_surah_arabic);
        textSurahInfo = view.findViewById(R.id.text_surah_info);
        textBismillah = view.findViewById(R.id.text_bismillah);
        btnBack = view.findViewById(R.id.btn_back);

        adapter = new AyahAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        // Extract the surah args
        Bundle args = getArguments();
        if (args != null) {
            int surahNumber = args.getInt("surah_number", 1);
            String name = args.getString("surah_name", "");
            String arabicName = args.getString("surah_arabic_name", "");
            String translation = args.getString("surah_translation", "");
            int ayahCount = args.getInt("surah_ayah_count", 0);
            String revelation = args.getString("surah_revelation", "");

            textSurahName.setText(name);
            textSurahArabic.setText(arabicName);
            textSurahInfo.setText(translation + " • " + ayahCount + " Ayahs • " + revelation);

            // Hide Bismillah for Surah At-Tawbah (9) as it doesn't start with Bismillah
            if (surahNumber == 9) {
                textBismillah.setVisibility(View.GONE);
            }

            fetchAyahs(surahNumber);
        }
    }

    private void fetchAyahs(int surahNumber) {
        progressBar.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        QuranApiService service = retrofit.create(QuranApiService.class);

        service.getSurah(surahNumber).enqueue(new Callback<SurahDetailResponse>() {
            @Override
            public void onResponse(Call<SurahDetailResponse> call, Response<SurahDetailResponse> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    Surah surah = response.body().getData();
                    if (surah != null && surah.getAyahs() != null) {
                        recyclerView.setVisibility(View.VISIBLE);
                        adapter.setAyahList(surah.getAyahs());
                    }
                }
            }

            @Override
            public void onFailure(Call<SurahDetailResponse> call, Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Error fetching ayahs", t);
            }
        });
    }
}
