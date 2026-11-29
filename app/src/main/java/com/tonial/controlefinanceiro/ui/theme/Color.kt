package com.tonial.controlefinanceiro.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Grafite Theme — paleta do app (ver ~/.claude/skills/grafite-theme).
 * Fundo cinza grafite; o laranja claro #FF8A3D é a ação nos dois modos, com conteúdo escuro por cima.
 * Para laranja em texto, bordas de foco e seleção use [primaryText], que tem contraste no claro.
 */

// ---------- Compartilhado ----------
val GrafitePrimary = Color(0xFFFF8A3D)     // Laranja de ação (botões, barras, FAB)
val GrafiteOnPrimary = Color(0xFF232528)   // Texto/ícone sobre o laranja
val GrafiteTertiary = Color(0xFF7D828A)    // Cinza de apoio (ícones e bordas de controle)
val GrafiteMusgo = Color(0xFF4F7A3A)       // Verde musgo (sucesso)

private val GrafitePrimaryTextLight = Color(0xFFBD4B00)
private val GrafitePrimaryTextDark = Color(0xFFFF8A3D)

/** Laranja para texto, bordas de foco e seleção: escuro no modo claro, claro no escuro. */
val ColorScheme.primaryText: Color
    get() = if (background.luminance() > 0.5f) GrafitePrimaryTextLight else GrafitePrimaryTextDark

// ---------- Claro ----------
val GrafiteSurface = Color(0xFFF3F3F1)
val GrafiteSurface200 = Color(0xFFE7E7E4)
val GrafiteSurface300 = Color(0xFFDCDCD8)
val GrafiteBorder = Color(0xFFD2D2CE)
val GrafiteSecondary = Color(0xFF2F3236)
val GrafiteInk = Color(0xFF232528)
val GrafiteInkMuted = Color(0xFF5C6067)
val GrafitePrimarySoft = Color(0xFFF6D9C2)

// ---------- Escuro ----------
val GrafiteSurfaceDark = Color(0xFF232528)
val GrafiteSurface200Dark = Color(0xFF2E3135)
val GrafiteBorderDark = Color(0xFF44484D)
val GrafiteSecondaryDark = Color(0xFFA9ADB3)
val GrafiteInkDark = Color(0xFFECEBE7)
val GrafiteInkMutedDark = Color(0xFFA9ADB3)
val GrafitePrimarySoftDark = Color(0xFF4A2E1D)
val GrafiteMusgoDark = Color(0xFF9CC28A)

val GrafiteSurfaceContainerLowestDark = Color(0xFF1D1F22)
val GrafiteSurfaceContainerLowDark = Color(0xFF26282B)
val GrafiteSurfaceContainerHighDark = Color(0xFF35383C)
val GrafiteSurfaceContainerHighestDark = Color(0xFF3D4045)

// ---------- Indicadores de status (compartilhados entre claro/escuro) ----------
val GrafiteGreenGasto = Color(0xFF3CCE43) // economia / aumento positivo (espelha res/values/colors.xml)
val GrafiteRedGasto = Color(0xFFE23124)   // gasto maior que o mês anterior

val GrafiteStatusFuturo = Color(0xFF7AB77E)  // conta recorrente futura
val GrafiteStatusAtual = Color(0xFFD9A419)   // conta recorrente do mês atual
val GrafiteStatusVencido = Color(0xFFC03A2E) // conta recorrente vencida
