package com.example.testapplication

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
fun WordleCustomKeyboard(
    usedLetters: Map<Char, LetterResult>,
    onKeyPress: (Char) -> Unit,
    onEnterPress: () -> Unit,
    onDeletePress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    // Calculate spacing based on screen width
    val keySpacing = ((screenWidth - 60.dp) / 50f).coerceAtLeast(3.dp).coerceAtMost(5.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 1.dp),
        verticalArrangement = Arrangement.spacedBy(keySpacing)
    ) {
        // First row: Q W E R T Y U I O P
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing, Alignment.CenterHorizontally)
        ) {
            listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P').forEach { key ->
                LetterKey(
                    letter = key,
                    letterResult = usedLetters[key],
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeyPress(key)
                    }
                )
            }
        }

        // Second row: A S D F G H J K L
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing, Alignment.CenterHorizontally)
        ) {
            listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L').forEach { key ->
                LetterKey(
                    letter = key,
                    letterResult = usedLetters[key],
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeyPress(key)
                    }
                )
            }
        }

        // Third row: ENTER Z X C V B N M DELETE
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing, Alignment.CenterHorizontally)
        ) {
            // Enter key
            ActionKey(
                text = "ENTER",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onEnterPress()
                }
            )

            // Letter keys Z-M
            listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M').forEach { key ->
                LetterKey(
                    letter = key,
                    letterResult = usedLetters[key],
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onKeyPress(key)
                    }
                )
            }

            // Delete key
            ActionKey(
                text = "⌫",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDeletePress()
                }
            )
        }
    }
}
