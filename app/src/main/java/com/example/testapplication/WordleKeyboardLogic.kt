package com.example.testapplication

import androidx.compose.runtime.*

class WordleKeyboardState {
    private var _usedLetters = mutableStateMapOf<Char, LetterResult>()
    val usedLetters: Map<Char, LetterResult> = _usedLetters

    fun updateLetterResult(letter: Char, result: LetterResult) {
        // Only update if the new result is "better" than the current one
        val currentResult = _usedLetters[letter]
        val shouldUpdate = when (currentResult) {
            null -> true
            LetterResult.ABSENT -> result != LetterResult.ABSENT
            LetterResult.PRESENT -> result == LetterResult.CORRECT
            LetterResult.CORRECT -> false
        }

        if (shouldUpdate) {
            _usedLetters[letter] = result
        }
    }

    fun updateFromGuess(guess: WordleGuess) {
        guess.word.forEachIndexed { index, letter ->
            val result = guess.results[index]
            updateLetterResult(letter, result)
        }
    }

    fun reset() {
        _usedLetters.clear()
    }
}

@Composable
fun rememberWordleKeyboardState(): WordleKeyboardState {
    return remember { WordleKeyboardState() }
}
