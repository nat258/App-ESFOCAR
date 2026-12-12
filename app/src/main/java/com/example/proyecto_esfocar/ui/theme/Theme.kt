package com.example.proyecto_esfocar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Tema para el modo oscuro con la nueva paleta oficial
private val DarkColorScheme = darkColorScheme(
    primary = VerdeClaroFondos,
    onPrimary = VerdeBosquePrincipal,
    primaryContainer = VerdeBosquePrincipal,
    onPrimaryContainer = BlancoCalidoFondo,
    secondary = DoradoSuaveAcentos,
    onSecondary = GrisCarbonTexto,
    secondaryContainer = VerdeMedioSecundario,
    onSecondaryContainer = BlancoCalidoFondo,
    tertiary = DoradoSuaveAcentos,
    onTertiary = GrisCarbonTexto,
    background = VerdeBosquePrincipal,
    onBackground = BlancoCalidoFondo,
    surface = VerdeBosquePrincipal,
    onSurface = BlancoCalidoFondo
)

// Tema para el modo claro con la nueva paleta oficial
private val LightColorScheme = lightColorScheme(
    primary = VerdeBosquePrincipal,
    onPrimary = BlancoPuroTarjetas,
    primaryContainer = VerdeClaroFondos,
    onPrimaryContainer = VerdeBosquePrincipal,
    secondary = VerdeMedioSecundario,
    onSecondary = BlancoPuroTarjetas,
    secondaryContainer = Color(0xFFF1F5F2),
    onSecondaryContainer = GrisCarbonTexto,
    tertiary = DoradoSuaveAcentos,
    onTertiary = GrisCarbonTexto,
    tertiaryContainer = Color(0xFFFAF4E1),
    onTertiaryContainer = GrisCarbonTexto,
    background = BlancoCalidoFondo,
    onBackground = GrisCarbonTexto,
    surface = BlancoPuroTarjetas,
    onSurface = GrisCarbonTexto,
    surfaceVariant = VerdeClaroFondos,
    onSurfaceVariant = GrisCarbonTexto
)

@Composable
fun Proyecto_EsfocarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Desactivado para preservar los colores institucionales de ESFOCAR
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
