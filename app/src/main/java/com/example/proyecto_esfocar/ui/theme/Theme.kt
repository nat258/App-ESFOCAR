package com.example.proyecto_esfocar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Tema para el modo oscuro
private val DarkColorScheme = darkColorScheme(
    primary = VerdeClaro,
    primaryContainer = VerdeOscuro,
    secondary = AmarilloInstitucional,
    secondaryContainer = VerdeOscuro,
    tertiary = VerdeInstitucional,
    background = VerdeOscuro,
    surface = VerdeOscuro,
    onPrimary = VerdeOscuro,
    onPrimaryContainer = BlancoInstitucional,
    onSecondary = TextoPrincipal,
    onTertiary = BlancoInstitucional,
    onBackground = BlancoInstitucional,
    onSurface = BlancoInstitucional
)

// Tema para el modo claro
private val LightColorScheme = lightColorScheme(
    primary = VerdeInstitucional,
    primaryContainer = VerdeClaro,
    secondary = AmarilloInstitucional,
    secondaryContainer = AmarilloClaro,
    tertiary = VerdeOscuro,
    background = FondoClaro,
    surface = BlancoInstitucional,
    onPrimary = BlancoInstitucional,
    onPrimaryContainer = VerdeOscuro,
    onSecondary = TextoPrincipal,
    onTertiary = BlancoInstitucional,
    onBackground = TextoPrincipal,
    onSurface = TextoPrincipal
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
