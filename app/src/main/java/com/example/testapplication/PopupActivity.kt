package com.example.testapplication

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

// Enum for challenge types
enum class ChallengeType {
    MATH, WORDLE, NONE
}

class PopupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val nudgedApp = intent.getStringExtra("nudged_app") ?: "this app"
        val appDisplayName = getAppDisplayName(nudgedApp)

        setContent {
            MaterialTheme {
                EnhancedPopupDialog(
                    appName = appDisplayName,
                    onComplete = {
                        sendCompletionBroadcast()
                        moveToHomeScreen()
                        finish()
                    },
                    onSnooze = {
                        sendCompletionBroadcast()
                        moveToHomeScreen()
                        finish()
                    }
                )
            }
        }
    }

    private fun getAppDisplayName(packageName: String): String {
        return when (packageName) {
            "com.spotify.music" -> "Spotify"
            "com.google.android.youtube" -> "YouTube"
            "com.instagram.android" -> "Instagram"
            else -> "this app"
        }
    }

    private fun sendCompletionBroadcast() {
        val intent = Intent("com.example.testapplication.NUDGE_COMPLETED")
        sendBroadcast(intent)
        Log.d("PopupActivity", "Broadcast sent: NUDGE_COMPLETED")
    }

    private fun moveToHomeScreen() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(homeIntent)
    }
}

@Composable
fun EnhancedPopupDialog(
    appName: String,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    // Get screen dimensions for responsive sizing
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp

    Dialog(
        onDismissRequest = onComplete,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false // Allow custom width
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f) // Use 95% of screen width
                .heightIn(max = screenHeight * 0.9f) // CHANGE THIS LINE
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 12.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            PopupContentWithChoice(
                appName = appName,
                onComplete = onComplete,
                onSnooze = onSnooze
            )
        }
    }
}




@Composable
fun PopupContentWithChoice(
    appName: String,
    onComplete: () -> Unit,
    onSnooze: () -> Unit
) {
    var selectedChallenge by remember { mutableStateOf(ChallengeType.NONE) }

    val context = LocalContext.current

    // Math challenge state
    var mathAnswer by remember { mutableStateOf("") }
    var isMathWrong by remember { mutableStateOf(false) }
    val mathLeft = remember { (1..10).random() }
    val mathRight = remember { (1..10).random() }
    val mathCorrect = mathLeft + mathRight

    // Wordle challenge state
    val wordleGame = remember { WordleGame(context) }

    Column(
        modifier = Modifier
            .padding(20.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "🧠", fontSize = 28.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = when (selectedChallenge) {
                ChallengeType.MATH -> "Quick Math Challenge!"
                ChallengeType.WORDLE -> "Word Puzzle Time!"
                ChallengeType.NONE -> "Time for a mindful break"
            },
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        if (selectedChallenge == ChallengeType.NONE) {
            Text(
                text = "You've been using $appName for a while",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Choose your mindful challenge",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        when (selectedChallenge) {
            ChallengeType.MATH -> {
                MathChallengeContent(
                    left = mathLeft,
                    right = mathRight,
                    answer = mathAnswer,
                    isWrong = isMathWrong,
                    onAnswerChange = { mathAnswer = it; isMathWrong = false },
                    onSubmit = {
                        if (mathAnswer.toIntOrNull() == mathCorrect) {
                            onComplete()
                        } else {
                            isMathWrong = true
                        }
                    }
                )
            }
            ChallengeType.WORDLE -> {
                WordleChallengeContent(
                    wordleGame = wordleGame,
                    onComplete = onComplete
                )
            }
            ChallengeType.NONE -> {
                ChallengeSelectionContent(
                    onMathSelected = { selectedChallenge = ChallengeType.MATH },
                    onWordleSelected = { selectedChallenge = ChallengeType.WORDLE },
                    onSnooze = onSnooze
                )
            }
        }
    }
}

@Composable
fun MathChallengeContent(
    left: Int,
    right: Int,
    answer: String,
    isWrong: Boolean,
    onAnswerChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$left + $right = ?",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = answer,
                onValueChange = onAnswerChange,
                placeholder = { Text("Enter your answer") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = isWrong,
                modifier = Modifier.fillMaxWidth()
            )

            if (isWrong) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Oops! Try again",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = onSubmit,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text("Submit Answer")
    }
}

@Composable
fun WordleChallengeContent(
    wordleGame: WordleGame,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Wordle grid
        WordleGameGrid(wordleGame = wordleGame)

        Spacer(modifier = Modifier.height(12.dp))

        if (!wordleGame.isGameComplete) {
            // Show current guess display and custom keyboard
            WordleGameInputWithKeyboard(
                wordleGame = wordleGame,
                isEnabled = !wordleGame.isGameComplete
            )

            if (wordleGame.showInvalidGuess) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Invalid word! Try again",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            GameOverContent(
                wordleGame = wordleGame,
                onClose = onComplete
            )
        }
    }
}

@Composable
fun WordleGameInputWithKeyboard(
    wordleGame: WordleGame,
    isEnabled: Boolean
) {
    Column {
        // Current guess display (read-only)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (wordleGame.currentGuess.isEmpty()) {
                        "Enter 5-letter word"
                    } else {
                        wordleGame.currentGuess.padEnd(5, '_')
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 4.sp,
                    color = if (wordleGame.currentGuess.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Custom Wordle keyboard - Using from WordleKeyboard.kt
        WordleCustomKeyboard(
            usedLetters = wordleGame.getUsedLetters(),
            onKeyPress = { letter: Char ->
                if (isEnabled) {
                    wordleGame.addLetter(letter)
                }
            },
            onEnterPress = {
                if (isEnabled) {
                    wordleGame.submitGuess()
                }
            },
            onDeletePress = {
                if (isEnabled) {
                    wordleGame.deleteLastLetter()
                }
            }
        )
    }
}

@Composable
fun GameOverContent(
    wordleGame: WordleGame,
    onClose: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (wordleGame.isGameWon) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (wordleGame.isGameWon) "🎉 Congratulations!" else "😔 Game Over",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (wordleGame.isGameWon) {
                Text(
                    text = "You solved it in ${wordleGame.guesses.size} attempt(s)!",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "The word was: ${wordleGame.targetWord}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "Better luck next time!",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "The word was:",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = wordleGame.targetWord,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

@Composable
fun ChallengeSelectionContent(
    onMathSelected: () -> Unit,
    onWordleSelected: () -> Unit,
    onSnooze: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onMathSelected,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "🔢 Quick Math Challenge",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            )
        }

        Button(
            onClick = onWordleSelected,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "🔤 Word Puzzle Challenge",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            )
        }

        OutlinedButton(
            onClick = onSnooze,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                width = 1.5.dp
            )
        ) {
            Text(
                text = "Not Right Now",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                )
            )
        }
    }
}

// Wordle UI Components - Fixed naming to avoid conflicts
@Composable
fun WordleGameGrid(wordleGame: WordleGame) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        wordleGame.guesses.forEach { guess ->
            WordleGameRow(
                letters = guess.word.toList(),
                results = guess.results
            )
        }

        if (!wordleGame.isGameComplete && wordleGame.guesses.size < 6) {
            WordleGameRow(
                letters = wordleGame.currentGuess.padEnd(5).toList(),
                results = null
            )
        }

        val remainingRows = 6 - wordleGame.guesses.size - if (wordleGame.isGameComplete || wordleGame.guesses.size >= 6) 0 else 1
        repeat(remainingRows) {
            WordleGameRow(
                letters = "     ".toList(),
                results = null
            )
        }
    }
}

@Composable
fun WordleGameRow(
    letters: List<Char>,
    results: List<LetterResult>?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        letters.take(5).forEachIndexed { index, letter ->
            WordleGameCell(
                letter = letter,
                result = results?.getOrNull(index),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun WordleGameCell(
    letter: Char,
    result: LetterResult?,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when (result) {
        LetterResult.CORRECT -> Color(0xFF6AAA64)
        LetterResult.PRESENT -> Color(0xFFC9B458)
        LetterResult.ABSENT -> Color(0xFF787C7E)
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
        modifier = modifier
            .aspectRatio(1f)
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
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (result != null) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
