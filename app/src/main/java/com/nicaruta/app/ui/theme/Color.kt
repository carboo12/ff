package com.nicaruta.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme

// Define static base values for Light Mode (or internal references)
val LightNicaNavyPrimary = Color(0xFF0061A4)
val LightNicaNavySecondary = Color(0xFFD1E4FF)
val LightNicaNavyCard = Color(0xFFFFFFFF)
val LightNicaNavyBg = Color(0xFFFDFCFF)
val LightNicaGoldAccent = Color(0xFFD97706)
val LightTechGreen = Color(0xFF0D9488)
val LightLightText = Color(0xFF1A1C1E)
val LightDarkText = Color(0xFF1A1C1E)
val LightBorderColor = Color(0xFFC4C6CF)
val LightMutedText = Color(0xFF44474E)
val LightSurfaceVariant = Color(0xFFF3F3FA)
val LightDarkBlueText = Color(0xFF001D36)

// Define static base values for Dark Mode
val DarkNicaNavyPrimary = Color(0xFF90CAF9)
val DarkNicaNavySecondary = Color(0xFF1D4ED8)
val DarkNicaNavyCard = Color(0xFF1E293B)
val DarkNicaNavyBg = Color(0xFF0F172A)
val DarkNicaGoldAccent = Color(0xFFFBBF24)
val DarkTechGreen = Color(0xFF14B8A6)
val DarkLightText = Color(0xFFE2E8F0)
val DarkDarkText = Color(0xFFF1F5F9)
val DarkBorderColor = Color(0xFF334155)
val DarkMutedText = Color(0xFF94A3B8)
val DarkSurfaceVariant = Color(0xFF334155)
val DarkBlueTextVal = Color(0xFFE2E8F0)

// Dynamic global color state variables updated on theme selection
var NicaNavyPrimary = LightNicaNavyPrimary
var NicaNavySecondary = LightNicaNavySecondary
var NicaNavyCard = LightNicaNavyCard
var NicaNavyBg = LightNicaNavyBg
var NicaGoldAccent = LightNicaGoldAccent
var TechGreen = LightTechGreen
var LightText = LightLightText
var DarkText = LightDarkText
var BorderColor = LightBorderColor
var MutedText = LightMutedText
var SurfaceVariant = LightSurfaceVariant
var DarkBlueText = LightDarkBlueText

