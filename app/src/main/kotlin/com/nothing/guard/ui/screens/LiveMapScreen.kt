package com.nothing.guard.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.*
import com.nothing.guard.LocationFix
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMapScreen(
    onRequestLocationPermission: () -> Unit,
    permissionRevision: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val refresh = rememberLifecycleTrigger()
    fun granted(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    val hasLocation = granted(Manifest.permission.ACCESS_FINE_LOCATION) || granted(Manifest.permission.ACCESS_COARSE_LOCATION)
    var fix by remember { mutableStateOf<LocationFix?>(null) }
    var status by remember { mutableStateOf("Allow location to find this device.") }
    var fetching by remember { mutableStateOf(false) }
    var requestToken by remember { mutableStateOf<CancellationTokenSource?>(null) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val client = remember { LocationServices.getFusedLocationProviderClient(context) }
    val camera = rememberCameraPositionState {
        // Neutral overview until a real fix arrives; no marker or sharing for this camera position.
        position = CameraPosition.fromLatLngZoom(LatLng(0.0, 0.0), 1f)
    }

    fun fetchLocation() {
        requestToken?.cancel()
        if (!granted(Manifest.permission.ACCESS_FINE_LOCATION) && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            fix = null
            fetching = false
            status = "Allow location to find this device."
            return
        }
        val token = CancellationTokenSource()
        requestToken = token
        fetching = true
        status = "Getting a current location…"
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
            .setMaxUpdateAgeMillis(10_000L)
            .setDurationMillis(15_000L)
            .build()
        try {
            client.getCurrentLocation(request, token.token)
                .addOnSuccessListener { location ->
                    if (token.token.isCancellationRequested || requestToken !== token) return@addOnSuccessListener
                    fetching = false
                    now = SystemClock.elapsedRealtime()
                    val measured = location?.let {
                        LocationFix(it.latitude, it.longitude, it.elapsedRealtimeNanos / 1_000_000L,
                            it.accuracy.takeIf { _ -> it.hasAccuracy() }, !granted(Manifest.permission.ACCESS_FINE_LOCATION))
                    }
                    if (measured != null && measured.canShare(now)) {
                        fix = measured
                        camera.position = CameraPosition.fromLatLngZoom(LatLng(measured.latitude, measured.longitude), if (measured.approximate) 12f else 16f)
                        status = "Location received."
                    } else {
                        status = "No current location available. Check that Location is turned on, then refresh."
                    }
                }
                .addOnFailureListener {
                    if (token.token.isCancellationRequested || requestToken !== token) return@addOnFailureListener
                    fetching = false
                    status = "Could not get a location. Check Location settings and try again."
                }
        } catch (_: SecurityException) {
            fix = null
            fetching = false
            status = "Location access changed. Allow access to try again."
        }
    }

    LaunchedEffect(refresh, permissionRevision) { fetchLocation() }
    LaunchedEffect(Unit) { while (true) { now = SystemClock.elapsedRealtime(); delay(1000L) } }
    DisposableEffect(Unit) { onDispose { requestToken?.cancel() } }
    val shareable = hasLocation && fix?.canShare(now) == true

    fun shareLocation() {
        val current = fix ?: return
        val url = current.mapsUrl(SystemClock.elapsedRealtime()) ?: return
        val precision = if (current.approximate) "Approximate location" else "Device location"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$precision, measured ${current.ageSeconds(SystemClock.elapsedRealtime())} seconds ago:\n$url")
        }
        context.startActivity(Intent.createChooser(intent, "Share device location"))
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Device Location") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        }, actions = {
            IconButton(onClick = { fetchLocation() }, enabled = hasLocation && !fetching) { Icon(Icons.Default.MyLocation, "Refresh location") }
            IconButton(onClick = { shareLocation() }, enabled = shareable) { Icon(Icons.Default.Share, "Share location") }
        })
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(), cameraPositionState = camera,
                properties = MapProperties(isMyLocationEnabled = hasLocation),
                uiSettings = MapUiSettings(zoomControlsEnabled = true, myLocationButtonEnabled = true)
            ) {
                fix?.let { measured ->
                    Marker(state = rememberUpdatedMarkerState(LatLng(measured.latitude, measured.longitude)),
                        title = if (measured.approximate) "Approximate device location" else "Last measured device location",
                        snippet = "Measured ${measured.ageSeconds(now)} seconds ago")
                }
            }
            Surface(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(16.dp),
                shape = RoundedCornerShape(16.dp), tonalElevation = 8.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(status)
                    fix?.let { measured ->
                        Text("${if (measured.approximate) "Approximate" else "Measured"} location • ${measured.ageSeconds(now)} seconds ago")
                        measured.accuracyMeters?.let { Text("Reported accuracy: ±${it.toInt()} m") }
                        if (!shareable) Text("This location is too old to share. Refresh to get a current position.")
                    }
                    if (!hasLocation) Button(onClick = onRequestLocationPermission, modifier = Modifier.fillMaxWidth()) {
                        Text("Allow location")
                    }
                    Button(onClick = {
                        val url = fix?.mapsUrl(SystemClock.elapsedRealtime()) ?: return@Button
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }, enabled = shareable, modifier = Modifier.fillMaxWidth()) { Text("Open in Maps") }
                }
            }
        }
    }
}

@Composable
fun rememberUpdatedMarkerState(newPosition: LatLng): MarkerState =
    remember { MarkerState(position = newPosition) }.apply { position = newPosition }
