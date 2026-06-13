package com.nicaruta.app.features.transportista.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicaruta.app.data.Shipment
import com.nicaruta.app.ui.theme.*
import kotlinx.coroutines.flow.Flow

@Composable
fun GoogleMapsSimulation(
    shipment: Shipment,
    locationFlow: Flow<Pair<Double, Double>?>,
    modifier: Modifier = Modifier
) {
    // Collect the location updates in real-time from the Firestore flow
    val liveCoords by locationFlow.collectAsState(initial = Pair(shipment.latitude, shipment.longitude))
    
    var isSatelliteMode by remember { mutableStateOf(false) }
    var showTraffic by remember { mutableStateOf(true) }
    var isCompassNorth by remember { mutableStateOf(true) }

    val latToUse = liveCoords?.first ?: shipment.latitude
    val lngToUse = liveCoords?.second ?: shipment.longitude

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("carrier_google_map_box"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSatelliteMode) Color(0xFF0F172A) else Color(0xFFF1F5F9)
        ),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header with GPS / Status
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = "Map Icon",
                        tint = NicaNavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Google Maps API: Ruta Activa",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSatelliteMode) Color.White else DarkText
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showTraffic) Color(0xFFDCFCE7) else Color.LightGray)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showTraffic) "Tráfico Fluido" else "Tráfico Apagado",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showTraffic) Color(0xFF15803D) else Color.DarkGray
                    )
                }
            }

            // Map Area containing Canvas Road and real-time updates
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSatelliteMode) Color(0xFF020617) else Color(0xFFE2E8F0))
                    .border(1.dp, if (isSatelliteMode) Color.DarkGray else BorderColor, RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Draw GRID system representing coordinates (lat, lng lines)
                    val gridColor = if (isSatelliteMode) Color(0xFF1E293B).copy(alpha = 0.4f) else Color(0xFFCBD5E1).copy(alpha = 0.5f)
                    val columns = 8
                    val rows = 5
                    for (i in 1 until columns) {
                        val cx = w * (i.toFloat() / columns)
                        drawLine(color = gridColor, start = Offset(cx, 0f), end = Offset(cx, h), strokeWidth = 1f)
                    }
                    for (i in 1 until rows) {
                        val cy = h * (i.toFloat() / rows)
                        drawLine(color = gridColor, start = Offset(0f, cy), end = Offset(w, cy), strokeWidth = 1f)
                    }

                    // Simulated Highways (Nicaragua geography grid)
                    // Road 1: Panamerican Highway (Managua -> North)
                    val roadColor = if (isSatelliteMode) Color(0xFF475569) else Color(0xFF94A3B8)
                    drawLine(
                        color = roadColor,
                        start = Offset(w * 0.15f, h * 0.85f),
                        end = Offset(w * 0.85f, h * 0.15f),
                        strokeWidth = 22f
                    )
                    // Center dash line on highway
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.15f, h * 0.85f),
                        end = Offset(w * 0.85f, h * 0.15f),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    )

                    // Secondary rural road (Connecting departments)
                    drawLine(
                        color = roadColor.copy(alpha = 0.7f),
                        start = Offset(w * 0.45f, h * 0.6f),
                        end = Offset(w * 0.8f, h * 0.9f),
                        strokeWidth = 14f
                    )

                    // Draw Traffic lines when active
                    if (showTraffic) {
                        // Green traffic overlay
                        drawLine(
                            color = Color(0xFF10B981).copy(alpha = 0.6f),
                            start = Offset(w * 0.15f, h * 0.85f),
                            end = Offset(w * 0.45f, h * 0.55f),
                            strokeWidth = 6f
                        )
                    }

                    // Origin pinpoint marker
                    drawCircle(
                        color = NicaNavyPrimary,
                        radius = 12f,
                        center = Offset(w * 0.18f, h * 0.82f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 5f,
                        center = Offset(w * 0.18f, h * 0.82f)
                    )

                    // Destination PIN indicator
                    drawCircle(
                        color = NicaGoldAccent,
                        radius = 12f,
                        center = Offset(w * 0.82f, h * 0.18f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 5f,
                        center = Offset(w * 0.82f, h * 0.18f)
                    )

                    // Active Carrier Truck position on coordinates
                    // Map live Coordinates to progress percentage on panamerican road
                    val normalizedProgress = ((latToUse - 11.0) / 2.5).coerceIn(0.18, 0.82).toFloat()

                    val truckX = w * (0.15f + (normalizedProgress * 0.7f))
                    val truckY = h * (0.85f - (normalizedProgress * 0.7f))

                    // GPS pulse animation/indicator ring
                    drawCircle(
                        color = NicaNavyPrimary.copy(alpha = 0.35f),
                        radius = 28f,
                        center = Offset(truckX, truckY)
                    )
                    // Real vehicle solid core
                    drawCircle(
                        color = NicaNavyPrimary,
                        radius = 16f,
                        center = Offset(truckX, truckY)
                    )
                    // Inner location marker
                    drawCircle(
                        color = Color.White,
                        radius = 6f,
                        center = Offset(truckX, truckY)
                    )
                }

                // GPS / Compass HUD Overlays
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Compass Button
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .clickable { isCompassNorth = !isCompassNorth }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = "Compass",
                            tint = if (isCompassNorth) Color.Red else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Toggles for Map Layers
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .clickable { isSatelliteMode = !isSatelliteMode }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSatelliteMode) Icons.Default.LayersClear else Icons.Default.Layers,
                            contentDescription = "Map Layers",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Traffic Toggle Button
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .clickable { showTraffic = !showTraffic }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Traffic,
                            contentDescription = "Traffic Layer",
                            tint = if (showTraffic) Color(0xFF10B981) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Map Scale indicator overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(Color.DarkGray.copy(alpha = 0.6f))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Escala: 1:50,000 | WGS84",
                        fontSize = 8.sp,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Floating live telemetry card
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .widthIn(max = 140.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Black.copy(alpha = 0.85f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text(
                            text = "Lat: ${"%.5f".format(latToUse)}",
                            fontSize = 9.sp,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Lng: ${"%.5f".format(lngToUse)}",
                            fontSize = 9.sp,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer with coordinates and live signals info
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSatelliteMode) Color(0xFF1E293B) else Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = NicaGoldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ubicación: Carretera Panamericana, Nicaragua",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSatelliteMode) Color(0xFFCBD5E1) else DarkText
                        )
                    }

                    Text(
                        text = "GPS ALINEADO",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                }
            }
        }
    }
}
