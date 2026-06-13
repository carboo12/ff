package com.nicaruta.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CellTower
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nicaruta.app.features.cliente.ui.ClienteScreen
import com.nicaruta.app.features.transportista.ui.TransportistaScreen
import com.nicaruta.app.features.admin.ui.AdminDashboardScreen
import com.nicaruta.app.features.admin.ui.DocsScreen
import com.nicaruta.app.ui.theme.*
import com.nicaruta.app.viewmodel.NicaRutaViewModel
import com.nicaruta.app.viewmodel.UserRole
import com.nicaruta.app.data.SyncState
import com.nicaruta.app.ui.SyncStatusIndicator
import com.nicaruta.app.ui.NavigationHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: NicaRutaViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            MyApplicationTheme(darkTheme = isDarkMode) {
                MainAppContent(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(viewModel: NicaRutaViewModel) {
    val activeRole by viewModel.currentRole.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val activeSession by viewModel.activeSession.collectAsState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(NicaNavyBg),
        topBar = {
            Column(
                modifier = Modifier
                    .background(NicaNavyBg)
                    .statusBarsPadding()
            ) {
                // Main Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "NicaRuta Compartida",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "SaaS de Logística para Nicaragua",
                            fontSize = 11.sp,
                            color = NicaNavySecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Actions Row: Dark Mode & Connection Status Switcher
                    Row(
                        modifier = Modifier,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isDarkModeSec by viewModel.isDarkMode.collectAsState()
                        IconButton(
                            onClick = { viewModel.toggleDarkMode() },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NicaNavySecondary.copy(alpha = 0.15f))
                                .testTag("toggle_dark_mode_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkModeSec) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Modo noche/día",
                                tint = NicaGoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Simulated Rural Telecommunications Connection Switch
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isOnline) TechGreen.copy(alpha = 0.15f) else Color.Red.copy(alpha = 0.15f))
                                .clickable { viewModel.setOnlineStatus(!isOnline) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Default.SignalCellular4Bar else Icons.Default.SignalCellularConnectedNoInternet4Bar,
                                contentDescription = "Conexión",
                                tint = if (isOnline) TechGreen else Color.Red,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isOnline) "Claro/Tigo" else "Sin Señal",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOnline) TechGreen else Color.Red
                            )
                        }
                    }
                }

                // Global synchronization indicator bar
                AnimatedVisibility(syncState is SyncState.Syncing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NicaNavySecondary.copy(alpha = 0.2f))
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = NicaNavySecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sincronizando de forma segura datos locales con Firestore...",
                                fontSize = 11.sp,
                                color = NicaNavySecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Horizontal Actors navigation bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.02f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val session = activeSession
                    if (session == null) {
                        ActorTab(
                            label = "Firma Cliente",
                            active = activeRole == UserRole.CLIENTE,
                            icon = Icons.Default.Person,
                            tag = "tab_cliente_btn",
                            onClick = { viewModel.setRole(UserRole.CLIENTE) }
                        )
                        ActorTab(
                            label = "Transportista",
                            active = activeRole == UserRole.TRANSPORTISTA,
                            icon = Icons.Default.LocalShipping,
                            tag = "tab_transportista_btn",
                            onClick = { viewModel.setRole(UserRole.TRANSPORTISTA) }
                        )
                        ActorTab(
                            label = "SaaS Admin",
                            active = activeRole == UserRole.ADMIN,
                            icon = Icons.Default.AdminPanelSettings,
                            tag = "tab_admin_btn",
                            onClick = { viewModel.setRole(UserRole.ADMIN) }
                        )
                    } else {
                        // User is authenticated! Conditionally render dashboards based on user role claim
                        val roleNormalized = session.role.uppercase()
                        if (roleNormalized == "CLIENT" || roleNormalized == "CLIENTE") {
                            ActorTab(
                                label = "Panel Cliente",
                                active = activeRole == UserRole.CLIENTE,
                                icon = Icons.Default.Person,
                                tag = "tab_cliente_btn",
                                onClick = { viewModel.setRole(UserRole.CLIENTE) }
                            )
                        } else if (roleNormalized == "CARRIER" || roleNormalized == "TRANSPORTISTA") {
                            ActorTab(
                                label = "Panel Transportista",
                                active = activeRole == UserRole.TRANSPORTISTA,
                                icon = Icons.Default.LocalShipping,
                                tag = "tab_transportista_btn",
                                onClick = { viewModel.setRole(UserRole.TRANSPORTISTA) }
                            )
                        } else if (roleNormalized == "ADMIN") {
                            ActorTab(
                                label = "Panel Administrador",
                                active = activeRole == UserRole.ADMIN,
                                icon = Icons.Default.AdminPanelSettings,
                                tag = "tab_admin_btn",
                                onClick = { viewModel.setRole(UserRole.ADMIN) }
                            )
                        }
                    }

                    ActorTab(
                        label = "Mi Perfil",
                        active = activeRole == UserRole.PERFIL,
                        icon = Icons.Default.AccountCircle,
                        tag = "tab_perfil_btn",
                        onClick = { viewModel.setRole(UserRole.PERFIL) }
                    )
                    ActorTab(
                        label = "Especificaciones SaaS",
                        active = activeRole == UserRole.DOCS,
                        icon = Icons.Default.Info,
                        tag = "tab_docs_btn",
                        onClick = { viewModel.setRole(UserRole.DOCS) }
                    )
                }
            }
        },
        bottomBar = {
            // Respect Notch & Navigation Safe Areas bottom bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NicaNavyBg)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "NicaRuta SaaS v1.0.0 • Managua, Nicaragua",
                    fontSize = 11.sp,
                    color = LightText.copy(alpha = 0.4f)
                )
            }
        },
        containerColor = NicaNavyBg
    ) { innerPadding ->
        val errorMessage by viewModel.errorMessage.collectAsState()

        if (errorMessage != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearErrorMessage() },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Error",
                            tint = Color(0xFFDC2626)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Alerta de Transacción", fontWeight = FontWeight.Bold, color = DarkText)
                    }
                },
                text = {
                    Text(
                        text = errorMessage ?: "",
                        fontSize = 13.sp,
                        color = DarkText
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.clearErrorMessage() },
                        colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Entendido", color = Color.White)
                    }
                },
                containerColor = NicaNavyCard
            )
        }

        // Render view content based on role with global SyncStatusIndicator
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(NicaNavyBg)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SyncStatusIndicator(viewModel = viewModel)

            Box(
                modifier = Modifier.weight(1f)
            ) {
                NavigationHost(
                    currentRole = activeRole,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun ActorTab(
    label: String,
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) NicaNavyPrimary.copy(alpha = 0.3f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) NicaNavySecondary else LightText.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (active) Color.White else LightText.copy(alpha = 0.6f),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
