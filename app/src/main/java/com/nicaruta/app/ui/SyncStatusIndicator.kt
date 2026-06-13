package com.nicaruta.app.ui

import androidx.compose.animation.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicaruta.app.data.SyncState
import com.nicaruta.app.viewmodel.NicaRutaViewModel
import com.nicaruta.app.ui.theme.*

@Composable
fun SyncStatusIndicator(
    viewModel: NicaRutaViewModel,
    modifier: Modifier = Modifier
) {
    val shipments by viewModel.shipments.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()

    var isExpanded by remember { mutableStateOf(false) }

    // Count how many shipments are currently locally saved but not yet synced to remote Firestore.
    val unsyncedCount = remember(shipments) {
        shipments.count { !it.isSyncedOffline }
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("sync_status_indicator"),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    syncState is SyncState.Syncing -> Color(0xFFEFF6FF) // light blue
                    unsyncedCount > 0 -> Color(0xFFFFFBEB) // warm amber
                    !isOnline -> Color(0xFFFEF2F2) // soft red
                    else -> NicaNavyCard
                }
            ),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = when {
                    syncState is SyncState.Syncing -> Color(0xFF60A5FA)
                    unsyncedCount > 0 -> Color(0xFFFBBF24)
                    !isOnline -> Color(0xFFF87171)
                    else -> BorderColor.copy(alpha = 0.4f)
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { isExpanded = !isExpanded }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        syncState is SyncState.Syncing -> Color(0xFFDBEAFE)
                                        unsyncedCount > 0 -> Color(0xFFFEF3C7)
                                        !isOnline -> Color(0xFFFEE2E2)
                                        else -> Color(0xFFD1FAE5)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    syncState is SyncState.Syncing -> Icons.Default.Sync
                                    unsyncedCount > 0 -> Icons.Default.CloudUpload
                                    !isOnline -> Icons.Default.CloudOff
                                    else -> Icons.Default.CloudDone
                                },
                                contentDescription = "Sync State Icon",
                                tint = when {
                                    syncState is SyncState.Syncing -> Color(0xFF1D4ED8)
                                    unsyncedCount > 0 -> Color(0xFFB45309)
                                    !isOnline -> Color(0xFFB91C1C)
                                    else -> Color(0xFF047857)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = when {
                                        syncState is SyncState.Syncing -> "Sincronizando con Firestore..."
                                        unsyncedCount > 0 -> "Datos pendientes de subida ($unsyncedCount)"
                                        !isOnline -> "Modo Offline (Señal Claro/Tigo caída)"
                                        else -> "Base de datos al día con la nube"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        syncState is SyncState.Syncing -> Color(0xFF1E3A8A)
                                        unsyncedCount > 0 -> Color(0xFF78350F)
                                        !isOnline -> Color(0xFF7F1D1D)
                                        else -> DarkText
                                    }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Detalles",
                                    tint = MutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = when {
                                    syncState is SyncState.Syncing -> "Subiendo cola de Room a Firestore..."
                                    unsyncedCount > 0 -> "Se subirán automáticamente cuando vuelvas a tener señal."
                                    !isOnline -> "Los cambios se guardan localmente en Room de forma segura."
                                    else -> "Todos los pedidos locales están respaldados en Firestore."
                                },
                                fontSize = 11.sp,
                                color = when {
                                    unsyncedCount > 0 -> Color(0xFF92400E)
                                    !isOnline -> Color(0xFF991B1B)
                                    else -> MutedText
                                }
                            )
                        }
                    }

                    // Synchronization execution trigger button
                    if (unsyncedCount > 0 && isOnline && syncState !is SyncState.Syncing) {
                        Button(
                            onClick = { viewModel.triggerOfflineSync() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("manual_sync_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Subir Ahora", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                if (isExpanded) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = BorderColor.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Cola de Sincronización & Transacciones (SQLite Room)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    if (shipments.isEmpty() && transactions.isEmpty()) {
                        Text(
                            text = "No hay registros locales en caché.",
                            fontSize = 11.sp,
                            color = MutedText
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // Local Shipments in Cache
                            shipments.forEach { shipment ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SurfaceVariant.copy(alpha = 0.5f))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${shipment.packageName} \u2022 ${shipment.verificationCode}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkText
                                        )
                                        Text(
                                            text = "Ruta: ${shipment.originAddress} \u2192 ${shipment.destinationAddress} | C$ ${shipment.priceCordobas}",
                                            fontSize = 10.sp,
                                            color = MutedText
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (shipment.isSyncedOffline) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Sincronizado",
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Sincronizado", fontSize = 10.sp, color = Color(0xFF10B981))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CloudOff,
                                                contentDescription = "En Caché Local",
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("En Caché Local", fontSize = 10.sp, color = Color(0xFFFBBF24))
                                        }
                                    }
                                }
                            }

                            // Local Payment Transactions in Cache
                            transactions.forEach { tx ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SurfaceVariant.copy(alpha = 0.3f))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Pago: ${tx.transactionId}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkText
                                        )
                                        Text(
                                            text = "Monto: C$ ${tx.amount} \u2022 Estado: ${tx.status}",
                                            fontSize = 10.sp,
                                            color = MutedText
                                        )
                                    }

                                    val isSynced = shipments.firstOrNull { it.paymentTransactionId == tx.transactionId }?.isSyncedOffline ?: true
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isSynced) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Nube",
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Nube S2S", fontSize = 10.sp, color = Color(0xFF10B981))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = "Espera",
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("En Cola", fontSize = 10.sp, color = Color(0xFFFBBF24))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
