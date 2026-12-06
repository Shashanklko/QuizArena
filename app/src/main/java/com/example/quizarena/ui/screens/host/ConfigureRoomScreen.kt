package com.example.quizarena.ui.screens.host

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quizarena.QuizArenaApplication
import com.example.quizarena.model.QuestionSet
import com.example.quizarena.model.QuizRules
import com.example.quizarena.util.CodeGenerator
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigureRoomScreen(
    setId: Long,
    onNavigateBack: () -> Unit,
    onStartSoloPlay: (Long, QuizRules) -> Unit,
    onRoomCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repo = (context.applicationContext as QuizArenaApplication).questionRepository
    val roomRepo = (context.applicationContext as QuizArenaApplication).quizRoomRepository

    var questionSet by remember { mutableStateOf<QuestionSet?>(null) }
    var timeLimitMinutes by remember { mutableFloatStateOf(10f) }
    var negativeMarking by remember { mutableStateOf(false) }
    var shuffleQuestions by remember { mutableStateOf(true) }
    var shuffleOptions by remember { mutableStateOf(true) }
    var preventBacktrack by remember { mutableStateOf(false) }

    var generatedRoomId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(setId) {
        questionSet = repo.getQuestionSetWithQuestions(setId)
    }

    val rules = QuizRules(
        timeLimitMinutes = timeLimitMinutes.toInt(),
        negativeMarking = negativeMarking,
        penaltyPerWrong = 0.25,
        shuffleQuestions = shuffleQuestions,
        shuffleOptions = shuffleOptions,
        preventBacktrack = preventBacktrack
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configure Quiz Rules", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selected Set Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Active Question Set",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = questionSet?.title ?: "Loading...",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${questionSet?.questions?.size ?: 0} Total Questions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }

            Text(
                text = "Predefined Rules",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Rule 1: Time Limit
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Quiz Time Limit", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${timeLimitMinutes.toInt()} Minutes",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = timeLimitMinutes,
                        onValueChange = { timeLimitMinutes = it },
                        valueRange = 1f..60f,
                        steps = 58
                    )
                }
            }

            // Rule 2: Negative Marking
            RuleToggleCard(
                title = "Negative Marking (-0.25)",
                description = "Deducts 0.25 points for every wrong answer.",
                isChecked = negativeMarking,
                onCheckedChange = { negativeMarking = it }
            )

            // Rule 3: Shuffle Questions
            RuleToggleCard(
                title = "Randomize Question Order",
                description = "Each participant receives questions in a different random sequence.",
                isChecked = shuffleQuestions,
                onCheckedChange = { shuffleQuestions = it }
            )

            // Rule 4: Shuffle Options
            RuleToggleCard(
                title = "Randomize Option Order",
                description = "Shuffles MCQ options A, B, C, D for each question.",
                isChecked = shuffleOptions,
                onCheckedChange = { shuffleOptions = it }
            )

            // Rule 5: Prevent Backtrack
            RuleToggleCard(
                title = "Restrict Revisiting Answers",
                description = "Locks each answer immediately and prevents going back to previous questions.",
                isChecked = preventBacktrack,
                onCheckedChange = { preventBacktrack = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onStartSoloPlay(setId, rules) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Solo Practice")
                }

                Button(
                    onClick = {
                        val set = questionSet
                        if (set != null && set.questions.isNotEmpty()) {
                            val code = CodeGenerator.generateRoomCode()
                            coroutineScope.launch {
                                val result = roomRepo.publishRoom(code, set, rules)
                                if (result.isSuccess) {
                                    generatedRoomId = code
                                } else {
                                    Toast.makeText(context, "Failed to host: ${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            Toast.makeText(context, "Question set is empty.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Host Room")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (generatedRoomId != null) {
        val code = generatedRoomId!!
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        AlertDialog(
            onDismissRequest = { generatedRoomId = null },
            title = { Text("Room Created!", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Share this Room ID with participants so they can join:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = code,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val clip = ClipData.newPlainText("Room ID", code)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied Room ID to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Code")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val roomId = code
                    generatedRoomId = null
                    onRoomCreated(roomId)
                }) {
                    Text("Go to Live Room")
                }
            },
            dismissButton = {
                TextButton(onClick = { generatedRoomId = null }) {
                    Text("Dismiss")
                }
            }
        )
    }
}

@Composable
fun RuleToggleCard(
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(checked = isChecked, onCheckedChange = onCheckedChange)
        }
    }
}
