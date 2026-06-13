package com.nicaruta.app.features.transportista.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicaruta.app.data.Shipment
import com.nicaruta.app.viewmodel.NicaRutaViewModel
import com.nicaruta.app.viewmodel.UserRole
import com.nicaruta.app.ui.theme.*
import com.nicaruta.app.core.data.FirestoreVehicle
import com.nicaruta.app.ui.components.ConfirmationDialog
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

private fun getScheduledDateString(createdAt: Long): String {
    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
    // Red de transporte NicaRuta estima entrega a las 24 horas después del registro
    val scheduledTime = createdAt + (24 * 60 * 60 * 1000)
    return sdf.format(java.util.Date(scheduledTime))
}

private val LightBlueCard = Color(0xFFF0F9FF)

@Composable
fun TransportistaScreen(
    viewModel: NicaRutaViewModel,
    modifier: Modifier = Modifier
) {
    val shipments by viewModel.shipments.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val currentCarrier by viewModel.selectedSimulatedCarrier.collectAsState()

    var showScannerDialog by remember { mutableStateOf<Shipment?>(null) }
    var qrScannerText by remember { mutableStateOf("") }
    var isVerifyingQr by remember { mutableStateOf(false) }
    var signatureInput by remember { mutableStateOf("") }
    var carrierSubTab by remember { mutableStateOf("envíos") }

    var searchQuery by remember { mutableStateOf("") }
    var selectedDateFilter by remember { mutableStateOf("TODOS") } // "TODOS", "HOY", "MAÑANA", "ESTA_SEMANA"

    val todayStr = remember {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        sdf.format(java.util.Date())
    }
    val tomorrowStr = remember {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        val tomorrow = java.util.Date(System.currentTimeMillis() + 24 * 60 * 60 * 1000)
        sdf.format(tomorrow)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Segmented Sub-Tab Row Tracker for Carrier
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(LightBlueCard)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "envíos" to "Carga Encomendada",
                "vehículo" to "Mi Vehículo (Firestore)"
            ).forEach { (tabKey, tabLabel) ->
                val isSelected = carrierSubTab == tabKey
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) NicaNavyPrimary else Color.Transparent)
                        .clickable { carrierSubTab = tabKey }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tabLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else DarkText.copy(0.7f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (carrierSubTab == "vehículo") {
            CarrierVehicleManager(viewModel = viewModel)
        } else {
            // Transportista Profiler Panel
        if (currentCarrier == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(NicaNavyCard)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cargando perfil de Transportista...",
                    color = DarkText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("carrier_profile"),
                colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Transportista: ${currentCarrier!!.name}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Placa: ${currentCarrier!!.plate} | Dept: ${currentCarrier!!.department}",
                                fontSize = 13.sp,
                                color = MutedText
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (currentCarrier!!.isKycVerified) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFD1FAE5))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "KYC Verificado",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F766E)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFEF3C7))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "KYC Pendiente",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = BorderColor.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Valoración", fontSize = 11.sp, color = MutedText)
                            Text(
                                text = "${currentCarrier!!.rating} ★",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD97706)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Entregas", fontSize = 11.sp, color = MutedText)
                            Text(
                                text = "${currentCarrier!!.totalDeliveries}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Señal Claro/Tigo", fontSize = 11.sp, color = MutedText)
                            Text(
                                text = if (isOnline) "Activa-Online" else "OFFLINE Rural",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOnline) Color(0xFF0F766E) else Color(0xFFDC2626)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Check for active shipments in transit to show Google Maps
        val cargoList = shipments.filter { it.carrierId == currentCarrier?.id }
        
        val filteredCargoList = remember(cargoList, searchQuery, selectedDateFilter) {
            cargoList.filter { shipment ->
                val scheduledDateStr = getScheduledDateString(shipment.createdAt)
                
                val matchesQuery = if (searchQuery.isBlank()) {
                    true
                } else {
                    shipment.verificationCode.contains(searchQuery, ignoreCase = true) ||
                            scheduledDateStr.contains(searchQuery, ignoreCase = true) ||
                            shipment.packageName.contains(searchQuery, ignoreCase = true)
                }
                
                val matchesDateFilter = when (selectedDateFilter) {
                    "HOY" -> scheduledDateStr == todayStr
                    "MAÑANA" -> scheduledDateStr == tomorrowStr
                    "ESTA_SEMANA" -> {
                        val diff = shipment.createdAt + (24 * 60 * 60 * 1000) - System.currentTimeMillis()
                        diff in 0..(7 * 24 * 60 * 60 * 1000L)
                    }
                    else -> true
                }
                
                matchesQuery && matchesDateFilter
            }
        }

        val activeTransitShipment = cargoList.firstOrNull { it.status == "IN_TRANSIT" }
        if (activeTransitShipment != null) {
            Text(
                text = "Google Maps: Recorrido en Vivo",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            Spacer(modifier = Modifier.height(8.dp))
            GoogleMapsSimulation(
                shipment = activeTransitShipment,
                locationFlow = viewModel.observeFirestoreShipmentLocation(activeTransitShipment.id),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            )
        }

        // Assigned deliveries
        Text(
            text = "Mis Rutas y Entregas Asignadas",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar & Quick Filters container (Only visible if cargoList is not empty)
        if (cargoList.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("carrier_search_bar"),
                        placeholder = { Text("Buscar por código de seguimiento o fecha (dd/mm/aaaa)...", color = MutedText, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = NicaNavyPrimary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Limpiar",
                                        tint = MutedText
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NicaNavyPrimary,
                            unfocusedBorderColor = BorderColor.copy(alpha = 0.5f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = DarkText,
                            unfocusedTextColor = DarkText
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Filtros rápidos de Entrega Programada:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedText
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "TODOS" to "Todos",
                            "HOY" to "Hoy",
                            "MAÑANA" to "Mañana",
                            "ESTA_SEMANA" to "Esta Semana"
                        ).forEach { (filterKey, filterLabel) ->
                            val isSelected = selectedDateFilter == filterKey
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) NicaNavyPrimary else Color.White)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) NicaNavyPrimary else BorderColor.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedDateFilter = filterKey }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("filter_chip_$filterKey"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filterLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSelected) Color.White else DarkText
                                )
                            }
                        }
                    }
                }
            }
        }

        if (cargoList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tienes envíos asignados en este momento.\nPuedes asignarte uno desde el panel Admin o crear un nuevo envío.",
                    color = MutedText.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp
                )
            }
        } else if (filteredCargoList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(NicaNavyCard)
                    .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Sin Resultados",
                        tint = MutedText,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Ningún envío coincide con los filtros especificados.",
                        color = DarkText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Intenta buscar con otro término o consulta un rango de fecha distinto.",
                        color = MutedText,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            searchQuery = ""
                            selectedDateFilter = "TODOS"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.testTag("clear_filters_btn")
                    ) {
                        Text("Restablecer Filtros", fontSize = 12.sp)
                    }
                }
            }
        } else {
            filteredCargoList.forEach { shipment ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = shipment.verificationCode,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )
                            StatusBadge(status = shipment.status)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Ruta: ${shipment.originAddress} → ${shipment.destinationAddress}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = "Paquete: ${shipment.packageName}",
                            fontSize = 13.sp,
                            color = MutedText
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = "Fecha Programada",
                                tint = NicaNavyPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Entrega Programada: ${getScheduledDateString(shipment.createdAt)}",
                                fontSize = 12.sp,
                                color = DarkText,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (shipment.status == "ASSIGNED") {
                                Button(
                                    onClick = {
                                        viewModel.updateShipmentStatus(shipment.id, "IN_TRANSIT")
                                    },
                                    modifier = Modifier.weight(1f).testTag("iniciar_viaje_${shipment.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Iniciar Viaje", fontSize = 12.sp)
                                }
                            }

                            if (shipment.status == "IN_TRANSIT") {
                                Button(
                                    onClick = {
                                        showScannerDialog = shipment
                                        qrScannerText = ""
                                        signatureInput = ""
                                    },
                                    modifier = Modifier.weight(1f).testTag("confirmar_entrega_${shipment.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Escanear & Firmar", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Local Offline cache indicator
                        if (!shipment.isSyncedOffline) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFEE2E2))
                                    .padding(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = Color(0xFFB91C1C), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Pendiente de Sincronizar (Guardado en cola Room local por falla de red)",
                                        fontSize = 10.sp,
                                        color = Color(0xFFB91C1C),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        } // Close else block for carrierSubTab
    }

    // Dialog Scanner QR + Firma Comprobante Destinatario
    if (showScannerDialog != null) {
        val activeShipment = showScannerDialog!!
        val coroutineScope = rememberCoroutineScope()

        AlertDialog(
            onDismissRequest = { showScannerDialog = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = NicaNavyPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Escáner de Validación OCR / QR", color = DarkText, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Escanea el código QR del paquete asignado (${activeShipment.verificationCode}) para liberar la mercadería con firma.",
                        fontSize = 12.sp,
                        color = DarkText
                    )

                    // Real Android CameraX Preview Stream with auto QR scan analyzer + simulator bypass
                    CameraXPreview(
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        targetCode = activeShipment.verificationCode,
                        onQrScanned = { scannedCode ->
                            if (scannedCode.trim().equals(activeShipment.verificationCode.trim(), ignoreCase = true)) {
                                qrScannerText = scannedCode
                            }
                        }
                    )

                    if (isVerifyingQr) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NicaNavyPrimary)
                    }

                    OutlinedTextField(
                        value = qrScannerText,
                        onValueChange = { qrScannerText = it },
                        label = { Text("Código QR Escaneado / Manual") },
                        placeholder = { Text("Escanea o escribe el código: ${activeShipment.verificationCode}") },
                        modifier = Modifier.fillMaxWidth().testTag("qr_input_box"),
                        singleLine = true,
                        trailingIcon = {
                            if (qrScannerText.trim() == activeShipment.verificationCode.trim()) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Código Válido",
                                    tint = TechGreen
                                )
                            }
                        }
                    )

                    OutlinedTextField(
                        value = signatureInput,
                        onValueChange = { signatureInput = it },
                        label = { Text("Nombre / Firma de Conforme de Entrega") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (qrScannerText.trim() != activeShipment.verificationCode.trim()) {
                            // code mismatches
                            return@Button
                        }
                        coroutineScope.launch {
                            isVerifyingQr = true
                            // Execute our secure use-case and contact Pagadito gateway
                            viewModel.confirmDelivery(
                                activeShipment.id,
                                signature = if (signatureInput.isBlank()) "Recibido por destinatario" else "Firma: $signatureInput"
                            )
                            isVerifyingQr = false
                            showScannerDialog = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Validar y Completar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showScannerDialog = null }) {
                    Text("Retroceder")
                }
            },
            containerColor = NicaNavyCard
        )
    }
}

@Composable
fun StatusBadge(status: String) {
    val (text, bgColor, textColor) = when (status) {
        "CREATED_PAID" -> Triple("Creado & Pagado", Color(0xFFEFF6FF), Color(0xFF1D4ED8))
        "ASSIGNED" -> Triple("Asignado", Color(0xFFFEF3C7), Color(0xFFB45309))
        "IN_TRANSIT" -> Triple("En Tránsito", Color(0xFFECFDF5), Color(0xFF0F766E))
        "DELIVERED" -> Triple("Entregado", Color(0xFFD1FAE5), Color(0xFF065F46))
        else -> Triple(status, Color.LightGray, Color.DarkGray)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
fun CarrierVehicleManager(viewModel: NicaRutaViewModel) {
    val firestoreVehicles by viewModel.firestoreVehicles.collectAsState()
    val activeSession by viewModel.activeSession.collectAsState()
    val currentUserId = activeSession?.uid ?: "carrier_test_id"
    
    // Find if current user already has a vehicle registered in vehicles collection
    val myVehicle = firestoreVehicles.values.find { it.carrierId == currentUserId }
    
    var localPlate by remember { mutableStateOf("") }
    var localType by remember { mutableStateOf("Camión de 5 Toneladas") }
    var localMaxWeight by remember { mutableStateOf("5000") }
    var localRuc by remember { mutableStateOf("") }
    
    var showSuccessMessage by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = NicaNavyPrimary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Registro de Vehículo en Firestore",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
        }
        
        Text(
            text = "De acuerdo a las reglas de seguridad de Firestore, como TRANSPORTISTA tienes permiso exclusivo de añadir y modificar la ficha de tu unidad logística en la base de datos nacional.",
            fontSize = 12.sp,
            color = MutedText
        )
        
        if (myVehicle != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderColor.copy(0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mi Unidad Activa",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = NicaNavyPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFE0F2FE))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Firestore Guardado", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1))
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Número de Placa:", fontSize = 12.sp, color = MutedText)
                        Text(myVehicle.plateNumber, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkText)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tipo de Recurso:", fontSize = 12.sp, color = MutedText)
                        Text(myVehicle.vehicleType, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkText)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Número RUC Logístico:", fontSize = 12.sp, color = MutedText)
                        Text(myVehicle.rucLogistics ?: "No Asignado", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkText)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Carga Máxima Permitida:", fontSize = 12.sp, color = MutedText)
                        Text("${myVehicle.maxWeightKg} Kg", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkText)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estatus en Firestore:", fontSize = 12.sp, color = MutedText)
                        Text(
                            if (myVehicle.isAvailable) "Disponible para asignaciones" else "En trayecto de entrega",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (myVehicle.isAvailable) TechGreen else NicaGoldAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { showDeleteConfirmation = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.align(Alignment.End).testTag("delete_vehicle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eliminar Vehículo", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showDeleteConfirmation) {
                ConfirmationDialog(
                    title = "Confirmar Eliminación",
                    message = "¿Estás totalmente seguro de que deseas eliminar este vehículo de la red de NicaRuta? Esta acción es irreversible y tu unidad no estará disponible para nuevas asignaciones.",
                    confirmText = "Sí, Eliminar",
                    cancelText = "Cancelar",
                    onConfirm = {
                        viewModel.deleteVehicle(myVehicle.vehicleId)
                        showDeleteConfirmation = false
                    },
                    onDismiss = {
                        showDeleteConfirmation = false
                    },
                    confirmButtonColor = Color(0xFFEF4444),
                    confirmTestTag = "confirm_delete_vehicle",
                    cancelTestTag = "cancel_delete_vehicle"
                )
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderColor.copy(0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Añadir Ficha de Vehículo",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    
                    OutlinedTextField(
                        value = localPlate,
                        onValueChange = { localPlate = it },
                        label = { Text("Número de Placa (Ej: M 12938)") },
                        modifier = Modifier.fillMaxWidth().testTag("vehicle_plate_input")
                    )

                    OutlinedTextField(
                        value = localRuc,
                        onValueChange = { localRuc = it },
                        label = { Text("Número de RUC Comercial") },
                        modifier = Modifier.fillMaxWidth().testTag("vehicle_ruc_input")
                    )

                    OutlinedTextField(
                        value = localType,
                        onValueChange = { localType = it },
                        label = { Text("Tipo de Unidad (Ej: Rastra, Furgón)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = localMaxWeight,
                        onValueChange = { localMaxWeight = it },
                        label = { Text("Carga Máxima en Kg (Ej: 8000)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Button(
                        onClick = {
                            if (localPlate.isNotBlank()) {
                                val maxW = localMaxWeight.toDoubleOrNull() ?: 5000.0
                                val newVehicle = FirestoreVehicle(
                                    vehicleId = "v_" + System.currentTimeMillis().toString(),
                                    carrierId = currentUserId,
                                    plateNumber = localPlate,
                                    vehicleType = localType,
                                    maxWeightKg = maxW,
                                    isAvailable = true,
                                    rucLogistics = if (localRuc.isBlank()) null else localRuc,
                                    status = "ACTIVO"
                                )
                                viewModel.registerVehicle(newVehicle)
                                showSuccessMessage = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                        modifier = Modifier.align(Alignment.End).testTag("save_vehicle_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Guardar en Firestore", color = Color.White)
                    }
                }
            }
        }
        
        if (showSuccessMessage) {
            Snackbar(
                action = {
                    TextButton(onClick = { showSuccessMessage = false }) {
                        Text("Cerrar", color = Color.White)
                    }
                },
                modifier = Modifier.padding(8.dp)
            ) {
                Text("Vehículo guardado exitosamente en la colección /vehicles de Firestore.")
            }
        }
    }
}
