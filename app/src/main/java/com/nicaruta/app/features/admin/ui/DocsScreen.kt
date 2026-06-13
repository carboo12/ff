package com.nicaruta.app.features.admin.ui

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicaruta.app.core.auth.AuthRole
import com.nicaruta.app.core.auth.FirebaseCustomClaimsAuth
import com.nicaruta.app.ui.theme.*

@Composable
fun DocsScreen(
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Horizontal bar for doc sections
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DocTabItem(label = "Estructura & ERD", active = activeSubTab == 0, onClick = { activeSubTab = 0 })
            DocTabItem(label = "Claims & Seguridad", active = activeSubTab == 1, onClick = { activeSubTab = 1 })
            DocTabItem(label = "Sincronización Rural", active = activeSubTab == 2, onClick = { activeSubTab = 2 })
            DocTabItem(label = "Pasarela Pagadito S2S", active = activeSubTab == 3, onClick = { activeSubTab = 3 })
            DocTabItem(label = "Roadmap SaaS", active = activeSubTab == 4, onClick = { activeSubTab = 4 })
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            colors = CardDefaults.cardColors(containerColor = NicaNavyCard),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                when (activeSubTab) {
                    0 -> ErdAndFoldersView()
                    1 -> SecurityClaimsView()
                    2 -> OfflineSyncView()
                    3 -> PagaditoS2sView()
                    4 -> RoadmapView()
                }
            }
        }
    }
}

@Composable
fun DocTabItem(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (active) NicaNavyPrimary else SurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (active) Color.White else MutedText,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

// Subvista: ERD & Carpetas Kotlin/Flutter
@Composable
fun ErdAndFoldersView() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = "Estructura de Carpetas (Clean Architecture Feature-First)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NicaNavyPrimary)
        
        Text(
            text = """
            📂 app/src/main/java/com/nicaruta/app/ (Arquitectura Desacoplada Feature-First)
            ├── 📂 core/
            │   ├── 📂 auth/ (Gestión de Autenticación, Custom Claims JWT)
            │   ├── 📂 data/ (Definición de Schemas de Firestore y SQLite)
            │   └── 📂 theme/ (Tipografías y Paleta de Colores Material 3)
            │   └── 📂 exception/ (Jerarquía de Excepciones)
            │   └── 📂 di/ (Módulos de Inyección Hilt)
            ├── 📂 data/ (Entidades y Repositorios)
            ├── 📂 features/
            │   ├── 📂 cliente/ (Controladores de Flujo de Envíos y Pagos)
            │   ├── 📂 transportista/ (Workflow de Rutas, QR OCR, UseCases y Offline Sync)
            │   └── 📂 admin/ (Dashboard de KYC, KPIs de Ventas, Specs Audit)
            │   └── 📂 viewmodel/ (NicaRutaViewModel y Roles de Usuario)
            └── 📄 MainActivity.kt (Entrypoint central de navegación reactiva)
            """.trimIndent(),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = DarkText,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariant)
                .padding(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(text = "Modelo de Datos & Relación de Colecciones ERD", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NicaNavyPrimary)

        // ERD Tables layout representation
        ErdTableBox(
            tableName = "COLECCIÓN RAÍZ: users",
            fields = listOf(
                "• userId: String (PK)",
                "• email: String",
                "• name: String",
                "• role: String (CLIENT / CARRIER / ADMIN)",
                "• kycVerified: Boolean",
                "• phone: String",
                "• createdAt: Long"
            )
        )

        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = NicaNavyPrimary)
        }

        ErdTableBox(
            tableName = "COLECCIÓN RAÍZ: shipments",
            fields = listOf(
                "• shipmentId: String (PK)",
                "• senderId: String (FK -> users.userId)",
                "• carrierId: String (FK -> users.userId) (Nullable)",
                "• carrierName: String (Nullable)",
                "• packageName: String",
                "• priceCordobas: Double",
                "• status: String (CREATED_PAID -> ASSIGNED -> IN_TRANSIT -> DELIVERED)",
                "• verificationCode: String (QR Hash de seguridad)",
                "• signatureBase64: String (Firma digital de entrega)",
                "• paymentTransactionId: String (FK -> transactions.transactionId)",
                "• origin: { address: String, lat: Double, lng: Double }",
                "• destination: { address: String, lat: Double, lng: Double }"
            )
        )

        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = NicaNavyPrimary)
        }

        ErdTableBox(
            tableName = "COLECCIÓN RAÍZ: transactions",
            fields = listOf(
                "• transactionId: String (PK)",
                "• shipmentId: String (FK -> shipments.shipmentId)",
                "• amount: Double",
                "• currency: String (NIO)",
                "• status: String (PENDING / COMPLETED / FAILED)",
                "• gateway: String (PAGADITO_S2S)",
                "• createdAt: Long"
            )
        )
    }
}

// Subvista: Claims & Seguridad Firestore
@Composable
fun SecurityClaimsView() {
    var selectedRoleBySim by remember { mutableStateOf(AuthRole.CLIENT) }
    var kycClaimBySim by remember { mutableStateOf(true) }
    var simulationOutputToken by remember { mutableStateOf("") }
    var parsedRoleValue by remember { mutableStateOf<AuthRole?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = "Seguridad Multi-rol con Firebase Custom Claims", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NicaNavyPrimary)
        
        Text(
            text = "Las Custom Claims inyectan atributos de seguridad directamente en las cabeceras JWT de Firebase Auth del lado del servidor. De este modo, los roles no se leen de la base de datos en cada llamada de lectura/escritura (ahorrando costes), sino que son evaluados de manera criptográfica e inmutable.",
            fontSize = 12.sp,
            color = DarkText
        )

        // JWT Interactive Sandbox
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, NicaNavyPrimary.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, tint = NicaGoldAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Sandbox Interactivo de Custom Claims JWT", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NicaNavyPrimary)
                }

                Text(text = "1. Configurar Parametros del Claim del Conductor", fontSize = 11.sp, color = MutedText)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuthRole.values().forEach { role ->
                        FilterChip(
                            selected = selectedRoleBySim == role,
                            onClick = { selectedRoleBySim = role },
                            label = { Text(role.name) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = kycClaimBySim, onCheckedChange = { kycClaimBySim = it })
                    Text(text = "Inyectar claim adicional 'kycVerified = true' (Requerido para Transportistas)", fontSize = 11.sp, color = DarkText)
                }

                Button(
                    onClick = {
                        val header = "eyJhbGciOiJSUzI1NiIsImtpZCI6InNlY3VyZSI5"
                        val payload = "eyJ1aWQiOiJuaWNhX3VzZXJfNDAiLCJyb2xlIjoiJHtzZWxlY3RlZFJvbGVCeVNpbS5uYW1lfSIsImt5Y1ZlcmlmaWVkIjoka3ljQ2xhaW1CeVNpbX0"
                        val signature = "NkSdfW_P9M_182K_n87"
                        simulationOutputToken = "$header.$payload.$signature"
                        parsedRoleValue = selectedRoleBySim
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NicaNavyPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "Generar y Firmar Token JWT de Firebase", fontSize = 12.sp, color = Color.White)
                }

                if (simulationOutputToken.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Token JWT Firmado Simulando Firebase Auth SDK:", fontSize = 11.sp, color = MutedText)
                    
                    Text(
                        text = simulationOutputToken,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = NicaNavyPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(8.dp)
                            .border(1.dp, Color.LightGray, RoundedCornerShape(4.dp))
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Decodificación Digital del Token y Evaluación de Permisos:", fontSize = 11.sp, color = MutedText)
                    
                    val evaluationMsg = when {
                        parsedRoleValue == AuthRole.ADMIN -> "✔ ROL: ADMINISTRADOR SAAS - ACCESO TOTAL OTORGADO (Crear, Editar, KYC, Pagos)"
                        parsedRoleValue == AuthRole.CLIENT -> "✔ ROL: CLIENTE REMITENTE - ACCESO A ENVIAR MERCADERÍA Y PAGAR DIRECTO A INTERNET"
                        parsedRoleValue == AuthRole.CARRIER && kycClaimBySim -> "✔ ROL: CONDUCTOR CON KYC VERIFICADO - AUTORIZADO PARA TRÁNSITO NACIONAL"
                        parsedRoleValue == AuthRole.CARRIER && !kycClaimBySim -> "❌ ROL: CONDUCTOR BLOQUEADO - RECHAZADO EN FIRESTORE POR ACCESO SIN REGLA DE KYC"
                        else -> "Rechazado"
                    }

                    Text(
                        text = evaluationMsg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (evaluationMsg.contains("❌")) Color(0xFFDC2626) else Color(0xFF0F766E),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (evaluationMsg.contains("❌")) Color(0xFFFEF2F2) else Color(0xFFECFDF5))
                            .padding(8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(text = "Despliegue del Lado del Servidor (Firebase Admin Nodes SDK)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NicaNavyPrimary)
        
        Text(
            text = "Código de Cloud Functions utilizado para inyectar estos permisos en los perfiles:",
            fontSize = 11.sp,
            color = MutedText
        )

        Text(
            text = FirebaseCustomClaimsAuth.getCloudFunctionsCodeSnippet(),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = DarkText,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariant)
                .padding(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(text = "Reglas de Seguridad Definitivas de Firestore (firestore.rules)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NicaNavyPrimary)

        Text(
            text = FirebaseCustomClaimsAuth.getFirestoreSafetyRules(),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = DarkText,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariant)
                .padding(12.dp)
        )
    }
}

// Subvista: Sincronización Offline-First
@Composable
fun OfflineSyncView() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = "Algoritmo de Sincronización Rural (Conflict Resolution)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NicaNavyPrimary)

        Text(
            text = "• Cola Local Criptografiada: Al perder señal de internet rural en las carreteras nacionales (Claro/Tigo), los cambios de coordenadas GPS y las capturas de firmas de entrega se confirman locally en la base local indexada (Room / SQLite) con bandera 'isSyncedOffline = false'.",
            fontSize = 12.sp,
            color = DarkText
        )
        Text(
            text = "• Flushing Secuencial: Al reconectar a la red móvil de datos, se gatilla un worker en background que lee secuencialmente la base local y realiza escrituras atómicas en Firestore.",
            fontSize = 12.sp,
            color = DarkText
        )
        Text(
            text = "• Resolución de Conflictos (Last-Write-Wins con Servidor): Si un registro es modificado tanto por conductor como por administrador de forma concurrente, el timestamp central del servidor decide la integridad lógica para evitar sobreescritura errática.",
            fontSize = 12.sp,
            color = DarkText
        )

        // Diagram Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariant)
                .padding(12.dp)
                .border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "Ruta Física (Carretera Chontales) ❌ Falla Red", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626), fontSize = 12.sp)
                Text(text = "[App Conductor] → confirma Firma QR → Guarda en SQLite local", color = MutedText, fontSize = 11.sp)
                Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = NicaNavyPrimary, modifier = Modifier.size(16.dp))
                Text(text = "Ruta Física (Carretera Tipitapa) ✔ Entra Señal Claro/Tigo", fontWeight = FontWeight.Bold, color = Color(0xFF0F766E), fontSize = 12.sp)
                Text(text = "Job de Sincronización → Reconexión → Sube datos atómicos → Actualiza Estado", color = MutedText, fontSize = 11.sp)
            }
        }
    }
}

// Subvista: Pasarela Pagadito S2S
@Composable
fun PagaditoS2sView() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = "Flujo Transaccional Pagadito S2S (Server-to-Server)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NicaNavyPrimary)

        Text(
            text = "Para garantizar que no haya pérdidas de dinero ni confirmaciones falsas, el flujo de pagos está blindado del lado del servidor utilizando una arquitectura de webhook de tres pasos:",
            fontSize = 12.sp,
            color = DarkText
        )

        // Flow box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariant)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowItemBox(num = "1", label = "Cliente ingresa tarjeta en el App. El token del formulario viaja directo al Backend de Cloud Functions.")
                FlowItemBox(num = "2", label = "El Backend solicita autorización a Pagadito API mediante protocolo REST con credenciales privadas.")
                FlowItemBox(num = "3", label = "Pagadito devuelve Token de Transacción válido. Solo entonces el Servidor inyecta el pedido en la colección 'shipments' con estado CREATED_PAID.")
            }
        }
    }
}

// Subvista: Roadmap
@Composable
fun RoadmapView() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = "Plan de Crecimiento & Roadmap del Sistema SaaS", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NicaNavyPrimary)

        RoadmapItemBox(
            fase = "Fase 1: MVP (Mínimo Producto Viable)",
            desc = "• Base local indexada y conectores REST básicos de Firestore.\n• Gestión del flujo de entrega (Entrega -> En Tránsito -> Recibido).\n• Simulación de lectura QR de paquetes mediante módulo de cámara.",
            color = NicaNavyPrimary
        )

        RoadmapItemBox(
            fase = "Fase 2: Escalado de Operación",
            desc = "• Geofencing: Notificaciones SMS/Push automáticas cuando el camión está a menos de 1km de Estelí/Managua.\n• Inyección de claims multi-rol definitivas con federación Google Auth.\n• Generación dinámica de reportes de cobros para el transportista.",
            color = NicaNavyPrimary
        )

        RoadmapItemBox(
            fase = "Fase 3: Optimización & IA",
            desc = "• Motor de Inteligencia Artificial para despachos óptimos según geografía nicaragüense (rutas alternativas).\n• Pagos instantáneos mediante integración regional de billeteras digitales móviles.",
            color = NicaGoldAccent
        )
    }
}

// ==========================================
// PEQUEÑOS UTILS VISUALES COMPOSABLES
// ==========================================
@Composable
fun ErdTableBox(
    tableName: String,
    fields: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        border = BorderStroke(1.dp, BorderColor.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = tableName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NicaNavyPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            fields.forEach { field ->
                Text(
                    text = field,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = DarkText
                )
            }
        }
    }
}

@Composable
fun FlowItemBox(num: String, label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NicaNavyPrimary),
            contentAlignment = Alignment.Center
        ) {
            Text(text = num, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = label, fontSize = 11.sp, color = DarkText, modifier = Modifier.weight(1f))
    }
}

@Composable
fun RoadmapItemBox(fase: String, desc: String, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = fase, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = desc, fontSize = 11.sp, color = MutedText)
        }
    }
}
