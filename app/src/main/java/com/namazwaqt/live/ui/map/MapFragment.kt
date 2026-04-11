package com.namazwaqt.live.ui.map

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.bottomsheet.BottomSheetBehavior
import android.widget.LinearLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.namazwaqt.live.R
import com.namazwaqt.live.model.Mosque
import com.namazwaqt.live.ui.register.RegisterMosqueActivity
import com.namazwaqt.live.utils.Constants
import com.namazwaqt.live.viewmodel.MosqueViewModel
import org.osmdroid.api.IMapController
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File
import java.util.*

class MapFragment : Fragment() {

    private lateinit var viewModel: MosqueViewModel
    private var mapView: MapView? = null
    private var mapController: IMapController? = null
    private var locationOverlay: MyLocationNewOverlay? = null
    private var recyclerView: RecyclerView? = null
    private lateinit var adapter: MosqueListAdapter
    private var progressBar: ProgressBar? = null
    private var textEmpty: TextView? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var isMapView = true
    private var userLocationGeoPoint: GeoPoint? = null
    private var selectedMosque: Mosque? = null
    private var fabDirections: FloatingActionButton? = null
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<LinearLayout>
    private var sheetLabelCount: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Optimization: Switch to shared activity-level ViewModel
        viewModel = ViewModelProvider(requireActivity())[MosqueViewModel::class.java]
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        // Initialize osmdroid configuration
        val ctx = requireActivity().applicationContext
        val prefs = ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        Configuration.getInstance().load(ctx, prefs)
        Configuration.getInstance().userAgentValue = ctx.packageName

        // Fix for Android 10+ storage issues to prevent map freezing
        val basePath = File(ctx.cacheDir.absolutePath, "osmdroid")
        basePath.mkdirs()
        Configuration.getInstance().osmdroidBasePath = basePath
        val tileCache = File(basePath.absolutePath, "tile")
        tileCache.mkdirs()
        Configuration.getInstance().osmdroidTileCache = tileCache
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mapView = view.findViewById(R.id.map_view)
        recyclerView = view.findViewById(R.id.recycler_mosques)
        progressBar = view.findViewById(R.id.progress_bar)
        textEmpty = view.findViewById(R.id.text_empty)

        val fabRegister: FloatingActionButton = view.findViewById(R.id.fab_register)
        val fabMyLocation: FloatingActionButton = view.findViewById(R.id.fab_my_location)
        fabDirections = view.findViewById(R.id.fab_directions)
        val toggleView: MaterialButtonToggleGroup = view.findViewById(R.id.toggle_view)
        sheetLabelCount = view.findViewById(R.id.sheet_label_count)

        val bottomSheetTray: LinearLayout = view.findViewById(R.id.bottom_sheet_tray)
        bottomSheetBehavior = BottomSheetBehavior.from(bottomSheetTray)

        val cardRetry: View = view.findViewById(R.id.card_retry)
        val btnRetry: MaterialButton = view.findViewById(R.id.btn_retry)
        btnRetry.setOnClickListener { fetchLocationAndLoad() }

        // Setup OSMDroid map
        mapView?.let { mv ->
            mv.setClickable(true)
            mv.isFocusable = true
            mv.isFocusableInTouchMode = true
            mv.setMultiTouchControls(true)
            val controller = mv.controller
            mapController = controller
            controller.setZoom(14.0)

            // Fallback center point in case location is delayed
            val fallbackPoint = GeoPoint(21.4225, 39.8262) // Makkah
            controller.setCenter(fallbackPoint)

            // Custom Tile Source for Google Maps (XYZ)
            val googleTiles = object : OnlineTileSourceBase(
                "Google",
                0,
                22,
                256,
                "",
                arrayOf("https://mt1.google.com/vt/lyrs=m&x={x}&y={y}&z={z}")
            ) {
                override fun getTileURLString(pMapTileIndex: Long): String {
                    return baseUrl
                        .replace("{x}", MapTileIndex.getX(pMapTileIndex).toString())
                        .replace("{y}", MapTileIndex.getY(pMapTileIndex).toString())
                        .replace("{z}", MapTileIndex.getZoom(pMapTileIndex).toString())
                }
            }
            mv.setTileSource(googleTiles)

            // Location overlay
            val overlay = MyLocationNewOverlay(GpsMyLocationProvider(requireContext()), mv)
            overlay.enableMyLocation()
            mv.overlays.add(overlay)
            locationOverlay = overlay
        }

        // Setup list view
        adapter = MosqueListAdapter()
        adapter.setOnMosqueClickListener(object : MosqueListAdapter.OnMosqueClickListener {
            override fun onMosqueClick(mosque: Mosque) {
                // Focus map on this mosque
                mapController?.let { controller ->
                    val mosquePoint = GeoPoint(mosque.latitude, mosque.longitude)
                    controller.animateTo(mosquePoint, 16.0, 1000L)
                    showMapView(toggleView)
                }
            }

            override fun onJamaatTimeClick(mosque: Mosque) {
                showJamaatTimesDialog(mosque)
            }
        })
        recyclerView?.layoutManager = LinearLayoutManager(requireContext())
        recyclerView?.adapter = adapter

        // Toggle Map/List logic via bottom sheet state
        toggleView.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                if (checkedId == R.id.btn_map_view) {
                    showMapView(toggleView)
                } else if (checkedId == R.id.btn_list_view) {
                    showListView(toggleView)
                }
            }
        }

        bottomSheetBehavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                if (newState == BottomSheetBehavior.STATE_EXPANDED) {
                    if (toggleView.checkedButtonId != R.id.btn_list_view) {
                        toggleView.check(R.id.btn_list_view)
                    }
                    isMapView = false
                } else if (newState == BottomSheetBehavior.STATE_COLLAPSED) {
                    if (toggleView.checkedButtonId != R.id.btn_map_view) {
                        toggleView.check(R.id.btn_map_view)
                    }
                    isMapView = true
                }
            }

            override fun onSlide(bottomSheet: View, slideOffset: Float) {}
        })

        // Ensure we start in Map View every time the view is created or returned to
        showMapView(toggleView)

        // FAB: Register Mosque
        fabRegister.setOnClickListener {
            startActivity(Intent(requireContext(), RegisterMosqueActivity::class.java))
        }

        // FAB: My Location
        fabMyLocation.setOnClickListener {
            val userLocation = userLocationGeoPoint
            if (userLocation != null && mapController != null) {
                mapController?.animateTo(userLocation, 16.0, 1000L)
            } else {
                fetchLocationAndLoad()
            }
        }

        // FAB: Directions
        fabDirections?.setOnClickListener {
            selectedMosque?.let { mosque ->
                openNavigation(mosque)
            }
        }

        // Observe data
        viewModel.mosques.observe(viewLifecycleOwner) { mosques ->
            if (mosques == null) return@observe
            adapter.submitList(ArrayList(mosques))
            textEmpty?.visibility = if (mosques.isEmpty()) View.VISIBLE else View.GONE
            sheetLabelCount?.text = "${mosques.size} mosques nearby"
            addMarkersToMap(mosques)
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            progressBar?.visibility = if (loading) View.VISIBLE else View.GONE
            if (loading) {
                cardRetry.visibility = View.GONE
                textEmpty?.visibility = View.GONE
            }
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            val hasError = !error.isNullOrEmpty()
            textEmpty?.visibility = if (hasError) View.VISIBLE else View.GONE
            cardRetry.visibility = if (hasError) View.VISIBLE else View.GONE
            if (hasError) {
                textEmpty?.text = error
            }
        }

        // Observe central location from Activity
        viewModel.userLocation.observe(viewLifecycleOwner) { geoPoint ->
            if (geoPoint != null) {
                userLocationGeoPoint = geoPoint
                if (mapController != null && isMapView) {
                    mapController?.setCenter(geoPoint)
                }
            }
        }
    }

    private fun fetchLocationAndLoad() {
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    viewModel.setUserLocation(it.latitude, it.longitude)
                }
            }
        }
    }

    private fun addMarkersToMap(mosques: List<Mosque>) {
        val mv = mapView ?: return

        val markersToRemove = mv.overlays.filterIsInstance<Marker>()
        mv.overlays.removeAll(markersToRemove)

        // Map click listener to deselect marker (once)
        mv.overlays.add(object : Overlay() {
            override fun onSingleTapConfirmed(e: android.view.MotionEvent, mapView: MapView): Boolean {
                selectedMosque = null
                fabDirections?.visibility = View.GONE
                return false
            }
        })

        val icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_map_marker)

        for (mosque in mosques) {
            val position = GeoPoint(mosque.latitude, mosque.longitude)

            val snippetStr = StringBuilder("${mosque.getFormattedDistance()} (straight-line)")
            if (!mosque.fajrJamaat.isNullOrEmpty()) snippetStr.append("\nFajr: ").append(mosque.fajrJamaat)
            if (!mosque.dhuhrJamaat.isNullOrEmpty()) snippetStr.append("\nDhuhr: ").append(mosque.dhuhrJamaat)
            if (!mosque.asrJamaat.isNullOrEmpty()) snippetStr.append("\nAsr: ").append(mosque.asrJamaat)
            if (!mosque.maghribJamaat.isNullOrEmpty()) snippetStr.append("\nMaghrib: ").append(mosque.maghribJamaat)
            if (!mosque.ishaJamaat.isNullOrEmpty()) snippetStr.append("\nIsha: ").append(mosque.ishaJamaat)
            if (!mosque.jummahJamaat.isNullOrEmpty()) snippetStr.append("\nJummah: ").append(mosque.jummahJamaat)

            val marker = Marker(mv).apply {
                this.position = position
                this.title = mosque.name
                this.snippet = snippetStr.toString()
                if (icon != null) {
                    this.icon = icon
                }
                this.setOnMarkerClickListener { m, _ ->
                    m.showInfoWindow()
                    selectedMosque = mosque
                    fabDirections?.visibility = View.VISIBLE
                    true // event consumed
                }
            }

            mv.overlays.add(marker)
        }

        mv.invalidate() // Refresh map to show markers
    }

    private fun showJamaatTimesDialog(mosque: Mosque) {
        val sb = StringBuilder()
        var hasTimes = false

        if (!mosque.fajrJamaat.isNullOrEmpty()) {
            sb.append("Fajr: ").append(mosque.fajrJamaat).append("\n")
            hasTimes = true
        }
        if (!mosque.dhuhrJamaat.isNullOrEmpty()) {
            sb.append("Dhuhr: ").append(mosque.dhuhrJamaat).append("\n")
            hasTimes = true
        }
        if (!mosque.asrJamaat.isNullOrEmpty()) {
            sb.append("Asr: ").append(mosque.asrJamaat).append("\n")
            hasTimes = true
        }
        if (!mosque.maghribJamaat.isNullOrEmpty()) {
            sb.append("Maghrib: ").append(mosque.maghribJamaat).append("\n")
            hasTimes = true
        }
        if (!mosque.ishaJamaat.isNullOrEmpty()) {
            sb.append("Isha: ").append(mosque.ishaJamaat).append("\n")
            hasTimes = true
        }
        if (!mosque.jummahJamaat.isNullOrEmpty()) {
            sb.append("Jummah: ").append(mosque.jummahJamaat).append("\n")
            hasTimes = true
        }

        if (!hasTimes) {
            sb.append("Specific Jamaat times have not been registered for this public mosque yet.")
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("${mosque.name} Jamaat Times")
            .setMessage(sb.toString().trim())
            .setPositiveButton("Close", null)
            .show()
    }

    private fun openNavigation(mosque: Mosque) {
        val uriStr = String.format(
            Locale.ENGLISH, "google.navigation:q=%f,%f",
            mosque.latitude, mosque.longitude
        )
        val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (mapIntent.resolveActivity(requireContext().packageManager) != null) {
            startActivity(mapIntent)
        } else {
            // Fallback: Open in any available map app
            val fallbackIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("geo:0,0?q=${mosque.latitude},${mosque.longitude}")
            )
            startActivity(fallbackIntent)
        }
    }

    override fun onResume() {
        super.onResume()
        view?.let { v ->
            val toggleView: MaterialButtonToggleGroup = v.findViewById(R.id.toggle_view)
            showMapView(toggleView)
        }
        mapView?.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView?.onPause()
    }

    private fun showMapView(toggleView: MaterialButtonToggleGroup?) {
        isMapView = true
        if (::bottomSheetBehavior.isInitialized && bottomSheetBehavior.state != BottomSheetBehavior.STATE_COLLAPSED) {
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
        }
        if (toggleView?.checkedButtonId != R.id.btn_map_view) {
            toggleView?.check(R.id.btn_map_view)
        }
    }

    private fun showListView(toggleView: MaterialButtonToggleGroup?) {
        isMapView = false
        if (::bottomSheetBehavior.isInitialized && bottomSheetBehavior.state != BottomSheetBehavior.STATE_EXPANDED) {
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        if (toggleView?.checkedButtonId != R.id.btn_list_view) {
            toggleView?.check(R.id.btn_list_view)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocationAndLoad()
                locationOverlay?.enableMyLocation()
            }
        }
    }
}
