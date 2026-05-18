package com.watchpoint.app.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import android.preference.PreferenceManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.watchpoint.app.R
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class MapFragment : Fragment() {

    private lateinit var mapView: MapView
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var myLocationOverlay: MyLocationNewOverlay
    private lateinit var fabMyLocation: FloatingActionButton

    private var currentGeoPoint: GeoPoint? = null
    private var locationMarker: Marker? = null
    private var locationCallback: LocationCallback? = null
    private var locationRequested = false

    companion object {
        private const val REQUEST_LOCATION = 2001
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        Configuration.getInstance().load(
            requireContext(),
            PreferenceManager.getDefaultSharedPreferences(requireContext())
        )
        Configuration.getInstance().userAgentValue = requireContext().packageName
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())

        mapView       = view.findViewById(R.id.osmMapView)
        fabMyLocation = view.findViewById(R.id.fabMyLocation)

        setupMap()

        fabMyLocation.setOnClickListener {
            if (currentGeoPoint != null) {
                mapView.controller.animateTo(currentGeoPoint)
                mapView.controller.setZoom(17.0)
            } else {
                Toast.makeText(requireContext(),
                    "Getting your location...", Toast.LENGTH_SHORT).show()
                requestFreshLocation()
            }
        }

        checkLocationPermission()
    }

    private fun setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(5.0)
        mapView.zoomController.setVisibility(
            org.osmdroid.views.CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT
        )
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            enableMyLocation()
        } else {
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                REQUEST_LOCATION
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocation() {
        // Osmdroid blue dot overlay
        myLocationOverlay = MyLocationNewOverlay(
            GpsMyLocationProvider(requireContext()), mapView
        )
        myLocationOverlay.enableMyLocation()
        myLocationOverlay.enableFollowLocation()
        mapView.overlays.add(myLocationOverlay)

        // Try last known location first
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                updateMapLocation(location.latitude, location.longitude)
            } else {
                // lastLocation is null — request a fresh one
                requestFreshLocation()
            }
        }.addOnFailureListener {
            requestFreshLocation()
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestFreshLocation() {
        if (locationRequested) return
        locationRequested = true

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 5000L
        ).apply {
            setMinUpdateIntervalMillis(2000L)
            setMaxUpdates(1) // Only need one fresh fix
        }.build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                locationRequested = false
                updateMapLocation(location.latitude, location.longitude)
                // Stop updates after getting first fix
                fusedLocationClient.removeLocationUpdates(this)
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            Looper.getMainLooper()
        )

        Toast.makeText(requireContext(),
            "Locating you...", Toast.LENGTH_SHORT).show()
    }

    private fun updateMapLocation(lat: Double, lng: Double) {
        if (!isAdded || _mapView == null) return
        currentGeoPoint = GeoPoint(lat, lng)

        // Remove old marker if exists
        locationMarker?.let { mapView.overlays.remove(it) }

        // Add fresh marker
        locationMarker = Marker(mapView).apply {
            position = currentGeoPoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title   = "You are here"
            snippet = "$lat, $lng"
        }
        mapView.overlays.add(locationMarker)

        mapView.controller.setZoom(17.0)
        mapView.controller.animateTo(currentGeoPoint)
        mapView.invalidate()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, results: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == REQUEST_LOCATION &&
            results.isNotEmpty() &&
            results[0] == PackageManager.PERMISSION_GRANTED
        ) {
            enableMyLocation()
        } else {
            Toast.makeText(requireContext(),
                "Location permission required to show your position.",
                Toast.LENGTH_LONG).show()
            mapView.controller.setZoom(3.0)
            mapView.controller.animateTo(GeoPoint(20.0, 0.0))
        }
    }

    // Track if view is alive
    private val _mapView get() = if (isAdded) mapView else null

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        // Refresh location each time tab is opened
        if (ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            locationRequested = false
            enableMyLocation()
        }
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
        // Stop location updates when not visible
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
        locationRequested = false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
        if (::myLocationOverlay.isInitialized) {
            myLocationOverlay.disableMyLocation()
        }
        mapView.onDetach()
    }
}