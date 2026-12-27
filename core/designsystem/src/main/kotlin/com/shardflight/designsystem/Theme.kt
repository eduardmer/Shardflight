package com.shardflight.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

@Composable
fun ShardflightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Sf.Sun,
            onPrimary = Sf.SunInk,
            secondary = Sf.Aqua,
            onSecondary = Sf.AquaInk,
            background = Sf.Cloud,
            onBackground = Sf.Ink,
            surface = Sf.Cream,
            onSurface = Sf.Ink,
        ),
        content = content,
    )
}
