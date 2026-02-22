package com.example.testapplication

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random
import java.io.BufferedReader
import java.io.InputStreamReader

data class WordleGuess(
    val word: String,
    val results: List<LetterResult>
)

enum class LetterResult {
    CORRECT, PRESENT, ABSENT
}

class WordleGame(private val context: Context) {
    // Load words from assets file
    private val wordList: List<String> by lazy {
        loadWordsFromAssets()
    }

    var targetWord by mutableStateOf(selectRandomWord())
        private set

    var guesses by mutableStateOf(listOf<WordleGuess>())
        private set

    var currentGuess by mutableStateOf("")
        private set

    var showInvalidGuess by mutableStateOf(false)
        private set

    var isGameComplete by mutableStateOf(false)
        private set

    var isGameWon by mutableStateOf(false)
        private set

    private fun loadWordsFromAssets(): List<String> {
        return try {
            val inputStream = context.assets.open("wordle_words.txt")
            val reader = BufferedReader(InputStreamReader(inputStream))
            val words = reader.readLines()
                .map { it.trim().uppercase() }
                .filter { it.length == 5 && it.all { char -> char.isLetter() } }
            reader.close()
            inputStream.close()

            if (words.isEmpty()) {
                getFallbackWords()
            } else {
                words
            }
        } catch (e: Exception) {
            android.util.Log.e("WordleGame", "Failed to load words from assets: ${e.message}")
            getFallbackWords()
        }
    }

    private fun getFallbackWords(): List<String> {
        return listOf(
            "ABOUT", "HOUSE", "WORLD", "MUSIC", "PHONE", "HAPPY", "SMART", "LIGHT", "WATER", "PLANT",
            "BRAIN", "HEART", "PEACE", "DREAM", "SPACE", "MAGIC", "POWER", "SMILE", "DANCE", "LAUGH",
            "FRUIT", "BEACH", "STORM", "CROWN", "FLAME", "HORSE", "TIGER", "EAGLE", "WHALE", "SHARK",
            "GRACE", "CHARM", "SKILL", "TRUST", "HONOR", "VOICE", "TOUCH", "SIGHT", "TASTE", "SOUND",
            "BREAD", "CREAM", "HONEY", "APPLE", "GRAPE", "MELON", "PEACH", "BERRY", "CANDY", "SUGAR"
        )
    }

    private fun selectRandomWord(): String {
        return wordList[Random.nextInt(wordList.size)]
    }

    fun resetGame() {
        targetWord = selectRandomWord()
        guesses = listOf()
        currentGuess = ""
        showInvalidGuess = false
        isGameComplete = false
        isGameWon = false
    }

    fun updateCurrentGuess(guess: String) {
        if (guess.length <= 5 && guess.all { it.isLetter() }) {
            currentGuess = guess.uppercase()
            showInvalidGuess = false
        }
    }

    // NEW: Methods for custom keyboard integration
    fun deleteLastLetter() {
        if (currentGuess.isNotEmpty()) {
            currentGuess = currentGuess.dropLast(1)
            showInvalidGuess = false
        }
    }

    fun addLetter(letter: Char) {
        if (currentGuess.length < 5) {
            currentGuess = currentGuess + letter
            showInvalidGuess = false
        }
    }

    // NEW: Get all used letters with their results for keyboard coloring
    fun getUsedLetters(): Map<Char, LetterResult> {
        val usedLetters = mutableMapOf<Char, LetterResult>()

        guesses.forEach { guess ->
            guess.word.forEachIndexed { index, letter ->
                val result = guess.results[index]
                // Only update if the new result is "better" than the current one
                val currentResult = usedLetters[letter]
                val shouldUpdate = when (currentResult) {
                    null -> true
                    LetterResult.ABSENT -> result != LetterResult.ABSENT
                    LetterResult.PRESENT -> result == LetterResult.CORRECT
                    LetterResult.CORRECT -> false
                }

                if (shouldUpdate) {
                    usedLetters[letter] = result
                }
            }
        }

        return usedLetters
    }

    fun submitGuess() {
        if (currentGuess.length != 5) {
            showInvalidGuess = true
            return
        }

        // Validate against word list
        if (!wordList.contains(currentGuess) && currentGuess != targetWord) {
            showInvalidGuess = true
            return
        }

        val results = evaluateGuess(currentGuess, targetWord)
        val newGuess = WordleGuess(currentGuess, results)
        guesses = guesses + newGuess

        // Check if game is complete
        if (currentGuess == targetWord) {
            isGameWon = true
            isGameComplete = true
        } else if (guesses.size >= 6) {
            isGameWon = false
            isGameComplete = true
        }

        currentGuess = ""
        showInvalidGuess = false
    }

    private fun evaluateGuess(guess: String, target: String): List<LetterResult> {
        val results = MutableList(5) { LetterResult.ABSENT }
        val targetChars = target.toCharArray().toMutableList()

        // First pass: mark correct letters
        for (i in 0..4) {
            if (guess[i] == target[i]) {
                results[i] = LetterResult.CORRECT
                targetChars[i] = '_' // Mark as used
            }
        }

        // Second pass: mark present letters
        for (i in 0..4) {
            if (results[i] != LetterResult.CORRECT) {
                val charIndex = targetChars.indexOf(guess[i])
                if (charIndex != -1) {
                    results[i] = LetterResult.PRESENT
                    targetChars[charIndex] = '_' // Mark as used
                }
            }
        }

        return results
    }

    // Debug function to check loaded words
    fun getWordCount(): Int = wordList.size
    fun getRandomWords(count: Int): List<String> = wordList.shuffled().take(count)
}
