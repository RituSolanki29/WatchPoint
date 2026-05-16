package com.watchpoint.app.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.preference.PreferenceManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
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

    companion object {
        private const val REQUEST_LOCATION = 2001
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Required Osmdroid config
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

        mapView = view.findViewById(R.id.osmMapView)
        fabMyLocation = view.findViewById(R.id.fabMyLocation)

        setupMap()

        fabMyLocation.setOnClickListener {
            currentGeoPoint?.let {
                mapView.controller.animateTo(it)
                mapView.controller.setZoom(17.0)
            } ?: Toast.makeText(
                requireContext(),
                "Location not found yet. Make sure GPS is on.",
                Toast.LENGTH_SHORT
            ).show()
        }

        checkLocationPermission()
    }

    private fun setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK) // OpenStreetMap tiles
        mapView.setMultiTouchControls(true)             // pinch to zoom
        mapView.controller.setZoom(5.0)                 // default zoom before location loads

        // Built-in zoom buttons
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
        // Osmdroid live location overlay (blue dot)
        myLocationOverlay = MyLocationNewOverlay(
            GpsMyLocationProvider(requireContext()), mapView
        )
        myLocationOverlay.enableMyLocation()
        myLocationOverlay.enableFollowLocation()
        mapView.overlays.add(myLocationOverlay)

        // Also use FusedLocation for faster first fix
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                currentGeoPoint = GeoPoint(location.latitude, location.longitude)
                mapView.controller.setZoom(17.0)
                mapView.controller.animateTo(currentGeoPoint)

                // Add a marker at current location
                val marker = Marker(mapView)
                marker.position = currentGeoPoint
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                marker.title = "You are here"
                marker.snippet = "${location.latitude}, ${location.longitude}"
                mapView.overlays.add(marker)
                mapView.invalidate()
            } else {
                Toast.makeText(
                    requireContext(),
                    "Could not get location. Make sure GPS is enabled.",
                    Toast.LENGTH_SHORT
                ).show()
                // Default to a world view
                mapView.controller.setZoom(3.0)
                mapView.controller.animateTo(GeoPoint(20.0, 0.0))
            }
        }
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
            Toast.makeText(
                requireContext(),
                "Location permission required to show your position on map.",
                Toast.LENGTH_LONG
            ).show()
            // Still show the map, just without location
            mapView.controller.setZoom(3.0)
            mapView.controller.animateTo(GeoPoint(20.0, 0.0))
        }
    }

    // Osmdroid requires these lifecycle calls
    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (::myLocationOverlay.isInitialized) {
            myLocationOverlay.disableMyLocation()
        }
        mapView.onDetach()
    }
}