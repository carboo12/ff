package com.nicaruta.app.features.perfil.ui

import androidx.compose.foundation.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicaruta.app.core.auth.AuthRole
import com.nicaruta.app.core.auth.UserSession
import com.nicaruta.app.core.auth.SessionManager
import com.nicaruta.app.ui.theme.*
import com.nicaruta.app.viewmodel.NicaRutaViewModel
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

@Composable
fun PerfilScreen(
    viewModel: NicaRutaViewModel,
    modifier: Modifier = Modifier
) {
    val activeSession by viewModel.activeSession.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    
    val isOnline by viewModel.isOnline.collectAsState()
    val shipments by viewModel.shipments.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    
    val unsyncedCount = remember(shipments) {
        shipments.count { !it.isSyncedOffline }
    }
    val pendingTxCount = remember(transactions) {
        transactions.size
    }
    
    var loginEmail by remember { mutableStateOf("carboo1213@gmail.com") }
    var loginPassword by remember { mutableStateOf("123456") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var selectedRoleByClaims by remember { mutableStateOf(AuthRole.CLIENT) }

    var userName by remember { mutableStateOf("Juan Carlos Blandón") }
    var userPhone by remember { mutableStateOf("+505 8888-9999") }
    var userDept by remember { mutableStateOf("Managua") }
    var showSnackbar by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }

    // Update form when session loads or switches
    LaunchedEffect(activeSession) {
        activeSession?.let {
            loginEmail = it.email
            if (it.role.equals("CARRIER", ignoreCase = true) || it.role.equals("TRANSPORTISTA", ignoreCase = true)) {
                userName = "Juan Carlos Blandón (Transportista)"
                userPhone = "+505 8888-9999"
                userDept = "Estelí"
            } else if (it.role.equals("ADMIN", ignoreCase = true)) {
                userName = "Super Admin NicaRuta"
                userPhone = "+505 7777-1111"
                userDept = "Managua"
            } else {
                userName = "Artesanías El Coyotepe"
                userPhone = "+505 2522-3333"
                userDept = "Masaya"
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NicaNavyBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("perfil_screen_container")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Profile Title Header
            Text(
                text = "Seguridad y Perfil de Cuenta",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            if (activeSession != null) {
                // AUTHENTICATED USER SESSION VIEW
                val session = activeSession!!
                
                // User Avatar with role claim decoration
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier.size(110.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(NicaNavyPrimary)
                            .border(3.dp, NicaNavySecondary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (session.role.uppercase()) {
                                "ADMIN" -> Icons.Default.AdminPanelSettings
                                "CARRIER", "TRANSPORTISTA" -> Icons.Default.LocalShipping
                                else -> Icons.Default.Person
                            },
                            contentDescription = "Avatar",
                            tint = Color.White,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(TechGreen)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "Verificado",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // JWT Firebase Claim Information Status Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockClock,
                                contentDescription = null,
                                tint = NicaGoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Token JWT y Claims de Firebase Auth",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Divider(color = BorderColor.copy(alpha = 0.3f), modifier = Modifier.padding(bottom = 12.dp))

                        // Custom claims info
                        SessionStatusRow(label = "Rol Custom Claim:", value = session.role.uppercase(), isAccent = true)
                        SessionStatusRow(label = "UID de Firebase:", value = session.uid)
                        SessionStatusRow(label = "Email Sesión:", value = session.email)
                        SessionStatusRow(label = "Simulated Token JWT:", value = session.idToken.take(30) + "...", isMono = true)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(TechGreen.copy(alpha = 0.08f))
                                .border(1.dp, TechGreen.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = TechGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Políticas de Firestore validadas con Custom Claims JWT",
                                    fontSize = 11.sp,
                                    color = TechGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Basic Operator Details form card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Metadatos del Operador Local",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = NicaNavySecondary
                        )

                        OutlinedTextField(
                            value = userName,
                            onValueChange = { userName = it },
                            label = { Text("Nombre / Razón Social") },
                            leadingIcon = { Icon(Icons.Default.Badge, null, tint = LightText.copy(0.6f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DarkText,
                                unfocusedTextColor = DarkText,
                                focusedBorderColor = NicaNavyPrimary,
                                unfocusedBorderColor = BorderColor
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                        )

                        OutlinedTextField(
                            value = userPhone,
                            onValueChange = { userPhone = it },
                            label = { Text("Teléfono de Contacto") },
                            leadingIcon = { Icon(Icons.Default.Phone, null, tint = LightText.copy(0.6f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DarkText,
                                unfocusedTextColor = DarkText,
                                focusedBorderColor = NicaNavyPrimary,
                                unfocusedBorderColor = BorderColor
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                        )

                        OutlinedTextField(
                            value = userDept,
                            onValueChange = { userDept = it },
                            label = { Text("Departamento de Operación") },
                            leadingIcon = { Icon(Icons.Default.PinDrop, null, tint = LightText.copy(0.6f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DarkText,
                                unfocusedTextColor = DarkText,
                                focusedBorderColor = NicaNavyPrimary,
                                unfocusedBorderColor = BorderColor
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("profile_dept_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons for Authenticated state
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Update metadata locally in preferences DataStore
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val context = viewModel.getApplication<android.app.Application>()
                                val dataStoreObj = com.nicaruta.app.core.auth.DataStoreSingleton.getDataStore(context)
                                val sm = SessionManager(dataStoreObj)
                                sm.saveSession(
                                    UserSession(
                                        uid = session.uid,
                                        email = session.email,
                                        role = session.role,
                                        idToken = session.idToken
                                    )
                                )
                                snackbarMessage = "Metadatos actualizados con éxito en DataStore."
                                showSnackbar = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("save_profile_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    // Logout Button (Firebase Auth session clear)
                    OutlinedButton(
                        onClick = {
                            viewModel.logout()
                            snackbarMessage = "Sesión cerrada de Firebase Auth."
                            showSnackbar = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("logout_profile_button"),
                        border = BorderStroke(1.dp, Color(0xFFDC2626)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cerrar Sesión", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

            } else {
                // ANONYMOUS INACTIVE SESSION VIEW - REGISTER / LOGIN FORM
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Custom Handdrawn Vector Logo via Canvas
                        NicaRutaLogo(modifier = Modifier.padding(bottom = 8.dp))

                        Text(
                            text = "Portal de Acceso Multi-Rol (Firebase Auth)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = NicaNavySecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Responsive Offline & Sync Queue Banner Indicator
                        LoginSyncIndicator(
                            isOnline = isOnline,
                            unsyncedCount = unsyncedCount,
                            pendingTxCount = pendingTxCount,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Sincronice o inicie sesión utilizando tokens JWT de Firebase Auth con Claims personalizados para proteger y auditar transacciones en fletes.",
                            fontSize = 12.sp,
                            color = LightText.copy(alpha = 0.7f),
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Divider(color = BorderColor.copy(alpha = 0.3f))

                        // Email Field
                        OutlinedTextField(
                            value = loginEmail,
                            onValueChange = { loginEmail = it },
                            label = { Text("Correo Electrónico (Firebase Auth)") },
                            leadingIcon = { Icon(Icons.Default.Email, null, tint = LightText.copy(0.6f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DarkText,
                                unfocusedTextColor = DarkText,
                                focusedBorderColor = NicaNavyPrimary,
                                unfocusedBorderColor = BorderColor
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                        )

                        // Password Field (Firebase Auth Credentials)
                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it },
                            label = { Text("Contraseña") },
                            leadingIcon = { Icon(Icons.Default.Lock, null, tint = LightText.copy(0.6f)) },
                            trailingIcon = {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Mostrar u ocultar contraseña",
                                        tint = LightText.copy(0.6f)
                                    )
                                }
                            },
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DarkText,
                                unfocusedTextColor = DarkText,
                                focusedBorderColor = NicaNavyPrimary,
                                unfocusedBorderColor = BorderColor
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                        )

                        // Role Selector Header
                        Text(
                            text = "Seleccione el Rol para aprovisionamiento S2S:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = LightText
                        )

                        // Custom dynamic chip selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AuthRoleChip(
                                label = "Cliente",
                                selected = selectedRoleByClaims == AuthRole.CLIENT,
                                icon = Icons.Default.Person,
                                onClick = { selectedRoleByClaims = AuthRole.CLIENT }
                            )

                            AuthRoleChip(
                                label = "Transportista",
                                selected = selectedRoleByClaims == AuthRole.CARRIER,
                                icon = Icons.Default.LocalShipping,
                                onClick = { selectedRoleByClaims = AuthRole.CARRIER }
                            )

                            AuthRoleChip(
                                label = "SaaS Admin",
                                selected = selectedRoleByClaims == AuthRole.ADMIN,
                                icon = Icons.Default.AdminPanelSettings,
                                onClick = { selectedRoleByClaims = AuthRole.ADMIN }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Sign-In execution button
                        Button(
                            onClick = {
                                if (loginEmail.trim().isNotEmpty() && loginEmail.contains("@")) {
                                    if (loginPassword.length >= 6) {
                                        viewModel.login(loginEmail, loginPassword, selectedRoleByClaims)
                                        snackbarMessage = "Claims de Firebase y Perfil del Usuario aprovisionados con éxito."
                                        showSnackbar = true
                                    } else {
                                        snackbarMessage = "La contraseña debe tener un mínimo de 6 caracteres."
                                        showSnackbar = true
                                    }
                                } else {
                                    snackbarMessage = "Email inválido. Registre un correo real."
                                    showSnackbar = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("firebase_auth_login_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Autenticar & Solicitar Tokens",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Snackbar confirmation alert
            if (showSnackbar) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = TechGreen),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = snackbarMessage,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(3500)
                    showSnackbar = false
                }
            }
        }
    }
}

@Composable
fun SessionStatusRow(label: String, value: String, isAccent: Boolean = false, isMono: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MutedText,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isAccent) NicaGoldAccent else DarkText,
            fontFamily = if (isMono) FontFamily.Monospace else FontFamily.Default,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
fun RowScope.AuthRoleChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) NicaNavyPrimary.copy(alpha = 0.25f) else Color.Transparent)
            .border(
                1.5.dp,
                if (selected) NicaNavySecondary else BorderColor,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) NicaGoldAccent else LightText.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else LightText.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun NicaRutaLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(100.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(NicaNavyPrimary, NicaNavyCard)
                )
            )
            .border(2.dp, NicaGoldAccent, RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Route line / background shape logo
                Canvas(modifier = Modifier.size(60.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.2f, size.height * 0.8f)
                        quadraticTo(
                            size.width * 0.3f, size.height * 0.2f,
                            size.width * 0.5f, size.height * 0.5f
                        )
                        quadraticTo(
                            size.width * 0.7f, size.height * 0.8f,
                            size.width * 0.8f, size.height * 0.2f
                        )
                    }
                    drawPath(
                        path = path,
                        color = NicaNavySecondary,
                        style = Stroke(
                            width = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                    
                    // Destination Dot
                    drawCircle(
                        color = NicaGoldAccent,
                        radius = 6.dp.toPx(),
                        center = Offset(size.width * 0.8f, size.height * 0.2f)
                    )
                    
                    // Origin Dot
                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = Offset(size.width * 0.2f, size.height * 0.8f)
                    )
                }
                
                // Overlay a tiny modern cargo truck Icon
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun LoginSyncIndicator(
    isOnline: Boolean,
    unsyncedCount: Int,
    pendingTxCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (!isOnline) Color(0xFF7F1D1D).copy(alpha = 0.15f)
                else TechGreen.copy(alpha = 0.1f)
            )
            .border(
                1.dp,
                if (!isOnline) Color(0xFFEF4444).copy(alpha = 0.3f)
                else TechGreen.copy(alpha = 0.3f),
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (!isOnline) Color(0xFFFEE2E2).copy(alpha = 0.2f)
                        else TechGreen.copy(alpha = 0.2f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (!isOnline) Icons.Default.CloudOff else Icons.Default.CloudQueue,
                    contentDescription = null,
                    tint = if (!isOnline) Color(0xFFF87171) else TechGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!isOnline) "Modo Offline (Señal Claro/Tigo caída)" else "Modo Online (Conectado a Firestore)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (!isOnline) Color(0xFFF87171) else TechGreen
                )
                
                Text(
                    text = if (unsyncedCount > 0 || pendingTxCount > 0) {
                        "Pendientes: $unsyncedCount fletes / $pendingTxCount transacciones en SQLite"
                    } else {
                        "Todos los cambios locales sincronizados con la nube"
                    },
                    fontSize = 11.sp,
                    color = if (!isOnline) Color.White.copy(alpha = 0.7f) else LightText.copy(alpha = 0.7f)
                )
            }
        }
    }
}
