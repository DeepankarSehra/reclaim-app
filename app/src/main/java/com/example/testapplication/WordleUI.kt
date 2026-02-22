package com.example.testapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WordleGrid(wordleGame: WordleGame) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Show completed guesses
        wordleGame.guesses.forEach { guess ->
            WordleRow(
                letters = guess.word.toList(),
                results = guess.results
            )
        }

        // Show current guess being typed
        if (!wordleGame.isGameComplete && wordleGame.guesses.size < 6) {
            WordleRow(
                letters = wordleGame.currentGuess.padEnd(5).toList(),
                results = null
            )
        }

        // Show empty rows
        val remainingRows = 6 - wordleGame.guesses.size - if (wordleGame.isGameComplete || wordleGame.guesses.size >= 6) 0 else 1
        repeat(remainingRows) {
            WordleRow(
                letters = "     ".toList(),
                results = null
            )
        }
    }
}

@Composable
fun WordleRow(
    letters: List<Char>,
    results: List<LetterResult>?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        letters.forEachIndexed { index, letter ->
            WordleCell(
                letter = letter,
                result = results?.getOrNull(index)
            )
        }
    }
}

@Composable
fun WordleCell(
    letter: Char,
    result: LetterResult?
) {
    val backgroundColor = when (result) {
        LetterResult.CORRECT -> Color(0xFF6AAA64) // Green
        LetterResult.PRESENT -> Color(0xFFC9B458) // Yellow
        LetterResult.ABSENT -> Color(0xFF787C7E) // Gray
        null -> Color.Transparent
    }

    val borderColor = if (result == null && letter != ' ') {
        MaterialTheme.colorScheme.outline
    } else if (result == null) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    } else {
        Color.Transparent
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .background(backgroundColor, RoundedCornerShape(4.dp))
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(4.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (letter != ' ') {
            Text(
                text = letter.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (result != null) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun WordleInput(
    currentGuess: String,
    onGuessChange: (String) -> Unit,
    onSubmit: () -> Unit,
    isEnabled: Boolean
) {
    Column {
        OutlinedTextField(
            value = currentGuess,
            onValueChange = onGuessChange,
            placeholder = { Text("Enter 5-letter word") },
            singleLine = true,
            enabled = isEnabled,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onSubmit,
            enabled = isEnabled && currentGuess.length == 5,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Submit Guess")
        }
    }
}
