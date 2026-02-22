package com.example.testapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LetterKey(
    letter: Char,
    letterResult: LetterResult?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Calculate responsive key size based on screen width
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    // Simple calculation: screen width divided by 10 keys with some padding
    val keySize = ((screenWidth - 60.dp) / 10f).coerceAtMost(34.dp).coerceAtLeast(24.dp)

    val backgroundColor = when (letterResult) {
        LetterResult.CORRECT -> Color(0xFF6AAA64) // Green
        LetterResult.PRESENT -> Color(0xFFC9B458) // Yellow
        LetterResult.ABSENT -> Color(0xFF787C7E) // Gray
        null -> MaterialTheme.colorScheme.surfaceVariant // Default
    }

    val textColor = when (letterResult) {
        LetterResult.CORRECT, LetterResult.PRESENT, LetterResult.ABSENT -> Color.White
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .size(keySize) // Square keys
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(), // FIXED: Ensure it's always a String
            fontSize = when {
                keySize <= 32.dp -> 15.sp
                keySize <= 40.dp -> 18.sp
                else -> 20.sp
            }, // FIXED: Use simple conditional instead of coerceAtLeast/coerceAtMost
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
fun ActionKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val keyHeight = ((screenWidth - 40.dp) / 10f).coerceAtMost(48.dp).coerceAtLeast(32.dp)
    val keyWidth = keyHeight * 1.5f // Make action keys wider

    Box(
        modifier = modifier
            .height(keyHeight)
            .width(keyWidth)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text, // Already a String, no conversion needed
            fontSize = when {
                text == "⌫" -> when {
                    keyHeight <= 32.dp -> 16.sp
                    keyHeight <= 40.dp -> 18.sp
                    else -> 20.sp
                }
                else -> when {
                    keyHeight <= 32.dp -> 12.sp
                    keyHeight <= 40.dp -> 14.sp
                    else -> 16.sp
                }
            }, // FIXED: Use simple conditional instead of complex calculations
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
