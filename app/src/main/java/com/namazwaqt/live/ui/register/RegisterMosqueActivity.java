package com.namazwaqt.live.ui.register;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.FirebaseFirestore;
import com.namazwaqt.live.R;
import com.namazwaqt.live.utils.Constants;

import java.util.HashMap;
import java.util.Map;

public class RegisterMosqueActivity extends AppCompatActivity {

    private TextInputEditText inputName, inputAddress, inputContact, inputStreamUrl, inputLat, inputLon;
    private TextInputEditText inputFajr, inputDhuhr, inputAsr, inputMaghrib, inputIsha, inputJummah;
    private TextInputLayout layoutName, layoutAddress;
    private MaterialButton btnSubmit, btnUseLocation;
    private ProgressBar progressBar;
    private FirebaseFirestore firestore;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register_mosque);

        firestore = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        inputName = findViewById(R.id.input_name);
        inputAddress = findViewById(R.id.input_address);
        inputContact = findViewById(R.id.input_contact);
        inputStreamUrl = findViewById(R.id.input_stream_url);
        inputLat = findViewById(R.id.input_lat);
        inputLon = findViewById(R.id.input_lon);

        inputFajr = findViewById(R.id.input_fajr);
        inputDhuhr = findViewById(R.id.input_dhuhr);
        inputAsr = findViewById(R.id.input_asr);
        inputMaghrib = findViewById(R.id.input_maghrib);
        inputIsha = findViewById(R.id.input_isha);
        inputJummah = findViewById(R.id.input_jummah);

        layoutName = findViewById(R.id.input_layout_name);
        layoutAddress = findViewById(R.id.input_layout_address);

        btnSubmit = findViewById(R.id.btn_submit);
        btnUseLocation = findViewById(R.id.btn_use_location);
        progressBar = findViewById(R.id.progress_bar);

        btnSubmit.setOnClickListener(v -> submitMosque());
        btnUseLocation.setOnClickListener(v -> useCurrentLocation());
    }

    private void useCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    Constants.REQUEST_LOCATION_PERMISSION);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                inputLat.setText(String.valueOf(location.getLatitude()));
                inputLon.setText(String.valueOf(location.getLongitude()));
            } else {
                Toast.makeText(this, R.string.error_location, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void submitMosque() {
        // Validate required fields
        String name = getText(inputName);
        String address = getText(inputAddress);
        String contact = getText(inputContact);
        String streamUrl = getText(inputStreamUrl);
        String latStr = getText(inputLat);
        String lonStr = getText(inputLon);

        String fajr = getText(inputFajr);
        String dhuhr = getText(inputDhuhr);
        String asr = getText(inputAsr);
        String maghrib = getText(inputMaghrib);
        String isha = getText(inputIsha);
        String jummah = getText(inputJummah);

        boolean valid = true;

        if (TextUtils.isEmpty(name)) {
            layoutName.setError(getString(R.string.field_required));
            valid = false;
        } else {
            layoutName.setError(null);
        }

        if (TextUtils.isEmpty(address)) {
            layoutAddress.setError(getString(R.string.field_required));
            valid = false;
        } else {
            layoutAddress.setError(null);
        }

        if (!valid) return;

        // Parse coordinates
        double lat = 0, lon = 0;
        try {
            if (!TextUtils.isEmpty(latStr)) lat = Double.parseDouble(latStr);
            if (!TextUtils.isEmpty(lonStr)) lon = Double.parseDouble(lonStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid coordinates", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading
        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        // Build Firestore document
        Map<String, Object> mosqueData = new HashMap<>();
        mosqueData.put("name", name);
        mosqueData.put("address", address);
        mosqueData.put("contactNumber", contact);
        mosqueData.put("streamUrl", streamUrl);
        mosqueData.put("latitude", lat);
        mosqueData.put("longitude", lon);

        if (!TextUtils.isEmpty(fajr)) mosqueData.put("fajrJamaat", fajr);
        if (!TextUtils.isEmpty(dhuhr)) mosqueData.put("dhuhrJamaat", dhuhr);
        if (!TextUtils.isEmpty(asr)) mosqueData.put("asrJamaat", asr);
        if (!TextUtils.isEmpty(maghrib)) mosqueData.put("maghribJamaat", maghrib);
        if (!TextUtils.isEmpty(isha)) mosqueData.put("ishaJamaat", isha);
        if (!TextUtils.isEmpty(jummah)) mosqueData.put("jummahJamaat", jummah);

        firestore.collection(Constants.COLLECTION_MOSQUES)
                .add(mosqueData)
                .addOnSuccessListener(ref -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, R.string.registration_success, Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    Toast.makeText(this, R.string.registration_error, Toast.LENGTH_LONG).show();
                });
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                useCurrentLocation();
            }
        }
    }
}
