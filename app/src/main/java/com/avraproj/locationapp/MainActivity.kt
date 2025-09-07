package com.avraproj.locationapp

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.avraproj.locationapp.ui.theme.LocationAppTheme
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.Black.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.Black.toArgb())
        )
        setContent {
            val viewModel: LocationViewModel = viewModel()
            val context = LocalContext.current
            val locationUtils = LocationUtils(context)

            // Load last saved location if available
            val lastLocation = locationUtils.getLastSavedLocation()
            lastLocation?.let {
                viewModel.updateLocation(it) // preload last location in ViewModel
            }

            LocationAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LocationScreen(viewModel, locationUtils, context)
                }
            }
        }
    }
}

@Composable
fun LocationScreen(
    viewModel: LocationViewModel,
    locationUtils: LocationUtils,
    context: Context
) {
    val location by viewModel.location
    val address = location?.let { locationUtils.reverseGeocodeLocation(it) }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
            if (coarseGranted && fineGranted) {
                locationUtils.requestLocationUpdates(viewModel)
            } else {
                val rationaleRequired = ActivityCompat.shouldShowRequestPermissionRationale(
                    context as MainActivity,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) || ActivityCompat.shouldShowRequestPermissionRationale(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
                val message = if (rationaleRequired) {
                    "Location access is required for this feature to work"
                } else {
                    "Location access is required. Enable it from settings"
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Map full screen
        LocationMap(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize()
        )

        // Floating button to get current location
        FloatingActionButton(
            onClick = {
                if (locationUtils.hasLocationAccess()) {
                    locationUtils.requestLocationUpdates(viewModel)
                } else {
                    requestPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Text("Get Location")
        }

        // Address display
        location?.let {
            Text(
                text = "Address:\n${it.latitude}, ${it.longitude}\n${address}",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp),
                color = Color.Black,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun LocationMap(
    viewModel: LocationViewModel,
    modifier: Modifier = Modifier
) {
    val location by viewModel.location

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            // Initialize osmdroid
            Configuration.getInstance().load(
                ctx,
                ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE)
            )

            MapView(ctx).apply {
                setMultiTouchControls(true)
                controller.setZoom(15.0)
            }
        },
        update = { map ->
            map.overlays.clear()

            val geoPoint = location?.let { GeoPoint(it.latitude, it.longitude) }
                ?: GeoPoint(28.6139, 77.2090) // fallback default city (Delhi)

            val marker = Marker(map).apply {
                position = geoPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }

            map.overlays.add(marker)
            map.controller.setCenter(geoPoint)
        }
    )
}
