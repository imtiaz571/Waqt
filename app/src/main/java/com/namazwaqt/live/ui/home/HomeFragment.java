package com.namazwaqt.live.ui.home;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.namazwaqt.live.R;
import com.namazwaqt.live.utils.Constants;
import com.namazwaqt.live.viewmodel.PrayerTimesViewModel;
import com.namazwaqt.live.viewmodel.MosqueViewModel;
import com.batoulapps.adhan.Madhab;
import com.namazwaqt.live.model.Mosque;
import com.namazwaqt.live.model.PrayerTime;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.google.android.material.button.MaterialButton;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;

public class HomeFragment extends Fragment {

    private PrayerTimesViewModel viewModel;
    private MosqueViewModel mosqueViewModel;
    private PrayerTimeAdapter adapter;
    private FusedLocationProviderClient fusedLocationClient;
    private List<PrayerTime> currentPrayerTimes;

    private TextView textDate;
    private TextView textLocation;
    private TextView textNextPrayerName;
    private TextView textNextPrayerTime;
    private TextView textCountdown;
    private TextView textCalcMethod;
    private TextView textMadhab;
    private TextView textNearestMosque;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PrayerTimesViewModel.class);
        mosqueViewModel = new ViewModelProvider(this).get(MosqueViewModel.class);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        textDate = view.findViewById(R.id.text_date);
        textLocation = view.findViewById(R.id.text_location);
        textNextPrayerName = view.findViewById(R.id.text_next_prayer_name);
        textNextPrayerTime = view.findViewById(R.id.text_next_prayer_time);
        textCountdown = view.findViewById(R.id.text_countdown);
        textCalcMethod = view.findViewById(R.id.text_calc_method);
        textMadhab = view.findViewById(R.id.text_madhab);
        textNearestMosque = view.findViewById(R.id.text_nearest_mosque);

        RecyclerView recyclerView = view.findViewById(R.id.recycler_prayer_times);
        adapter = new PrayerTimeAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        adapter.setOnItemClickListener(this::showTimeCorrectionDialog);

        MaterialButton btnAiJamaat = view.findViewById(R.id.btn_ai_jamaat);
        btnAiJamaat.setOnClickListener(v -> fetchLocationAndUseAI());

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            btnAiJamaat.setEnabled(!isLoading);
            btnAiJamaat.setText(isLoading ? "Fetching from AI..." : "Get Jamaat Times (Free AI)");
        });

        // Set date
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.ENGLISH);
        textDate.setText(dateFormat.format(new Date()));

        // Observe prayer times
        viewModel.getPrayerTimes().observe(getViewLifecycleOwner(), prayerTimes -> {
            currentPrayerTimes = prayerTimes;
            applyJamaatTimesIfAvailable();
        });

        // Observe nearest mosques
        mosqueViewModel.getMosques().observe(getViewLifecycleOwner(), mosques -> {
            applyJamaatTimesIfAvailable();
        });

        // Observe next prayer
        viewModel.getNextPrayer().observe(getViewLifecycleOwner(), nextPrayer -> {
            if (nextPrayer != null) {
                textNextPrayerName.setText(nextPrayer.getName());
                textNextPrayerTime.setText(nextPrayer.getTime());
            }
        });

        // Observe countdown
        viewModel.getCountdown().observe(getViewLifecycleOwner(), millis -> {
            if (millis != null && millis > 0) {
                long hours = millis / (1000 * 60 * 60);
                long minutes = (millis % (1000 * 60 * 60)) / (1000 * 60);
                long seconds = (millis % (1000 * 60)) / 1000;
                textCountdown.setText(String.format(Locale.ENGLISH, "%02d:%02d:%02d", hours, minutes, seconds));
            }
        });

        // Observation for calculation method
        viewModel.getCalculationMethodName().observe(getViewLifecycleOwner(), method -> {
            textCalcMethod.setText(method);
        });

        // Observation for madhab
        viewModel.getSelectedMadhab().observe(getViewLifecycleOwner(), madhab -> {
            textMadhab.setText(madhab == Madhab.HANAFI ? "Hanafi" : "Standard");
        });

        // Click listeners
        textCalcMethod.setOnClickListener(v -> showMethodPicker());
        textMadhab.setOnClickListener(v -> showMadhabPicker());

        // Get location and calculate prayer times
        fetchLocationAndCalculate();
    }

    private void fetchLocationAndCalculate() {
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, Constants.REQUEST_LOCATION_PERMISSION);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                textLocation.setText(String.format(Locale.ENGLISH,
                        "%.4f°N, %.4f°E", location.getLatitude(), location.getLongitude()));
                viewModel.loadPrayerTimes(location.getLatitude(), location.getLongitude());
                mosqueViewModel.loadNearbyMosques(location.getLatitude(), location.getLongitude());
            } else {
                // Default to Mecca if location unavailable
                textLocation.setText("Location unavailable — using default");
                viewModel.loadPrayerTimes(21.4225, 39.8262);
            }
        });
    }

    private void showMethodPicker() {
        String[] methods = {"Muslim World League", "ISNA", "Egyptian", "Karachi",
                "Umm Al-Qura", "Dubai", "Kuwait", "Qatar", "Singapore", "Tehran", "Turkey"};

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.calculation_method)
                .setItems(methods, (dialog, which) -> {
                    viewModel.setCalculationMethod(methods[which]);
                    fetchLocationAndCalculate();
                })
                .show();
    }

    private void showMadhabPicker() {
        String[] madhabs = {"Standard (Shafi/others)", "Hanafi"};
        Madhab[] values = {Madhab.SHAFI, Madhab.HANAFI};

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Madhab (Asr shadow)")
                .setItems(madhabs, (dialog, which) -> {
                    viewModel.setMadhab(values[which]);
                    fetchLocationAndCalculate();
                })
                .show();
    }

    private void fetchLocationAndUseAI() {
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, Constants.REQUEST_LOCATION_PERMISSION);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                try {
                    android.location.Geocoder geocoder = new android.location.Geocoder(requireContext(), Locale.ENGLISH);
                    List<android.location.Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        String city = addresses.get(0).getLocality();
                        String country = addresses.get(0).getCountryName();
                        String locationName = (city != null ? city + ", " : "") + country;
                        if (locationName.isEmpty()) locationName = "Unknown Location";
                        viewModel.loadJamaatTimesFromAI(location.getLatitude(), location.getLongitude(), locationName);
                    } else {
                        viewModel.loadJamaatTimesFromAI(location.getLatitude(), location.getLongitude(), "Unknown Location");
                    }
                    mosqueViewModel.loadNearbyMosques(location.getLatitude(), location.getLongitude());
                } catch (Exception e) {
                    String coords = String.format(Locale.ENGLISH, "%.4f, %.4f", location.getLatitude(), location.getLongitude());
                    viewModel.loadJamaatTimesFromAI(location.getLatitude(), location.getLongitude(), coords);
                }
            } else {
                viewModel.loadJamaatTimesFromAI(21.4225, 39.8262, "Mecca, Saudi Arabia");
            }
        });
    }

    private void showTimeCorrectionDialog(PrayerTime pt) {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(requireContext(), (view, hourOfDay, minute) -> {
            Calendar select = Calendar.getInstance();
            select.set(Calendar.HOUR_OF_DAY, hourOfDay);
            select.set(Calendar.MINUTE, minute);
            
            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
            String manualTime = sdf.format(select.getTime());
            
            saveManualJamaatTime(pt.getName(), manualTime);
            applyJamaatTimesIfAvailable();
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
    }

    private void saveManualJamaatTime(String prayerName, String time) {
        SharedPreferences prefs = requireContext().getSharedPreferences(Constants.PREFS_NAME, 0);
        String locationKey = textLocation.getText().toString().replaceAll("[^a-zA-Z0-9]", "");
        prefs.edit().putString("manual_jamat_" + locationKey + "_" + prayerName, time).apply();
    }

    private String getManualJamaatTime(String prayerName) {
        SharedPreferences prefs = requireContext().getSharedPreferences(Constants.PREFS_NAME, 0);
        String locationKey = textLocation.getText().toString().replaceAll("[^a-zA-Z0-9]", "");
        return prefs.getString("manual_jamat_" + locationKey + "_" + prayerName, null);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocationAndCalculate();
            } else {
                // Use default location
                viewModel.loadPrayerTimes(21.4225, 39.8262);
            }
        }
    }

    private void applyJamaatTimesIfAvailable() {
        if (currentPrayerTimes == null) return;

        String currentMethod = viewModel.getCalculationMethodName().getValue();
        boolean isAiMode = "Free AI (Jamaat)".equals(currentMethod);

        List<Mosque> mosques = mosqueViewModel.getMosques().getValue();
        Mosque nearestWithJamaat = null;

        if (mosques != null) {
            for (Mosque m : mosques) {
                if ((m.getFajrJamaat() != null && !m.getFajrJamaat().isEmpty()) ||
                    (m.getDhuhrJamaat() != null && !m.getDhuhrJamaat().isEmpty()) ||
                    (m.getAsrJamaat() != null && !m.getAsrJamaat().isEmpty()) ||
                    (m.getMaghribJamaat() != null && !m.getMaghribJamaat().isEmpty()) ||
                    (m.getIshaJamaat() != null && !m.getIshaJamaat().isEmpty())) {
                    nearestWithJamaat = m;
                    break;
                }
            }
        }

        if (nearestWithJamaat != null) {
            textNearestMosque.setVisibility(View.VISIBLE);
            textNearestMosque.setText("Jamaat Times from: " + nearestWithJamaat.getName() + " (" + nearestWithJamaat.getFormattedDistance() + ")");
            for (PrayerTime pt : currentPrayerTimes) {
                String name = pt.getName().toLowerCase();
                String jamat = null;
                if (name.contains("fajr")) jamat = nearestWithJamaat.getFajrJamaat();
                else if (name.contains("dhuhr")) jamat = nearestWithJamaat.getDhuhrJamaat();
                else if (name.contains("asr")) jamat = nearestWithJamaat.getAsrJamaat();
                else if (name.contains("maghrib")) jamat = nearestWithJamaat.getMaghribJamaat();
                else if (name.contains("isha")) jamat = nearestWithJamaat.getIshaJamaat();
                else if (name.contains("jummah") || name.contains("juma")) jamat = nearestWithJamaat.getJummahJamaat();
                
                if (jamat != null && !jamat.isEmpty()) {
                    pt.setJamaatTime(jamat);
                }
                
                // --- MANUAL OVERRIDE (HIGHEST PRIORITY) ---
                String manual = getManualJamaatTime(pt.getName());
                if (manual != null) {
                    pt.setJamaatTime(manual);
                    pt.setManual(true);
                } else {
                    pt.setManual(false);
                }
            }
        } else {
            textNearestMosque.setVisibility(View.GONE);
            if (!isAiMode) {
                for (PrayerTime pt : currentPrayerTimes) {
                    pt.setJamaatTime(null);
                }
            }
        }

        adapter.setPrayerTimes(currentPrayerTimes);
    }
}
