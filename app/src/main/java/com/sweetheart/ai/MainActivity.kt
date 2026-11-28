package com.sweetheart.ai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.sweetheart.ai.device.DeviceActions
import com.sweetheart.ai.gemini.ChatTurn
import com.sweetheart.ai.gemini.GeminiClient
import com.sweetheart.ai.security.SecurePrefs
import com.sweetheart.ai.ui.AiOrb
import com.sweetheart.ai.ui.ChatLine
import com.sweetheart.ai.ui.ChatScreen
import com.sweetheart.ai.ui.HomeScreen
import com.sweetheart.ai.ui.OrbState
import com.sweetheart.ai.ui.SettingsScreen
import com.sweetheart.ai.ui.SweetheartTheme
import com.sweetheart.ai.voice.VoiceManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var prefs: SecurePrefs
    private lateinit var voice: VoiceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = SecurePrefs(this)
        voice = VoiceManager(this)
        setContent {
            SweetheartTheme {
                SweetheartRoot(prefs = prefs, voice = voice)
            }
        }
    }

    override fun onDestroy() {
        voice.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun SweetheartRoot(prefs: SecurePrefs, voice: VoiceManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val messages = remember { mutableStateListOf<ChatLine>() }
    var orb by remember { mutableStateOf(OrbState.IDLE) }
    var tab by remember { mutableIntStateOf(0) }
    var battery by remember { mutableIntStateOf(DeviceActions.batteryPercent(context)) }
    var lastReply by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(prefs.mode) }
    var settingsStatus by remember { mutableStateOf("") }

    DisposableEffect(voice) {
        voice.onSpeechStart = { orb = OrbState.SPEAKING }
        voice.onSpeechDone = { orb = OrbState.IDLE }
        onDispose {
            voice.onSpeechStart = null
            voice.onSpeechDone = null
        }
    }

    fun send(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        messages.add(ChatLine(fromUser = true, text = text))
        orb = OrbState.THINKING
        battery = DeviceActions.batteryPercent(context)
        scope.launch {
            val reply = DeviceActions.handle(context, text)
                ?: askGemini(prefs, messages.toList())
            messages.add(ChatLine(fromUser = false, text = reply))
            lastReply = reply
            // If TTS is not ready, the orb must not stay stuck on SPEAKING.
            if (!voice.speak(reply)) orb = OrbState.IDLE
        }
    }

    fun listen() {
        orb = OrbState.LISTENING
        voice.startListening(
            onText = { text ->
                orb = OrbState.IDLE
                send(text)
            },
            onFail = { msg ->
                orb = OrbState.IDLE
                messages.add(ChatLine(fromUser = false, text = msg))
            }
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) listen()
        else messages.add(ChatLine(false, "Mic permission ke bina main sun nahi paungi."))
    }

    val onMic: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) listen() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0B0A18)) {
                NavigationBarItem(
                    selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                    label = { Text("Chat") }
                )
                NavigationBarItem(
                    selected = tab == 2, onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("Settings") }
                )
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF05050D), Color(0xFF1A0A2E))))
                .padding(padding)
        ) {
            when (tab) {
                0 -> HomeScreen(
                    orb = orb,
                    battery = battery,
                    mode = mode,
                    lastReply = lastReply,
                    onMic = onMic,
                    onSend = { send(it) }
                )
                1 -> ChatScreen(
                    messages = messages,
                    onMic = onMic,
                    onSend = { send(it) }
                )
                else -> SettingsScreen(
                    prefs = prefs,
                    status = settingsStatus,
                    onSave = { key, model, temp, newMode, name ->
                        prefs.apiKey = key
                        prefs.model = model
                        prefs.temperature = temp
                        prefs.mode = newMode
                        prefs.userName = name
                        mode = newMode
                        settingsStatus = "Saved."
                    },
                    onTest = { key, model ->
                        scope.launch {
                            settingsStatus = "Testing connection..."
                            settingsStatus = GeminiClient.generate(
                                apiKey = key,
                                model = model.ifBlank { GeminiClient.DEFAULT_MODEL },
                                temperature = 0f,
                                system = "Reply with exactly the word OK.",
                                history = listOf(ChatTurn(true, "ping"))
                            ).fold(
                                onSuccess = { "Connected. Gemini says: ${it.take(40)}" },
                                onFailure = { "Failed: ${it.message}" }
                            )
                        }
                    }
                )
            }
        }
    }
}

private suspend fun askGemini(prefs: SecurePrefs, history: List<ChatLine>): String {
    if (prefs.apiKey.isBlank()) {
        return "Pehle Settings mein apna Gemini API key daal do, phir main poori tarah baat kar paungi."
    }
    val turns = history.takeLast(12).map { ChatTurn(it.fromUser, it.text) }
    val system = GeminiClient.buildSystemPrompt(prefs.mode, prefs.userName)
    return GeminiClient.generate(
        apiKey = prefs.apiKey,
        model = prefs.model,
        temperature = prefs.temperature,
        system = system,
        history = turns
    ).getOrElse { "Thoda sa issue aaya: ${it.message}" }
}
