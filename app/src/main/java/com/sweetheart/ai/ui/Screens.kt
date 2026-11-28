package com.sweetheart.ai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.sweetheart.ai.security.SecurePrefs

data class ChatLine(val fromUser: Boolean, val text: String)

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x26FFFFFF))
            .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun HomeScreen(
    orb: OrbState,
    battery: Int,
    mode: String,
    lastReply: String,
    onMic: () -> Unit,
    onSend: (String) -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                if (battery >= 0) "Battery $battery%" else "Battery --",
                color = Color.White.copy(alpha = 0.7f)
            )
            Text("${mode.replaceFirstChar { it.uppercase() }} mode", color = NeonPink)
        }

        Spacer(Modifier.height(12.dp))
        AiOrb(state = orb)
        Text(statusLabel(orb), color = Color.White, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))

        GlassCard {
            Text(
                lastReply.ifBlank { "Hi, main Sweetheart hoon. Mujhse baat karo ya mic dabao." },
                color = Color.White
            )
        }

        Spacer(Modifier.weight(1f))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShortcutChip("Open YouTube") { onSend("open youtube") }
            ShortcutChip("Open WhatsApp") { onSend("open whatsapp") }
            ShortcutChip("Battery") { onSend("battery kitna hai") }
            ShortcutChip("Flashlight on") { onSend("flashlight on") }
            ShortcutChip("Play romantic songs") { onSend("play romantic songs") }
        }
        Spacer(Modifier.height(8.dp))
        InputBar(onSend = onSend, onMic = onMic)
    }
}

@Composable
fun ChatScreen(messages: List<ChatLine>, onMic: () -> Unit, onSend: (String) -> Unit) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { line -> ChatBubble(line) }
        }
        InputBar(onSend = onSend, onMic = onMic)
    }
}

@Composable
fun SettingsScreen(
    prefs: SecurePrefs,
    status: String,
    onSave: (key: String, model: String, temp: Float, mode: String, name: String) -> Unit,
    onTest: (key: String, model: String) -> Unit
) {
    var key by remember { mutableStateOf(prefs.apiKey) }
    var model by remember { mutableStateOf(prefs.model) }
    var temp by remember { mutableFloatStateOf(prefs.temperature) }
    var mode by remember { mutableStateOf(prefs.mode) }
    var name by remember { mutableStateOf(prefs.userName) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = Color.White)

        GlassCard {
            Text("Gemini API", color = NeonPink, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("API key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model (e.g. gemini-2.0-flash)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Creativity: ${"%.2f".format(temp)}", color = Color.White)
            Slider(value = temp, onValueChange = { temp = it }, valueRange = 0f..1.5f)
        }

        GlassCard {
            Text("Personality", color = NeonPink, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "girlfriend",
                    onClick = { mode = "girlfriend" },
                    label = { Text("Girlfriend") }
                )
                FilterChip(
                    selected = mode == "assistant",
                    onClick = { mode = "assistant" },
                    label = { Text("Assistant") }
                )
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Your name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = { onSave(key, model, temp, mode, name) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save") }

        OutlinedButton(
            onClick = { onTest(key, model) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Test connection") }

        if (status.isNotBlank()) {
            Text(status, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun InputBar(onSend: (String) -> Unit, onMic: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMic) {
            Icon(Icons.Filled.Mic, contentDescription = "Speak", tint = NeonPink)
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Sweetheart se baat karo...") },
            singleLine = true
        )
        IconButton(onClick = {
            onSend(text)
            text = ""
        }) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = NeonPurple)
        }
    }
}

@Composable
private fun ShortcutChip(label: String, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(label) })
}

@Composable
private fun ChatBubble(line: ChatLine) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (line.fromUser) NeonPurple.copy(alpha = 0.35f) else Color(0x26FFFFFF))
                .padding(12.dp)
        ) {
            Text(line.text, color = Color.White)
        }
    }
}

private fun statusLabel(state: OrbState): String = when (state) {
    OrbState.IDLE -> "Ready, sweetheart"
    OrbState.LISTENING -> "Listening..."
    OrbState.THINKING -> "Thinking..."
    OrbState.SPEAKING -> "Speaking..."
}
