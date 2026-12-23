package com.minimalist.launcher.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle

val HomeTextShadow = Shadow(
    color = Color(0xAA000000),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f
)

val HomeTextStyle = TextStyle(shadow = HomeTextShadow)
