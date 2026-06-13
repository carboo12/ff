package com.nicaruta.app.features.admin.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicaruta.app.data.Carrier
import com.nicaruta.app.data.Shipment
import com.nicaruta.app.ui.theme.*
import kotlin.math.pow
import kotlin.math.sqrt

data class NicaCity(val name: String, val lat: Double, val lng: Double)

@Composable
fun NicaRutaRadarMap(
    shipments: List<Shipment>,
    carriers: List<Carrier>,
    modifier: Modifier = Modifier
) {
    var selectedShipmentId by remember { mutableStateOf<Int?>(null) }
    var isSatelliteMode by remember { mutableStateOf(false) }
    var showTraffic by remember { mutableStateOf(true) }

    val activeShipments = remember(shipments) {
        shipments.filter { it.status == "IN_TRANSIT" || it.status == "CREATED" }
    }

    val selectedShipmentDetail = remember(selectedShipmentId, shipments) {
        shipments.find { it.id == selectedShipmentId }
    }

    // Coordinates bounding box for Western Nicaragua
    val minLat = 11.1f
    val maxLat = 13.3f
    val minLng = -87.3f
    val maxLng = -85.5f

    val cities = remember {
        listOf(
            NicaCity("Managua", 12.1364, -86.2514),
            NicaCity("Masaya", 11.974, -86.094),
            NicaCity("Granada", 11.930, -85.956),
            NicaCity("León", 12.437, -86.878),
            NicaCity("Chinandega", 12.63, -87.12),
            NicaCity("Estelí", 13.09, -86.35),
            NicaCity("Rivas", 11.437, -85.828)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nicaruta_radar_map_card"),
        colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NicaNavySecondary.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            tint = NicaNavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Logística Satelital NicaRuta",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = "Central de Trazado de Rutas y Ubicación Activa",
                            fontSize = 10.sp,
                            color = MutedText
                        )
                    }
                }

                // Map controls
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { isSatelliteMode = !isSatelliteMode },
                        modifier = Modifier
                            .size(32.dp)
                            .background(SurfaceVariant, RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = if (isSatelliteMode) Icons.Default.Layers else Icons.Default.LayersClear,
                            contentDescription = "Capa Satelital",
                            tint = if (isSatelliteMode) NicaNavyPrimary else MutedText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { showTraffic = !showTraffic },
                        modifier = Modifier
                            .size(32.dp)
                            .background(SurfaceVariant, RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Traffic,
                            contentDescription = "Tráfico",
                            tint = if (showTraffic) TechGreen else MutedText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Map visualizer canvas frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSatelliteMode) Color(0xFF020617) else Color(0xFFE2E8F0))
                    .border(1.dp, if (isSatelliteMode) Color.DarkGray else BorderColor, RoundedCornerShape(18.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeShipments, cities) {
                            detectTapGestures { offset ->
                                // Detect if user clicked on any active shipment icon
                                val width = size.width.toFloat()
                                val height = size.height.toFloat()

                                var clickedId: Int? = null
                                var minDistance = 25f.dp.toPx() // hit radius

                                activeShipments.forEach { shipment ->
                                    val lat = shipment.latitude
                                    val lng = shipment.longitude
                                    val xPercent = ((lng.toFloat() - minLng) / (maxLng - minLng)).coerceIn(0f, 1f)
                                    val yPercent = (1f - (lat.toFloat() - minLat) / (maxLat - minLat)).coerceIn(0f, 1f)
                                    val px = xPercent * width
                                    val py = yPercent * height

                                    val dist = sqrt((offset.x - px).pow(2) + (offset.y - py).pow(2))
                                    if (dist < minDistance) {
                                        minDistance = dist
                                        clickedId = shipment.id
                                    }
                                }
                                selectedShipmentId = clickedId
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height

                    // 1. Draw Coordinates grid
                    val gridColor = if (isSatelliteMode) Color(0xFF1E293B).copy(alpha = 0.4f) else Color(0xFFCBD5E1).copy(alpha = 0.5f)
                    val cols = 8
                    val rows = 5
                    for (i in 1 until cols) {
                        val cx = w * (i.toFloat() / cols)
                        drawLine(color = gridColor, start = Offset(cx, 0f), end = Offset(cx, h), strokeWidth = 1f)
                    }
                    for (i in 1 until rows) {
                        val cy = h * (i.toFloat() / rows)
                        drawLine(color = gridColor, start = Offset(0f, cy), end = Offset(w, cy), strokeWidth = 1f)
                    }

                    // 2. Draw Main Highways (León-Managua, Managua-Granada-Rivas, Managua-Estelí)
                    val roadColor = if (isSatelliteMode) Color(0xFF475569) else Color(0xFF94A3B8)
                    
                    fun drawRouteLine(startLat: Double, startLng: Double, endLat: Double, endLng: Double, thickness: Float) {
                        val start = Offset(
                            ((startLng.toFloat() - minLng) / (maxLng - minLng)).coerceIn(0f, 1f) * w,
                            (1f - (startLat.toFloat() - minLat) / (maxLat - minLat)).coerceIn(0f, 1f) * h
                        )
                        val end = Offset(
                            ((endLng.toFloat() - minLng) / (maxLng - minLng)).coerceIn(0f, 1f) * w,
                            (1f - (endLat.toFloat() - minLat) / (maxLat - minLat)).coerceIn(0f, 1f) * h
                        )
                        
                        // Main asphalt
                        drawLine(color = roadColor, start = start, end = end, strokeWidth = thickness)
                        // White dashes in center
                        drawLine(
                            color = Color.White,
                            start = start,
                            end = end,
                            strokeWidth = thickness * 0.08f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                        )

                        // Green/yellow traffic highlights
                        if (showTraffic) {
                            val trafficColor = if (startLat > 12.0) Color(0xFF10B981) else Color(0xFFFBBF24)
                            drawLine(
                                color = trafficColor.copy(alpha = 0.45f),
                                start = start,
                                end = end,
                                strokeWidth = thickness * 0.4f
                            )
                        }
                    }

                    // Highway 1: León ➔ Managua
                    drawRouteLine(12.437, -86.878, 12.1364, -86.2514, 18f)
                    // Highway 2: Managua ➔ Masaya ➔ Granada
                    drawRouteLine(12.1364, -86.2514, 11.974, -86.094, 20f)
                    drawRouteLine(11.974, -86.094, 11.930, -85.956, 16f)
                    // Highway 3: Granada ➔ Rivas (Carretera Sur)
                    drawRouteLine(11.930, -85.956, 11.437, -85.828, 14f)
                    // Highway 4: León ➔ Chinandega
                    drawRouteLine(12.437, -86.878, 12.63, -87.12, 14f)
                    // Highway 5: Managua ➔ Estelí
                    drawRouteLine(12.1364, -86.2514, 13.09, -86.35, 16f)

                    // 3. Draw Cities
                    cities.forEach { city ->
                        val cx = ((city.lng.toFloat() - minLng) / (maxLng - minLng)).coerceIn(0f, 1f) * w
                        val cy = (1f - (city.lat.toFloat() - minLat) / (maxLat - minLat)).coerceIn(0f, 1f) * h

                        // City point
                        drawCircle(
                            color = if (isSatelliteMode) Color(0xFF94A3B8) else Color(0xFF475569),
                            radius = 6f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.5f,
                            center = Offset(cx, cy)
                        )
                    }

                    // 4. Draw Active Shipments
                    activeShipments.forEach { shipment ->
                        val lat = shipment.latitude
                        val lng = shipment.longitude
                        val cx = ((lng.toFloat() - minLng) / (maxLng - minLng)).coerceIn(0f, 1f) * w
                        val cy = (1f - (lat.toFloat() - minLat) / (maxLat - minLat)).coerceIn(0f, 1f) * h

                        val isSelected = selectedShipmentId == shipment.id
                        val colorToUse = if (shipment.status == "IN_TRANSIT") TechGreen else NicaGoldAccent

                        // Pulse circle
                        drawCircle(
                            color = colorToUse.copy(alpha = if (isSelected) 0.45f else 0.25f),
                            radius = if (isSelected) 22f else 15f,
                            center = Offset(cx, cy)
                        )

                        // Ring
                        drawCircle(
                            color = colorToUse,
                            radius = 8f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )

                        // Inner dot
                        drawCircle(
                            color = Color.White,
                            radius = 3.5f,
                            center = Offset(cx, cy)
                        )
                    }
                }

                // Legend overlays
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(TechGreen))
                        Text("En Ruta (IN_TRANSIT)", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(NicaGoldAccent))
                        Text("Asignado (PENDIENTE)", fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // Nicaragua labels overlay
                cities.forEach { city ->
                    val cx = ((city.lng.toFloat() - minLng) / (maxLng - minLng)).coerceIn(0f, 1f)
                    val cy = (1f - (city.lat.toFloat() - minLat) / (maxLat - minLat)).coerceIn(0f, 1f)

                    if (cx > 0f && cy > 0f) {
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = ((cx * 280) - 20).dp,
                                    y = ((cy * 220) + 4).dp
                                )
                                .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = city.name,
                                fontSize = 8.sp,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Expandable details card representing selected shipment
            AnimatedVisibility(
                visible = selectedShipmentDetail != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                selectedShipmentDetail?.let { shipment ->
                    val carrierName = carriers.find { it.id == shipment.carrierId }?.name ?: shipment.carrierName ?: "NicaRuta Express"
                    val phoneCarrier = "+505 8824-110${shipment.carrierId ?: shipment.id}"
                    val plateNumber = carriers.find { it.id == shipment.carrierId }?.plate ?: "M 324-110"

                    Spacer(modifier = Modifier.height(14.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_map_selected_shipment_card"),
                        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NicaGoldAccent.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(NicaNavyPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalShipping,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "ID Envío: #${shipment.id}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkText
                                        )
                                        Text(
                                            text = "Conductor: $carrierName",
                                            fontSize = 11.sp,
                                            color = MutedText
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (shipment.status == "IN_TRANSIT") TechGreen.copy(alpha = 0.15f) else NicaGoldAccent.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (shipment.status == "IN_TRANSIT") "En Ruta" else "Creado",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (shipment.status == "IN_TRANSIT") TechGreen else NicaGoldAccent
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = BorderColor.copy(alpha = 0.3f)
                            )

                            // Origin Destination & Status Details
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ORIGEN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                                    Text(shipment.originAddress, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkText)
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.padding(horizontal = 8.dp).size(16.dp).align(Alignment.CenterVertically),
                                    tint = MutedText
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("DESTINO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                                    Text(shipment.destinationAddress, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkText)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("PLACA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                                    Text(plateNumber, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = DarkText)
                                }
                                Column {
                                    Text("PAQUETE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                                    Text(shipment.packageName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkText)
                                }
                                Column {
                                    Text("COBRO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MutedText)
                                    Text("C$ ${shipment.priceCordobas}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NicaNavyPrimary)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Contact Action Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { /* Contact Logic (Phone or SMS) */ },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Llamar ($phoneCarrier)", fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = { selectedShipmentId = null },
                                    modifier = Modifier.weight(0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BorderColor),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("Cerrar", fontSize = 11.sp, color = DarkText)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Help Hint Footer
            Text(
                text = "💡 Consejo para el Administrador: El radar de control muestra transportistas activos de NicaRuta Compartida. Toca en el indicador de vehículo en el mapa para desplegar su estado en tiempo real, placa de camión, volumen contratado y botón de comunicación directa.",
                fontSize = 10.sp,
                color = MutedText.copy(alpha = 0.8f),
                lineHeight = 14.sp
            )
        }
    }
}
