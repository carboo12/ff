package com.nicaruta.app.features.cliente.ui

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicaruta.app.data.Shipment
import com.nicaruta.app.viewmodel.NicaRutaViewModel
import com.nicaruta.app.viewmodel.UserRole
import com.nicaruta.app.ui.theme.*
import com.nicaruta.app.ui.components.ConfirmationDialog
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.random.Random

private val LightBlueCard = Color(0xFFF0F9FF)

@Composable
fun ClienteScreen(
    viewModel: NicaRutaViewModel,
    modifier: Modifier = Modifier
) {
    val shipments by viewModel.shipments.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var clientSubTab by remember { mutableStateOf("envíos") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Segmented Sub-Tab Row Tracker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(LightBlueCard)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "envíos" to "Mis Envíos Activos",
                "vehículos" to "Flotas Disponibles (Firestore)"
            ).forEach { (tabKey, tabLabel) ->
                val isSelected = clientSubTab == tabKey
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) NicaNavyPrimary else Color.Transparent)
                        .clickable { clientSubTab = tabKey }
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

        if (clientSubTab == "vehículos") {
            FirestoreVehiclesList(viewModel = viewModel)
        } else {
            // Hero Card (Clean Utility Section)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(NicaNavySecondary)
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = "Logística Express de Nicaragua",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkBlueText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Envía mercadería de forma confiable entre departamentos mediante transportistas verificados por KYC.",
                    fontSize = 13.sp,
                    color = DarkBlueText.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.testTag("nuevo_envio_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Nuevo Envío",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Crear Nuevo Envío", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Envios activos header
        Text(
            text = "Mis Envíos y Seguimiento",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (shipments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tienes envíos registrados. Comienza creando uno nuevo arriba.",
                    color = MutedText.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            shipments.forEach { shipment ->
                ShipmentClientCard(shipment = shipment, onClick = {
                    viewModel.setSelectedShipment(shipment)
                })
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        } // Close else block for clientSubTab
    }

    // Dialogo Creacion Envío + Integracion Pagadito
    if (showCreateDialog) {
        PagaditoCreationDialog(
            isOnline = isOnline,
            onDismiss = { showCreateDialog = false },
            onSubmit = {
                showCreateDialog = false
            }
        )
    }

    // Detalle de Seguimiento con GPS en tiempo real
    val selectedShipment by viewModel.selectedShipment.collectAsState()
    if (selectedShipment != null && viewModel.currentRole.value == UserRole.CLIENTE) {
        SelectedShipmentDetailDialog(
            shipment = selectedShipment!!,
            onDismiss = { viewModel.setSelectedShipment(null) },
            onCancelShipment = { id -> viewModel.cancelShipment(id) }
        )
    }
}

@Composable
fun ShipmentClientCard(
    shipment: Shipment,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("shipment_card_${shipment.id}"),
        colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (shipment.status == "IN_TRANSIT") 1.5.dp else 1.dp,
            color = if (shipment.status == "IN_TRANSIT") NicaNavyPrimary else BorderColor.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalShipping,
                        contentDescription = "Envio",
                        tint = NicaNavyPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = shipment.verificationCode,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                }

                // Estatus
                StatusBadge(status = shipment.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${shipment.originAddress} → ${shipment.destinationAddress}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Paquete: ${shipment.packageName}",
                fontSize = 13.sp,
                color = MutedText
            )

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(color = BorderColor.copy(alpha = 0.3f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monto: C$ ${shipment.priceCordobas}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NicaNavyPrimary
                )

                Text(
                    text = "Transacción: ${shipment.paymentTransactionId ?: "N/D"}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MutedText.copy(alpha = 0.6f)
                )
            }
        }
    }
}

// Dialogo Simulación de Pago Seguro con Pagadito S2S
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagaditoCreationDialog(
    isOnline: Boolean,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    creationViewModel: com.nicaruta.app.features.cliente.viewmodel.ShipmentCreationViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val state by creationViewModel.uiState.collectAsState()
    val departments = listOf("Managua", "Masaya", "Granada", "Rivas", "León", "Estelí", "Jinotega", "Matagalpa")

    var cardNumber by remember { mutableStateOf("") }
    var pinRef by remember { mutableStateOf("") }

    LaunchedEffect(state.paymentSuccessToken) {
        if (state.paymentSuccessToken != null) {
            onSubmit()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Payment,
                    contentDescription = null,
                    tint = NicaGoldAccent
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = if (!state.showPaymentSandbox) "1. Registrar Mercadería" else "2. Pasarela Pagadito S2S")
            }
        },
        text = {
            if (!state.showPaymentSandbox) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.senderName,
                        onValueChange = { creationViewModel.updateSender(it) },
                        label = { Text("Nombre Remitente") },
                        isError = state.senderName.isNotEmpty() && !state.isSenderValid,
                        supportingText = {
                            if (state.senderName.isNotEmpty() && !state.isSenderValid) {
                                Text("Mínimo 3 letras", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("sender_input")
                    )

                    OutlinedTextField(
                        value = state.recipientName,
                        onValueChange = { creationViewModel.updateRecipient(it) },
                        label = { Text("Nombre Destinatario") },
                        isError = state.recipientName.isNotEmpty() && !state.isRecipientValid,
                        supportingText = {
                            if (state.recipientName.isNotEmpty() && !state.isRecipientValid) {
                                Text("Mínimo 3 letras", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("recipient_input")
                    )

                    OutlinedTextField(
                        value = state.packageName,
                        onValueChange = { creationViewModel.updatePackage(it) },
                        label = { Text("Descripción Paquete") },
                        isError = state.packageName.isNotEmpty() && !state.isPackageValid,
                        supportingText = {
                            if (state.packageName.isNotEmpty() && !state.isPackageValid) {
                                Text("Requerido (mín. 3 letras)", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("package_input")
                    )

                    Text("Origen de Envío:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        departments.forEach { dept ->
                            val selected = state.originDepartment == dept
                            FilterChip(
                                selected = selected,
                                onClick = { creationViewModel.updateOrigin(dept) },
                                label = { Text(dept) },
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }

                    Text("Destino de Entrega:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        departments.forEach { dept ->
                            val selected = state.destinationDepartment == dept
                            FilterChip(
                                selected = selected,
                                onClick = { creationViewModel.updateDestination(dept) },
                                label = { Text(dept) },
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.priceInputString,
                        onValueChange = { creationViewModel.updatePriceString(it) },
                        label = { Text("Costo Estimado (C$)") },
                        isError = !state.isPriceValid,
                        supportingText = {
                            if (!state.isPriceValid) {
                                Text("Debe ser mayor o igual a C$ 50", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    state.errorDisplayMessage?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFFD97706)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Conexión Encriptada Pagadito S2S. El servidor central de NicaRuta validará el token criptográfico.",
                                fontSize = 11.sp,
                                color = Color(0xFF92400E)
                            )
                        }
                    }

                    Text(
                        text = "Total a Pagar: C$ ${state.priceInputString}.00 MGA",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )

                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { cardNumber = it },
                        label = { Text("Número de Tarjeta de Crédito (Simulada)") },
                        modifier = Modifier.fillMaxWidth().testTag("credit_card_input")
                    )

                    OutlinedTextField(
                        value = pinRef,
                        onValueChange = { pinRef = it },
                        label = { Text("Código de Seguridad CVV") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.isLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NicaNavyPrimary)
                        Text(
                            text = "Estableciendo Handshake de Seguridad con Pagadito Gateway Nicaragua...",
                            fontSize = 11.sp,
                            color = NicaNavyPrimary
                        )
                    }

                    state.errorDisplayMessage?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            if (!state.showPaymentSandbox) {
                Button(
                    onClick = { creationViewModel.proceedToPayment() },
                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary)
                ) {
                    Text("Continuar a Pagadito")
                }
            } else {
                Button(
                    onClick = { creationViewModel.authorizePaymentAndRegister(isOnline) },
                    enabled = !state.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Autorizar Pago", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (state.showPaymentSandbox) {
                        creationViewModel.goBackToDetails()
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(if (state.showPaymentSandbox) "Atrás" else "Cancelar")
            }
        },
        containerColor = NicaNavyCard
    )
}

// Dialogo de Detalle y Seguimiento GPS en Tiempo Real
@Composable
fun SelectedShipmentDetailDialog(
    shipment: Shipment,
    onDismiss: () -> Unit,
    onCancelShipment: (Int) -> Unit
) {
    var showCancelConfirmation by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Map,
                    contentDescription = null,
                    tint = NicaNavyPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Ruta: ${shipment.verificationCode}", color = DarkText, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1E293B))
                        .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                ) {
                    // Custom Draw Canvas matching Nicaragua Central Highway Roadmap Grid
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Draw Road Lines
                        val roadColor = Color(0xFF475569)
                        drawLine(
                            color = roadColor,
                            start = androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.8f),
                            end = androidx.compose.ui.geometry.Offset(w * 0.85f, h * 0.2f),
                            strokeWidth = 24f
                        )
                        drawLine(
                            color = Color.White,
                            start = androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.8f),
                            end = androidx.compose.ui.geometry.Offset(w * 0.85f, h * 0.2f),
                            strokeWidth = 2f,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                        )

                        // Origin Circle (Golden accent indicator)
                        drawCircle(
                            color = NicaGoldAccent,
                            radius = 16f,
                            center = androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.77f)
                        )

                        // Destination Circle (Primary indicators)
                        drawCircle(
                            color = TechGreen,
                            radius = 16f,
                            center = androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.23f)
                        )

                        // Active Truck position in real-time simulation based on latitude
                        val normalizedProgress = when (shipment.status) {
                            "CREATED_PAID" -> 0.05f
                            "ASSIGNED" -> 0.1f
                            "IN_TRANSIT" -> {
                                val percentage = ((shipment.latitude - 11.0) / 2.5).coerceIn(0.15, 0.85).toFloat()
                                percentage
                            }
                            "DELIVERED" -> 0.9f
                            else -> 0.05f
                        }

                        val truckX = w * (0.15f + (normalizedProgress * 0.7f))
                        val truckY = h * (0.8f - (normalizedProgress * 0.6f))

                        drawCircle(
                            color = NicaNavyPrimary,
                            radius = 24f,
                            center = androidx.compose.ui.geometry.Offset(truckX, truckY)
                        )
                        // inner core pulse
                        drawCircle(
                            color = Color.White,
                            radius = 10f,
                            center = androidx.compose.ui.geometry.Offset(truckX, truckY)
                        )
                    }

                    // Floating text overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "GPS en Vivo: Carretera Panamericana",
                            fontSize = 9.sp,
                            color = NicaNavySecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "${shipment.status}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (shipment.status == "IN_TRANSIT") NicaNavySecondary else Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoTile(
                        label = "Origen",
                        value = shipment.originAddress,
                        imageVector = Icons.Default.LocationOn,
                        modifier = Modifier.weight(1f)
                    )
                    InfoTile(
                        label = "Destino",
                        value = shipment.destinationAddress,
                        imageVector = Icons.Default.Flag,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Detalles del Transporte",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = NicaNavyPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Socio Conductor: ${shipment.carrierName ?: "Asignando Transportista..."}",
                                fontSize = 13.sp,
                                color = DarkText,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PinDrop,
                                contentDescription = null,
                                tint = NicaNavyPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Coordenadas: Lat ${"%.4f".format(shipment.latitude)}, Lng ${"%.4f".format(shipment.longitude)}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MutedText
                            )
                        }

                        if (shipment.signatureBase64 != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = BorderColor.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Comprobación del Destinatario:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F766E)
                            )
                            Text(
                                text = shipment.signatureBase64,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = DarkText
                            )
                        }
                    }
                }

                if (shipment.status == "IN_TRANSIT") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NicaNavySecondary)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = NicaNavyPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Camión transitando. Las coordenadas se actualizan automáticamente cada 3s.",
                                fontSize = 11.sp,
                                color = DarkBlueText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val context = androidx.compose.ui.platform.LocalContext.current
                Button(
                    onClick = {
                        com.nicaruta.app.core.utils.PdfExporter.generateAndSavePdf(context, shipment)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TechGreen),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_pdf_btn_${shipment.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Exportar PDF",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Descargar Comprobante PDF", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Cerrar", color = Color.White)
            }
        },
        dismissButton = {
            if (shipment.status != "DELIVERED" && shipment.status != "CANCELADO") {
                Button(
                    onClick = { showCancelConfirmation = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.testTag("cancel_shipment_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cancel,
                        contentDescription = "Cancelar",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cancelar Envío", color = Color.White)
                }
            }
        },
        containerColor = NicaNavyCard
    )

    if (showCancelConfirmation) {
        ConfirmationDialog(
            title = "Confirmar Cancelación",
            message = "¿Estás totalmente seguro de que deseas cancelar este envío? Esta acción detendrá el rastreo logístico y marcará el pedido como CANCELADO permanentemente.",
            confirmText = "Sí, Cancelar",
            cancelText = "No, Volver",
            onConfirm = {
                onCancelShipment(shipment.id)
                showCancelConfirmation = false
                onDismiss()
            },
            onDismiss = {
                showCancelConfirmation = false
            },
            confirmButtonColor = Color(0xFFEF4444),
            confirmTestTag = "confirm_cancel_shipment",
            cancelTestTag = "cancel_cancel_shipment"
        )
    }
}

@Composable
fun InfoTile(
    label: String,
    value: String,
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = null,
                    tint = NicaNavyPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = label, fontSize = 11.sp, color = MutedText)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkText)
        }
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
fun FirestoreVehiclesList(viewModel: NicaRutaViewModel) {
    val firestoreVehicles by viewModel.firestoreVehicles.collectAsState()
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Transportes de Carga Registrados",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )
        Text(
            text = "Estos vehículos están sincronizados en tiempo real mediante Firestore (/vehicles) y listos para rutas interdepartamentales de Nicaragua con protección de claim KYC.",
            fontSize = 12.sp,
            color = MutedText
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        if (firestoreVehicles.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No hay vehículos de carga activos en la red.", fontSize = 12.sp, color = MutedText.copy(alpha = 0.7f))
            }
        } else {
            firestoreVehicles.values.forEach { vehicle ->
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = NicaNavyPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = vehicle.plateNumber,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkText
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (vehicle.isAvailable) Color(0xFFD1FAE5) else Color(0xFFE5E7EB))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (vehicle.isAvailable) "DISPONIBLE" else "EN RUTA",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (vehicle.isAvailable) Color(0xFF065F46) else Color(0xFF374151)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Divider(color = BorderColor.copy(0.2f), modifier = Modifier.padding(vertical = 4.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Tipo: ${vehicle.vehicleType}", fontSize = 12.sp, color = DarkText)
                            Text(text = "RUC: ${vehicle.rucLogistics ?: "Verificando"}", fontSize = 11.sp, color = MutedText)
                        }
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(text = "Carga Máxima: ${vehicle.maxWeightKg} Kg", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = NicaNavyPrimary)
                    }
                }
            }
        }
    }
}
