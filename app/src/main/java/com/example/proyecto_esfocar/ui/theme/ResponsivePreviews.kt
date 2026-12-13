package com.example.proyecto_esfocar.ui.theme

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * Anotaciones de MultiPreview para verificar el comportamiento del diseño
 * en múltiples tamaños de pantalla, resoluciones, densidades y modos.
 */
@Preview(name = "1. Pantalla Pequeña (320dp)", widthDp = 320, heightDp = 640, showBackground = true)
@Preview(name = "2. Pantalla Estándar (360dp)", widthDp = 360, heightDp = 740, showBackground = true)
@Preview(name = "3. Galaxy S23 (393dp)", widthDp = 393, heightDp = 852, showBackground = true)
@Preview(name = "4. Pantalla Grande (412dp)", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "5. Tablet / Horizontal (600dp)", widthDp = 600, heightDp = 900, showBackground = true)
annotation class DevicePreviews

@Preview(name = "Fuente 1.0x", fontScale = 1.0f, showBackground = true)
@Preview(name = "Fuente 1.3x (Grande)", fontScale = 1.3f, showBackground = true)
@Preview(name = "Fuente 1.5x (Accesibilidad)", fontScale = 1.5f, showBackground = true)
@Preview(name = "Fuente 2.0x (Máxima)", fontScale = 2.0f, showBackground = true)
annotation class FontScalePreviews

@Preview(name = "Modo Claro", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Preview(name = "Modo Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
annotation class ThemeModePreviews
