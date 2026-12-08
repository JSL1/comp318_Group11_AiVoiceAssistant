package com.example.aivoiceassistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aivoiceassistant.ui.theme.AIVoiceAssistantTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AIVoiceAssistantTheme {
                VoiceAssistantScreen()
            }
        }
    }
}


private val geminiModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel("gemini-2.5-flash")

suspend fun getAiResponse(question: String): String {
    return try {
        val response = geminiModel.generateContent(question)
        val text = response.text
        if (text != null) {
            text
        } else {
            "No response from Gemini."
        }
    } catch(e: Exception) {
        "Error: ${e.message}"
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceAssistantScreen() {
    var transcribedText by remember { mutableStateOf("Tap the mic and speak") }
    var aiResponse by remember { mutableStateOf("") }
    var typedText by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember {mutableStateOf(fillMaxSize)}
    
    fun askGemini(question: String) {
        transcribedText = question
        aiResponse = ""
        isLoading = true
        coroutineScope.launch{
            aiResponse = getAiResponse(question)
            isLoading = false
        }
    }

    // Speech launcher, from Exit Ticket #3
    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val results = result.data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )
            val spoken = results?.getOrNull(0) ?: ""
            if (spoken.isNotEmpty()) {
                transcribedText = spoken
                aiResponse = getAiResponse(spoken)
            }
        }
    }

    fun startSpeech() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now")
        }
        speechLauncher.launch(intent)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("AI Voice Assistant") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Mic button
            IconButton(
                onClick = { startSpeech() },
                modifier = Modifier.size(96.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Speak",
                    modifier = Modifier.size(64.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // What you said
            Text(text = transcribedText, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(16.dp))

            // AI answer
            if (aiResponse.isNotEmpty()) {
                Text(text = aiResponse, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Own addition: type a question instead of speaking
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    label = { Text("Type a question") },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (typedText.isNotEmpty()) {
                            transcribedText = typedText
                            aiResponse = getAiResponse(typedText)
                            typedText = ""
                        }
                    }
                ) {
                    Text("Send")
                }
            }
        }
    }
}