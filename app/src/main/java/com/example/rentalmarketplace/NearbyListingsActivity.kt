package com.example.rentalmarketplace

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class NearbyListingsActivity : AppCompatActivity() {

    private val REQUEST_LOCATION_PERMISSION = 100
    private val RADIUS_KM = 25.0

    private lateinit var propertyDAO: PropertyDAO
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var resultCount: TextView
    private lateinit var propertyListView: ListView

    private var googleMap: GoogleMap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_nearby_listings)

        propertyDAO = PropertyDAO(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        resultCount = findViewById(R.id.nearbyResultCount)
        propertyListView = findViewById(R.id.nearbyPropertyListView)

        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync { map ->
            googleMap = map
            map.uiSettings.isZoomControlsEnabled = true
            map.uiSettings.isZoomGesturesEnabled = true

            map.setOnInfoWindowClickListener { marker ->
                val propertyId = marker.tag as? Int ?: return@setOnInfoWindowClickListener
                openPropertyDetails(propertyId)
            }

            checkLocationPermission()
        }

        val btnBack = findViewById<Button>(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            getUserLocation()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                REQUEST_LOCATION_PERMISSION
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_LOCATION_PERMISSION &&
            grantResults.any { it == PackageManager.PERMISSION_GRANTED }
        ) {
            getUserLocation()
        } else {
            resultCount.text = "Location permission denied"
            Toast.makeText(
                this,
                "Location permission is needed to show nearby listings",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @SuppressLint("MissingPermission")
    private fun getUserLocation() {
        resultCount.text = "Getting your current location..."
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    showNearbyListings(location)
                } else {
                    fusedLocationClient.lastLocation
                        .addOnSuccessListener { lastLoc: Location? ->
                            if (lastLoc != null) {
                                showNearbyListings(lastLoc)
                            } else {
                                resultCount.text = "Could not get your location"
                            }
                        }
                }
            }
            .addOnFailureListener {
                resultCount.text = "Failed to get location: ${it.message}"
            }
    }

    private fun showNearbyListings(location: Location) {
        val map = googleMap ?: return
        map.clear()

        val userPosition = LatLng(location.latitude, location.longitude)

        map.addMarker(
            MarkerOptions()
                .position(userPosition)
                .title("You are here")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
        )
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(userPosition, 10f))

        val nearbyProperties = propertyDAO.getPropertiesNearby(
            location.latitude,
            location.longitude,
            RADIUS_KM
        )

        for (property in nearbyProperties) {
            val marker = map.addMarker(
                MarkerOptions()
                    .position(LatLng(property.latitude, property.longitude))
                    .title(property.name)
                    .snippet("$%,.2f / month".format(property.monthlyRent))
            )
            marker?.tag = property.id
        }

        resultCount.text = "${nearbyProperties.size} properties near you"

        val adapter = PropertyAdapter(
            context = this,
            properties = nearbyProperties,
            showManagementActions = false
        )

        propertyListView.adapter = adapter

        propertyListView.setOnItemClickListener { _, _, position, _ ->
            val property = adapter.getItem(position) ?: return@setOnItemClickListener
            openPropertyDetails(property.id)
        }
    }

    private fun openPropertyDetails(propertyId: Int) {
        val intent = Intent(this, PropertyDetailsActivity::class.java)
        intent.putExtra("PROPERTY_ID", propertyId)
        startActivity(intent)
    }
}
