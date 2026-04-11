package com.namazwaqt.live.ui.home

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.batoulapps.adhan.Madhab
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.namazwaqt.live.R
import com.namazwaqt.live.model.Mosque
import com.namazwaqt.live.model.PrayerTime
import com.namazwaqt.live.utils.Constants
import com.namazwaqt.live.viewmodel.MosqueViewModel
import com.namazwaqt.live.viewmodel.PrayerTimesViewModel
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {

    private lateinit var viewModel: PrayerTimesViewModel
    private lateinit var mosqueViewModel: MosqueViewModel
    private lateinit var adapter: PrayerTimeAdapter
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentPrayerTimes: List<PrayerTime>? = null

    private var textDate: TextView? = null
    private var textLocation: TextView? = null
    private var textNextPrayerName: TextView? = null
    private var textNextPrayerTime: TextView? = null
    private var textCountdown: TextView? = null
    private var textCalcMethod: TextView? = null
    private var textMadhab: TextView? = null
    private var textNearestMosque: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[PrayerTimesViewModel::class.java]
        mosqueViewModel = ViewModelProvider(this)[MosqueViewModel::class.java]
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        textDate = view.findViewById(R.id.text_date)
        textLocation = view.findViewById(R.id.text_location)
        textNextPrayerName = view.findViewById(R.id.text_next_prayer_name)
        textNextPrayerTime = view.findViewById(R.id.text_next_prayer_time)
        textCountdown = view.findViewById(R.id.text_countdown)
        textCalcMethod = view.findViewById(R.id.text_calc_method)
        textMadhab = view.findViewById(R.id.text_madhab)
        textNearestMosque = view.findViewById(R.id.text_nearest_mosque)

        val recyclerView: RecyclerView = view.findViewById(R.id.recycler_prayer_times)
        adapter = PrayerTimeAdapter()
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        adapter.setOnItemClickListener(object : PrayerTimeAdapter.OnItemClickListener {
            override fun onItemClick(prayerTime: PrayerTime) {
                showTimeCorrectionDialog(prayerTime)
            }
        })

        val btnAiJamaat: MaterialButton = view.findViewById(R.id.btn_ai_jamaat)
        btnAiJamaat.setOnClickListener { fetchLocationAndUseAI() }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            btnAiJamaat.isEnabled = !isLoading
            btnAiJamaat.text = if (isLoading) "Fetching from AI..." else "Get Jamaat Times (Free AI)"
        }

        // Set date
        val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.ENGLISH)
        textDate?.text = dateFormat.format(Date())

        // Observe prayer times
        viewModel.prayerTimes.observe(viewLifecycleOwner) { prayerTimes ->
            currentPrayerTimes = prayerTimes
            applyJamaatTimesIfAvailable()
        }

        // Observe nearest mosques
        mosqueViewModel.mosques.observe(viewLifecycleOwner) {
            applyJamaatTimesIfAvailable()
        }

        // Observe next prayer
        viewModel.nextPrayer.observe(viewLifecycleOwner) { nextPrayer ->
            nextPrayer?.let {
                textNextPrayerName?.text = it.name
                textNextPrayerTime?.text = it.time
            }
        }

        // Observe countdown
        viewModel.countdown.observe(viewLifecycleOwner) { millis ->
            if (millis != null && millis > 0) {
                val hours = millis / (1000 * 60 * 60)
                val minutes = (millis % (1000 * 60 * 60)) / (1000 * 60)
                val seconds = (millis % (1000 * 60)) / 1000
                textCountdown?.text = String.format(Locale.ENGLISH, "%02d:%02d:%02d", hours, minutes, seconds)
            }
        }

        // Observation for calculation method
        viewModel.calculationMethodName.observe(viewLifecycleOwner) { method ->
            textCalcMethod?.text = method
        }

        // Observation for madhab
        viewModel.selectedMadhab.observe(viewLifecycleOwner) { madhab ->
            textMadhab?.text = if (madhab == Madhab.HANAFI) "Hanafi" else "Standard"
        }

        // Click listeners
        textCalcMethod?.setOnClickListener { showMethodPicker() }
        textMadhab?.setOnClickListener { showMadhabPicker() }

        // Get location and calculate prayer times
        fetchLocationAndCalculate()
    }

    private fun fetchLocationAndCalculate() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                Constants.REQUEST_LOCATION_PERMISSION
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                textLocation?.text = String.format(Locale.ENGLISH, "%.4f°N, %.4f°E", location.latitude, location.longitude)
                viewModel.loadPrayerTimes(location.latitude, location.longitude)
                mosqueViewModel.loadNearbyMosques(location.latitude, location.longitude)
            } else {
                // Default to Mecca if location unavailable
                textLocation?.text = "Location unavailable — using default"
                viewModel.loadPrayerTimes(21.4225, 39.8262)
            }
        }
    }

    private fun showMethodPicker() {
        val methods = arrayOf(
            "Muslim World League", "ISNA", "Egyptian", "Karachi",
            "Umm Al-Qura", "Dubai", "Kuwait", "Qatar", "Singapore", "Tehran", "Turkey"
        )

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.calculation_method)
            .setItems(methods) { _, which ->
                viewModel.setCalculationMethod(methods[which])
                fetchLocationAndCalculate()
            }
            .show()
    }

    private fun showMadhabPicker() {
        val madhabs = arrayOf("Standard (Shafi/others)", "Hanafi")
        val values = arrayOf(Madhab.SHAFI, Madhab.HANAFI)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Select Madhab (Asr shadow)")
            .setItems(madhabs) { _, which ->
                viewModel.setMadhab(values[which])
                fetchLocationAndCalculate()
            }
            .show()
    }

    private fun fetchLocationAndUseAI() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                Constants.REQUEST_LOCATION_PERMISSION
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                try {
                    val geocoder = Geocoder(requireContext(), Locale.ENGLISH)
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    if (!addresses.isNullOrEmpty()) {
                        val city = addresses[0].locality
                        val country = addresses[0].countryName
                        var locationName = (if (city != null) "$city, " else "") + country
                        if (locationName.isEmpty()) locationName = "Unknown Location"
                        viewModel.loadJamaatTimesFromAI(location.latitude, location.longitude, locationName)
                    } else {
                        viewModel.loadJamaatTimesFromAI(location.latitude, location.longitude, "Unknown Location")
                    }
                    mosqueViewModel.loadNearbyMosques(location.latitude, location.longitude)
                } catch (e: Exception) {
                    val coords = String.format(Locale.ENGLISH, "%.4f, %.4f", location.latitude, location.longitude)
                    viewModel.loadJamaatTimesFromAI(location.latitude, location.longitude, coords)
                }
            } else {
                viewModel.loadJamaatTimesFromAI(21.4225, 39.8262, "Mecca, Saudi Arabia")
            }
        }
    }

    private fun showTimeCorrectionDialog(pt: PrayerTime) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(requireContext(), { _, hourOfDay, minute ->
            val select = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hourOfDay)
                set(Calendar.MINUTE, minute)
            }

            val sdf = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
            val manualTime = sdf.format(select.time)

            saveManualJamaatTime(pt.name, manualTime)
            applyJamaatTimesIfAvailable()
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show()
    }

    private fun saveManualJamaatTime(prayerName: String, time: String) {
        val prefs = requireContext().getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val locationKey = textLocation?.text.toString().replace("[^a-zA-Z0-9]".toRegex(), "")
        prefs.edit().putString("manual_jamat_${locationKey}_$prayerName", time).apply()
    }

    private fun getManualJamaatTime(prayerName: String): String? {
        val prefs = requireContext().getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val locationKey = textLocation?.text.toString().replace("[^a-zA-Z0-9]".toRegex(), "")
        return prefs.getString("manual_jamat_${locationKey}_$prayerName", null)
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocationAndCalculate()
            } else {
                // Use default location
                viewModel.loadPrayerTimes(21.4225, 39.8262)
            }
        }
    }

    private fun applyJamaatTimesIfAvailable() {
        val prayerTimes = currentPrayerTimes ?: return

        val currentMethod = viewModel.calculationMethodName.value
        val isAiMode = "Free AI (Jamaat)" == currentMethod

        val mosques = mosqueViewModel.mosques.value
        var nearestWithJamaat: Mosque? = null

        if (mosques != null) {
            for (m in mosques) {
                if (!m.fajrJamaat.isNullOrEmpty() ||
                    !m.dhuhrJamaat.isNullOrEmpty() ||
                    !m.asrJamaat.isNullOrEmpty() ||
                    !m.maghribJamaat.isNullOrEmpty() ||
                    !m.ishaJamaat.isNullOrEmpty()
                ) {
                    nearestWithJamaat = m
                    break
                }
            }
        }

        if (nearestWithJamaat != null) {
            textNearestMosque?.visibility = View.VISIBLE
            textNearestMosque?.text = "Jamaat Times from: ${nearestWithJamaat.name} (${nearestWithJamaat.getFormattedDistance()})"
            for (pt in prayerTimes) {
                val name = pt.name.lowercase(Locale.getDefault())
                var jamat: String? = null
                when {
                    name.contains("fajr") -> jamat = nearestWithJamaat.fajrJamaat
                    name.contains("dhuhr") -> jamat = nearestWithJamaat.dhuhrJamaat
                    name.contains("asr") -> jamat = nearestWithJamaat.asrJamaat
                    name.contains("maghrib") -> jamat = nearestWithJamaat.maghribJamaat
                    name.contains("isha") -> jamat = nearestWithJamaat.ishaJamaat
                    name.contains("jummah") || name.contains("juma") -> jamat = nearestWithJamaat.jummahJamaat
                }

                if (!jamat.isNullOrEmpty()) {
                    pt.jamaatTime = jamat
                }

                // --- MANUAL OVERRIDE (HIGHEST PRIORITY) ---
                val manual = getManualJamaatTime(pt.name)
                if (manual != null) {
                    pt.jamaatTime = manual
                    pt.isManual = true
                } else {
                    pt.isManual = false
                }
            }
        } else {
            textNearestMosque?.visibility = View.GONE
            if (!isAiMode) {
                for (pt in prayerTimes) {
                    pt.jamaatTime = null
                }
            }
        }

        adapter.setPrayerTimes(prayerTimes)
    }
}
