package com.hikari.app.ui.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Hikari design system — colour tokens
//
// Philosophy: the canvas is near-black with a faint cool undertone, surfaces are
// built by stepping UP in lightness (tonal elevation) instead of washing white
// over the page, text is soft white (never pure #FFF on a black page — it
// halates on OLED), and ONE accent carries every call to action.
// ─────────────────────────────────────────────────────────────────────────────

// Hikari Dark — deep ink canvas, blue-grey tonal ladder.
val HikariBg = Color(0xFF090A0F)
val HikariSurface = Color(0xFF12141B)
val HikariSurfaceVariant = Color(0xFF1B1E28)
val HikariPrimary = Color(0xFFF5C569)
val HikariOnPrimary = Color(0xFF2A1E00)
val HikariSecondary = Color(0xFF7DD3FC)
val HikariOnSecondary = Color(0xFF00283A)
val HikariTertiary = Color(0xFFF7A1C4)
val HikariError = Color(0xFFFF6B72)
val HikariText = Color(0xFFF1F3F9)
val HikariMuted = Color(0xFF9CA3B8)

// Tonal ladder shared by the dark themes (lowest → highest).
val HikariContainerLowest = Color(0xFF06070B)
val HikariContainerLow = Color(0xFF0E1016)
val HikariContainer = Color(0xFF141720)
val HikariContainerHigh = Color(0xFF1B1E29)
val HikariContainerHighest = Color(0xFF242836)
val HikariOutlineVariant = Color(0xFF2A2E3D)

// Hikari Light — warm paper, ink text, amber accent.
val HikariLightBg = Color(0xFFF7F6F2)
val HikariLightSurface = Color(0xFFFFFFFF)
val HikariLightSurfaceVariant = Color(0xFFEFEDE6)
val HikariLightPrimary = Color(0xFF8A6200)
val HikariLightOnPrimary = Color(0xFFFFFFFF)
val HikariLightSecondary = Color(0xFF0F6A94)
val HikariLightOnSecondary = Color(0xFFFFFFFF)
val HikariLightTertiary = Color(0xFF9D3D6F)
val HikariLightError = Color(0xFFB3261E)
val HikariLightText = Color(0xFF181714)
val HikariLightMuted = Color(0xFF5E5A51)
val HikariLightContainerLowest = Color(0xFFFFFFFF)
val HikariLightContainerLow = Color(0xFFFAF9F6)
val HikariLightContainer = Color(0xFFF3F1EA)
val HikariLightContainerHigh = Color(0xFFEDEAE1)
val HikariLightContainerHighest = Color(0xFFE6E2D7)
val HikariLightOutlineVariant = Color(0xFFD9D5C8)

// Dark Glass UI — translucent surfaces over a colourful backdrop gradient
// (the gradient itself is drawn by AppRoot when this theme is active).
val GlassBackground = Color.Transparent
val GlassSurface = Color(0xCC141A30)
// A translucent navy that is the theme's `surfaceVariant` / `primaryContainer`:
// the slightly lighter panel behind a chip, a placeholder or a small button.
// Dark (never white) so it stays legible with light ink at every alpha callers
// raise it to.
val GlassSurfaceVariant = Color(0xB31B2340)
val GlassScrim = Color(0x99000000)

// AMOLED Black — true black canvas, barely-there surfaces so cards read as
// quiet lifts instead of grey slabs.
val AmoledBg = Color(0xFF000000)
val AmoledSurface = Color(0xFF0B0C10)
val AmoledSurfaceVariant = Color(0xFF15171E)
val AmoledContainerLowest = Color(0xFF000000)
val AmoledContainerLow = Color(0xFF08090C)
val AmoledContainer = Color(0xFF0E1015)
val AmoledContainerHigh = Color(0xFF14161D)
val AmoledContainerHighest = Color(0xFF1C1F28)
val AmoledOutlineVariant = Color(0xFF252835)

// Semantic status colours used by the redesigned chips and banners.
val HikariSuccess = Color(0xFF4ADE80)
val HikariWarning = Color(0xFFFBBF24)
val HikariInfo = Color(0xFF60A5FA)
