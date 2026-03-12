package com.namazwaqt.live.activities;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import com.namazwaqt.live.R;
import com.namazwaqt.live.models.LiveBroadcast;
import com.namazwaqt.live.models.Mosque;
import com.namazwaqt.live.viewmodels.MosqueViewModel;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * AdminDashboardActivity — Mosque admin panel for managing prayer times
 * and live broadcasts. Only accessible to verified mosque admins.
 */
public class AdminDashboardActivity extends AppCompatActivity {

    private MosqueViewModel viewModel;
    private String mosqueId;

    // Prayer time edit fields
    private TextInputEditText etFajr, etSunrise, etDhuhr, etAsr, etMaghrib, etIsha, etJumuah;

    // Live broadcast
    private SwitchMaterial switchLive;
    private Spinner spinnerPrayer;
    private TextInputEditText etNewTime, etMessage, etAnnouncement;
    private Button btnPushBroadcast, btnAddAnnouncement, btnSaveTimes;

    // Info
    private TextView tvSubscriberCount, tvMosqueName;
    private RecyclerView rvBroadcastHistory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        mosqueId = getIntent().getStringExtra("mosqueId");

        viewModel = new ViewModelProvider(this).get(MosqueViewModel.class);

        initViews();
        setupListeners();
        observeViewModel();

        // Load mosque data — for now use first admin mosque
        if (mosqueId != null) {
            viewModel.loadMosque(mosqueId);
        }
    }

    private void initViews() {
        tvMosqueName = findViewById(R.id.tv_mosque_name);
        tvSubscriberCount = findViewById(R.id.tv_subscriber_count);

        // Prayer time fields
        etFajr = findViewById(R.id.et_fajr);
        etSunrise = findViewById(R.id.et_sunrise);
        etDhuhr = findViewById(R.id.et_dhuhr);
        etAsr = findViewById(R.id.et_asr);
        etMaghrib = findViewById(R.id.et_maghrib);
        etIsha = findViewById(R.id.et_isha);
        etJumuah = findViewById(R.id.et_jumuah);
        btnSaveTimes = findViewById(R.id.btn_save_times);

        // Live broadcast
        switchLive = findViewById(R.id.switch_live);
        spinnerPrayer = findViewById(R.id.spinner_prayer);
        etNewTime = findViewById(R.id.et_new_time);
        etMessage = findViewById(R.id.et_broadcast_message);
        btnPushBroadcast = findViewById(R.id.btn_push_broadcast);

        // Announcement
        etAnnouncement = findViewById(R.id.et_announcement);
        btnAddAnnouncement = findViewById(R.id.btn_add_announcement);

        // History
        rvBroadcastHistory = findViewById(R.id.rv_broadcast_history);
        if (rvBroadcastHistory != null) {
            rvBroadcastHistory.setLayoutManager(new LinearLayoutManager(this));
        }

        // Prayer spinner
        if (spinnerPrayer != null) {
            String[] prayers = { "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha" };
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, prayers);
            spinnerPrayer.setAdapter(adapter);
        }

        // Time picker for prayer fields
        setupTimePickers();

        // Back button
        View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null)
            btnBack.setOnClickListener(v -> finish());
    }

    private void setupTimePickers() {
        View.OnClickListener timePickerListener = v -> {
            TextInputEditText editText = (TextInputEditText) v;
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                String time = String.format(Locale.ENGLISH, "%02d:%02d", hourOfDay, minute);
                editText.setText(time);
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        };

        if (etFajr != null)
            etFajr.setOnClickListener(timePickerListener);
        if (etSunrise != null)
            etSunrise.setOnClickListener(timePickerListener);
        if (etDhuhr != null)
            etDhuhr.setOnClickListener(timePickerListener);
        if (etAsr != null)
            etAsr.setOnClickListener(timePickerListener);
        if (etMaghrib != null)
            etMaghrib.setOnClickListener(timePickerListener);
        if (etIsha != null)
            etIsha.setOnClickListener(timePickerListener);
        if (etJumuah != null)
            etJumuah.setOnClickListener(timePickerListener);
        if (etNewTime != null)
            etNewTime.setOnClickListener(timePickerListener);
    }

    private void setupListeners() {
        // Save prayer times
        btnSaveTimes.setOnClickListener(v -> savePrayerTimes());

        // Go Live toggle
        switchLive.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mosqueId == null)
                return;
            if (isChecked) {
                String prayer = spinnerPrayer.getSelectedItem().toString().toLowerCase();
                String newTime = etNewTime.getText() != null ? etNewTime.getText().toString() : "";
                String message = etMessage.getText() != null ? etMessage.getText().toString() : "";
                viewModel.goLive(mosqueId, prayer, newTime, message);
            } else {
                viewModel.stopLive(mosqueId);
            }
        });

        // Push broadcast
        btnPushBroadcast.setOnClickListener(v -> {
            if (mosqueId == null)
                return;
            String prayer = spinnerPrayer.getSelectedItem().toString().toLowerCase();
            String newTime = etNewTime.getText() != null ? etNewTime.getText().toString() : "";
            String message = etMessage.getText() != null ? etMessage.getText().toString() : "";

            LiveBroadcast broadcast = LiveBroadcast.createDelay(prayer, newTime, message);
            viewModel.pushBroadcast(mosqueId, broadcast);
        });

        // Add announcement
        if (btnAddAnnouncement != null) {
            btnAddAnnouncement.setOnClickListener(v -> {
                if (mosqueId == null)
                    return;
                String announcement = etAnnouncement.getText() != null ? etAnnouncement.getText().toString() : "";
                if (announcement.isEmpty()) {
                    Toast.makeText(this, "Enter an announcement", Toast.LENGTH_SHORT).show();
                    return;
                }

                LiveBroadcast broadcast = LiveBroadcast.createAnnouncement(announcement);
                viewModel.pushBroadcast(mosqueId, broadcast);
                etAnnouncement.setText("");
            });
        }
    }

    private void savePrayerTimes() {
        if (mosqueId == null)
            return;

        Map<String, String> times = new HashMap<>();
        times.put("fajr", getTextFrom(etFajr));
        times.put("sunrise", getTextFrom(etSunrise));
        times.put("dhuhr", getTextFrom(etDhuhr));
        times.put("asr", getTextFrom(etAsr));
        times.put("maghrib", getTextFrom(etMaghrib));
        times.put("isha", getTextFrom(etIsha));
        times.put("jumuah", getTextFrom(etJumuah));

        viewModel.updatePrayerTimes(mosqueId, times);
    }

    private void observeViewModel() {
        viewModel.getMosque().observe(this, mosque -> {
            if (mosque == null)
                return;
            mosqueId = mosque.getMosqueId();
            tvMosqueName.setText(mosque.getName());

            // Fill prayer time fields
            if (mosque.getPrayerTimes() != null) {
                setTextTo(etFajr, mosque.getPrayerTimeByName("fajr"));
                setTextTo(etSunrise, mosque.getPrayerTimeByName("sunrise"));
                setTextTo(etDhuhr, mosque.getPrayerTimeByName("dhuhr"));
                setTextTo(etAsr, mosque.getPrayerTimeByName("asr"));
                setTextTo(etMaghrib, mosque.getPrayerTimeByName("maghrib"));
                setTextTo(etIsha, mosque.getPrayerTimeByName("isha"));
                setTextTo(etJumuah, mosque.getPrayerTimeByName("jumuah"));
            }

            // Live switch state
            switchLive.setOnCheckedChangeListener(null);
            switchLive.setChecked(mosque.isLiveBroadcasting());
            switchLive.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    String prayer = spinnerPrayer.getSelectedItem().toString().toLowerCase();
                    String newTime = getTextFrom(etNewTime);
                    String message = getTextFrom(etMessage);
                    viewModel.goLive(mosqueId, prayer, newTime, message);
                } else {
                    viewModel.stopLive(mosqueId);
                }
            });
        });

        viewModel.getSubscriberCount().observe(this, count -> {
            if (tvSubscriberCount != null) {
                tvSubscriberCount.setText(count + " subscribers");
            }
        });

        viewModel.getSuccessMessage().observe(this, msg -> {
            if (msg != null)
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        });

        viewModel.getErrorMessage().observe(this, err -> {
            if (err != null)
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show();
        });
    }

    private String getTextFrom(TextInputEditText et) {
        return et != null && et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void setTextTo(TextInputEditText et, String value) {
        if (et != null && value != null)
            et.setText(value);
    }
}
