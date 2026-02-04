package com.example.mappingapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.mappingapp.ui.theme.MappingAppTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LocationViewModel by viewModels()

    private lateinit var locationManager: LocationManager

    private val locationListener = LocationListener { location: Location ->
        viewModel.updateLocation(location.latitude, location.longitude)
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startGPS()
            } else {
                viewModel.setStatus("Permission denied (GPS unavailable)")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        setContent {
            MappingAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    LocationScreen(viewModel)
                }
            }
        }

        checkPermissionsAndStart()
    }

    private fun checkPermissionsAndStart() {
        val permission = Manifest.permission.ACCESS_FINE_LOCATION

        when {
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED -> {
                startGPS()
            }
            shouldShowRequestPermissionRationale(permission) -> {
                viewModel.setStatus("Location permission needed to show GPS coordinates.")
                requestPermissionLauncher.launch(permission)
            }
            else -> {
                requestPermissionLauncher.launch(permission)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGPS() {
        viewModel.setStatus("Starting location updates...")

        val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        when {
            gpsEnabled -> {
                viewModel.setStatus("Using GPS provider")
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    0f,
                    locationListener
                )
            }
            networkEnabled -> {
                viewModel.setStatus("Using Network provider")
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1000L,
                    0f,
                    locationListener
                )
            }
            else -> {
                viewModel.setStatus("No location provider enabled")
            }
        }

        val lastKnown = when {
            gpsEnabled -> locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            networkEnabled -> locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            else -> null
        }

        lastKnown?.let {
            viewModel.updateLocation(it.latitude, it.longitude)
        }
    }


    @Composable
fun LocationScreen(viewModel: LocationViewModel) {
    val latitude by viewModel.latitude.observeAsState(null)
    val longitude by viewModel.longitude.observeAsState(null)
    val status by viewModel.status.observeAsState("")

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Current GPS Position", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Latitude: ${latitude?.toString() ?: "—"}",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Longitude: ${longitude?.toString() ?: "—"}",
                style = MaterialTheme.typography.bodyLarge
            )

            if (status.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = status, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
}
