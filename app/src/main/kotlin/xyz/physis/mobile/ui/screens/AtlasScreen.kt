package xyz.physis.mobile.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.ui.theme.*

@Composable
fun AtlasScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val obs by vm.observations.collectAsState(initial = emptyList())
    val places = remember(obs) { obs.filter { it.kind == "place" || it.content.contains("place", ignoreCase = true) } }

    LaunchedEffect(Unit) {
        Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
    }

    Column(Modifier.fillMaxSize()) {
        Text("Atlas", color = PhysisGold, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.padding(16.dp))
        Text("Geographic projection (osmdroid, offline tiles available).",
            color = PhysisTextDim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp))
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(4.0)
                    controller.setCenter(GeoPoint(45.0, 10.0))
                    // User location overlay
                    val locationOverlay = org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay(this)
                    locationOverlay.enableMyLocation()
                    overlays.add(locationOverlay)
                    places.forEach { o ->
                        val marker = Marker(this)
                        marker.position = GeoPoint(45.0, 10.0)
                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        marker.title = o.content.take(60)
                        overlays.add(marker)
                    }
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        if (places.isNotEmpty()) {
            Text("${places.size} places", color = PhysisTextDim, fontSize = 11.sp, modifier = Modifier.padding(12.dp))
        }
    }
}
