package com.namazwaqt.live.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.namazwaqt.live.R;
import com.namazwaqt.live.adapters.PrayerTimeAdapter;
import com.namazwaqt.live.models.LiveBroadcast;
import com.namazwaqt.live.models.Mosque;
import com.namazwaqt.live.models.PrayerTime;
import com.namazwaqt.live.services.PrayerCalculationService;
import com.namazwaqt.live.utils.TimeFormatter;
import com.namazwaqt.live.viewmodels.MosqueViewModel;

import java.util.List;

/**
 * DigitalBoardActivity — Full-screen TV/monitor display board.
 * 
 * Designed for mosque TV screens with:
 * - Black background with gold/green color scheme
 * - Large digital clock (updates every second)
 * - Hijri + Gregorian dates
 * - Prayer times table with highlighted next prayer
 * - Countdown timer to next prayer
 * - Scrolling announcement ticker
 * - Live broadcast flashing banner
 * - Always-on screen (FLAG_KEEP_SCREEN_ON)
 * - Real-time updates from Firebase
 */
public class DigitalBoardActivity extends AppCompatActivity {

    private MosqueViewModel viewModel;
    private PrayerCalculationService prayerService;
    private PrayerTimeAdapter prayerAdapter;

    // Handler for clock and countdown updates
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Views
    private TextView tvBismillah, tvMosqueName;
    private TextView tvClock, tvHijriDate, tvGregorianDate;
    private TextView tvNextPrayerLabel, tvCountdown;
    private TextView tvLiveBanner, tvTicker;
    private RecyclerView rvPrayerTimes;
    private LinearLayout layoutLiveBanner;

    private String mosqueId;

    // Update runnables
    private final Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 1000); // Update every second
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Keep screen always ON
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // Full screen immersive mode
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        setContentView(R.layout.activity_digital_board);

        // Get mosque ID
        mosqueId = getIntent().getStringExtra("mosqueId");
        if (mosqueId == null) {
            finish();
            return;
        }

        // Initialize
        viewModel = new ViewModelProvider(this).get(MosqueViewModel.class);
        prayerService = new PrayerCalculationService();
        prayerAdapter = new PrayerTimeAdapter(true); // Dark theme

        initViews();
        observeViewModel();

        // Load mosque data
        viewModel.loadMosque(mosqueId);

        // Start clock
        handler.post(clockRunnable);
    }

    private void initViews() {
        tvBismillah = findViewById(R.id.tv_bismillah);
        tvMosqueName = findViewById(R.id.tv_mosque_name);
        tvClock = findViewById(R.id.tv_clock);
        tvHijriDate = findViewById(R.id.tv_hijri_date);
        tvGregorianDate = findViewById(R.id.tv_gregorian_date);
        tvNextPrayerLabel = findViewById(R.id.tv_next_prayer_label);
        tvCountdown = findViewById(R.id.tv_countdown);
        tvLiveBanner = findViewById(R.id.tv_live_banner);
        tvTicker = findViewById(R.id.tv_ticker);
        rvPrayerTimes = findViewById(R.id.rv_prayer_times);
        layoutLiveBanner = findViewById(R.id.layout_live_banner);

        // Set dates
        if (tvHijriDate != null)
            tvHijriDate.setText(TimeFormatter.getHijriDateArabic());
        if (tvGregorianDate != null)
            tvGregorianDate.setText(TimeFormatter.getGregorianDateFull());

        // Prayer times RecyclerView
        rvPrayerTimes.setLayoutManager(new LinearLayoutManager(this));
        rvPrayerTimes.setAdapter(prayerAdapter);
    }

    private void observeViewModel() {
        viewModel.getMosque().observe(this, mosque -> {
            if (mosque == null)
                return;
            updateBoardUI(mosque);
        });

        viewModel.getBroadcasts().observe(this, broadcasts -> {
            updateTicker(broadcasts);
        });
    }

    /**
     * Updates the entire board UI with mosque data.
     */
    private void updateBoardUI(Mosque mosque) {
        // Mosque name
        tvMosqueName.setText(mosque.getName());

        // Configure prayer service
        prayerService.setCalculationMethod(mosque.getCalculationMethod());
        prayerService.setMadhab(mosque.getMadhab());
        prayerService.calculateForLocation(mosque.getLatitude(), mosque.getLongitude());

        // Prayer times table
        if (mosque.getPrayerTimes() != null) {
            PrayerTime prayerTime = PrayerTime.fromMap(mosque.getPrayerTimes());
            String nextPrayerName = prayerService.getNextPrayerName();
            prayerAdapter.setPrayerTimes(prayerTime, nextPrayerName);

            // Next prayer label
            if (tvNextPrayerLabel != null) {
                tvNextPrayerLabel.setText(nextPrayerName + " in");
            }
        }

        // Live broadcast banner
        if (mosque.isLiveOverrideActive()) {
            layoutLiveBanner.setVisibility(View.VISIBLE);
            String msg = "⚡ LIVE UPDATE: ";
            if (mosque.getLiveOverridePrayer() != null) {
                msg += capitalize(mosque.getLiveOverridePrayer()) + " → " +
                        mosque.getLiveOverrideNewTime();
            }
            if (mosque.getLiveOverrideMessage() != null) {
                msg += " — " + mosque.getLiveOverrideMessage();
            }
            tvLiveBanner.setText(msg);

            // Flashing animation
            startFlashingAnimation(tvLiveBanner);
        } else {
            layoutLiveBanner.setVisibility(View.GONE);
        }
    }

    /**
     * Updates the clock and countdown every second.
     */
    private void updateClock() {
        // Update digital clock
        if (tvClock != null) {
            tvClock.setText(TimeFormatter.getCurrentTimeFormatted());
        }

        // Update countdown
        if (tvCountdown != null && prayerService != null) {
            prayerService.recalculate();
            tvCountdown.setText(prayerService.getFormattedCountdown());
        }
    }

    /**
     * Updates the scrolling ticker with broadcast announcements.
     */
    private void updateTicker(List<LiveBroadcast> broadcasts) {
        if (tvTicker == null || broadcasts == null || broadcasts.isEmpty()) {
            if (tvTicker != null)
                tvTicker.setVisibility(View.GONE);
            return;
        }

        StringBuilder tickerText = new StringBuilder();
        for (LiveBroadcast broadcast : broadcasts) {
            if (!broadcast.isExpired()) {
                tickerText.append("  ★  ").append(broadcast.getDisplayText());
            }
        }

        if (tickerText.length() > 0) {
            tvTicker.setVisibility(View.VISIBLE);
            tvTicker.setText(tickerText.toString());
            tvTicker.setSelected(true); // Enable marquee scrolling
        } else {
            tvTicker.setVisibility(View.GONE);
        }
    }

    /**
     * Starts a flashing animation on a view (for live banner).
     */
    private void startFlashingAnimation(View view) {
        AlphaAnimation flash = new AlphaAnimation(1.0f, 0.3f);
        flash.setDuration(800);
        flash.setRepeatMode(Animation.REVERSE);
        flash.setRepeatCount(Animation.INFINITE);
        view.startAnimation(flash);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty())
            return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(clockRunnable);
    }
}
