package com.namazwaqt.live.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.switchmaterial.SwitchMaterial;

import com.namazwaqt.live.R;
import com.namazwaqt.live.adapters.PrayerTimeAdapter;
import com.namazwaqt.live.models.Mosque;
import com.namazwaqt.live.models.PrayerTime;
import com.namazwaqt.live.services.PrayerCalculationService;
import com.namazwaqt.live.utils.TimeFormatter;
import com.namazwaqt.live.viewmodels.MosqueViewModel;

/**
 * MosqueDetailActivity — Full detail screen for a mosque.
 * Shows prayer timetable, live broadcast banner, subscribe toggle,
 * and directions button.
 */
public class MosqueDetailActivity extends AppCompatActivity {

    private MosqueViewModel viewModel;
    private PrayerTimeAdapter prayerAdapter;
    private PrayerCalculationService prayerService;

    // Views
    private TextView tvMosqueName, tvAddress, tvHijriDate, tvNextPrayer, tvCountdown;
    private TextView tvLiveBanner, tvVerified;
    private ImageView ivMosqueHeader;
    private RecyclerView rvPrayerTimes;
    private Button btnDirections, btnDigitalBoard;
    private SwitchMaterial switchSubscribe;
    private LinearLayout layoutLiveBanner;

    private String mosqueId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mosque_detail);

        // Get mosque ID from intent
        mosqueId = getIntent().getStringExtra("mosqueId");
        if (mosqueId == null) {
            Toast.makeText(this, "Mosque not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize
        viewModel = new ViewModelProvider(this).get(MosqueViewModel.class);
        prayerService = new PrayerCalculationService();
        prayerAdapter = new PrayerTimeAdapter();

        initViews();
        setupListeners();
        observeViewModel();

        // Load mosque data
        viewModel.loadMosque(mosqueId);
    }

    private void initViews() {
        tvMosqueName = findViewById(R.id.tv_mosque_name);
        tvAddress = findViewById(R.id.tv_address);
        tvHijriDate = findViewById(R.id.tv_hijri_date);
        tvNextPrayer = findViewById(R.id.tv_next_prayer);
        tvCountdown = findViewById(R.id.tv_countdown);
        tvLiveBanner = findViewById(R.id.tv_live_banner);
        tvVerified = findViewById(R.id.tv_verified);
        ivMosqueHeader = findViewById(R.id.iv_mosque_header);
        rvPrayerTimes = findViewById(R.id.rv_prayer_times);
        btnDirections = findViewById(R.id.btn_directions);
        btnDigitalBoard = findViewById(R.id.btn_digital_board);
        switchSubscribe = findViewById(R.id.switch_subscribe);
        layoutLiveBanner = findViewById(R.id.layout_live_banner);

        // Hijri date
        if (tvHijriDate != null) {
            tvHijriDate.setText(TimeFormatter.getHijriDateEnglish());
        }

        // Prayer RecyclerView
        rvPrayerTimes.setLayoutManager(new LinearLayoutManager(this));
        rvPrayerTimes.setAdapter(prayerAdapter);

        // Back button
        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }

    private void setupListeners() {
        btnDirections.setOnClickListener(v -> {
            Mosque mosque = viewModel.getMosque().getValue();
            if (mosque != null) {
                openDirections(mosque);
            }
        });

        if (btnDigitalBoard != null) {
            btnDigitalBoard.setOnClickListener(v -> {
                Intent intent = new Intent(this, DigitalBoardActivity.class);
                intent.putExtra("mosqueId", mosqueId);
                startActivity(intent);
            });
        }

        switchSubscribe.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                viewModel.subscribeTo(mosqueId);
            } else {
                viewModel.unsubscribeFrom(mosqueId);
            }
        });
    }

    private void observeViewModel() {
        viewModel.getMosque().observe(this, mosque -> {
            if (mosque == null)
                return;
            updateUI(mosque);
        });

        viewModel.getIsSubscribed().observe(this, subscribed -> {
            if (switchSubscribe != null) {
                switchSubscribe.setOnCheckedChangeListener(null);
                switchSubscribe.setChecked(subscribed);
                switchSubscribe.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked)
                        viewModel.subscribeTo(mosqueId);
                    else
                        viewModel.unsubscribeFrom(mosqueId);
                });
            }
        });

        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getSuccessMessage().observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateUI(Mosque mosque) {
        tvMosqueName.setText(mosque.getName());
        tvAddress.setText(mosque.getAddress());

        // Verified badge
        if (tvVerified != null) {
            tvVerified.setVisibility(mosque.isVerified() ? View.VISIBLE : View.GONE);
        }

        // Prayer times
        if (mosque.getPrayerTimes() != null) {
            PrayerTime prayerTime = PrayerTime.fromMap(mosque.getPrayerTimes());
            prayerService.setCalculationMethod(mosque.getCalculationMethod());
            prayerService.setMadhab(mosque.getMadhab());
            prayerService.calculateForLocation(mosque.getLatitude(), mosque.getLongitude());

            String nextPrayerName = prayerService.getNextPrayerName();
            prayerAdapter.setPrayerTimes(prayerTime, nextPrayerName);

            tvNextPrayer.setText(nextPrayerName + " • " + prayerService.getNextPrayerTime());
            tvCountdown.setText("in " + prayerService.getShortCountdown());
        }

        // Live broadcast banner
        if (mosque.isLiveOverrideActive()) {
            layoutLiveBanner.setVisibility(View.VISIBLE);
            String liveMsg = "🔴 LIVE: " + mosque.getLiveOverridePrayer() +
                    " delayed to " + mosque.getLiveOverrideNewTime();
            if (mosque.getLiveOverrideMessage() != null) {
                liveMsg += " — " + mosque.getLiveOverrideMessage();
            }
            tvLiveBanner.setText(liveMsg);
        } else {
            layoutLiveBanner.setVisibility(View.GONE);
        }
    }

    private void openDirections(Mosque mosque) {
        try {
            String uri = "google.navigation:q=" + mosque.getLatitude() + "," + mosque.getLongitude();
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            intent.setPackage("com.google.android.apps.maps");
            startActivity(intent);
        } catch (Exception e) {
            String url = "https://www.google.com/maps/dir/?api=1&destination=" +
                    mosque.getLatitude() + "," + mosque.getLongitude();
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        }
    }
}
