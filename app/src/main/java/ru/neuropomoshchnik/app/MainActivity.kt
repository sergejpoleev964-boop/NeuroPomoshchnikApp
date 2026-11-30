package ru.neuropomoshchnik.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFFF4F7FA)
private val Purple = Color(0xFF087F91)
private val Pink = Color(0xFF00A6B2)
private val Teal = Color(0xFF087F91)
private val SurfaceDark = Color(0xFFFFFFFF)

data class ChatMessage(val text: String, val fromUser: Boolean, val time: String = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NeuroApp() }
    }
}

@Composable
fun NeuroApp() {
    var prompt by remember { mutableStateOf("") }
    var selectedTool by remember { mutableStateOf("Чат") }
    var voiceopen by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "Привет! Я НейроПомощник ✨\nЯ подключён к GigaChat и готов помогать вам! Напиши вопрос или выбери инструмент ниже.",
                false
            )
        )
    }

    val gradient = Brush.linearGradient(
        listOf(Color(0xFF00D6C9), Color(0xFF00A6C8), Color(0xFF176B9A))
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF00D6C9),
            background = Ink,
            surface = SurfaceDark,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        if (voiceopen) {
            VoiceModeDialog(onClose = { voiceopen = false })
        }

        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF071923), Color(0xFF0B2632), Color(0xFF071923)))
            )
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).background(gradient, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "НейроПомощник",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Твой AI-помощник на каждый день",
                            fontSize = 12.sp,
                            color = Color(0xFFB8DDE0)
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                Text(
                    "Чем могу помочь?",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Задай вопрос или выбери готовый инструмент",
                    color = Color(0xFFB8DDE0),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolChip("Чат", Icons.Default.ChatBubbleOutline, selectedTool == "Чат") {
                        selectedTool = "Чат"
                    }
                    ToolChip("Тексты", Icons.Default.EditNote, selectedTool == "Тексты") {
                        selectedTool = "Тексты"
                    }
                    ToolChip("Перевод", Icons.Default.Translate, selectedTool == "Перевод") {
                        selectedTool = "Перевод"
                    }
                    ToolChip("Идеи", Icons.Default.Lightbulb, selectedTool == "Идеи") {
                        selectedTool = "Идеи"
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { voiceopen = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087F91)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Голосовой разговор")
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(messages) { msg ->
                        MessageBubble(msg)
                    }
                }

                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text("Напиши сообщение…", color = Color(0xFF8FB8BE))
                            },
                            minLines = 1,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = Pink
                            )
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Подключено к GigaChat • Ответы создаёт ИИ",
                                color = Color(0xFF8AAEB3),
                                fontSize = 10.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = prompt.trim()
                                    if (clean.isNotEmpty()) {
                                        messages.add(ChatMessage(clean, true))
                                        Thread {
                                            val answer = try {
                                                val connection = (
                                                    java.net.URL(
                                                        "https://neuropomoshchnikapp.onrender.com/chat"
                                                    ).openConnection() as java.net.HttpURLConnection
                                                )
                                                connection.requestMethod = "POST"
                                                connection.connectTimeout = 20000
                                                connection.readTimeout = 60000
                                                connection.doOutput = true
                                                connection.setRequestProperty(
                                                    "Content-Type",
                                                    "application/json; charset=utf-8"
                                                )
                                                connection.outputStream.use {
                                                    it.write(
                                                        org.json.JSONObject()
                                                            .put("message", clean)
                                                            .toString()
                                                            .toByteArray(Charsets.UTF_8)
                                                    )
                                                }
                                                val stream =
                                                    if (connection.responseCode in 200..299) {
                                                        connection.inputStream
                                                    } else {
                                                        connection.errorStream
                                                    }
                                                val body = stream.bufferedReader().use {
                                                    it.readText()
                                                }
                                                connection.disconnect()
                                                org.json.JSONObject(body)
                                                    .optString("answer")
                                                    .ifBlank { body }
                                            } catch (e: Exception) {
                                                "Ошибка соединения: ${e.message}"
                                            }
                                            android.os.Handler(
                                                android.os.Looper.getMainLooper()
                                            ).post {
                                                messages.add(ChatMessage(answer, false))
                                            }
                                        }.start()
                                        prompt = ""
                                    }
                                },
                                enabled = prompt.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF087F91)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(
                                    horizontal = 16.dp,
                                    vertical = 10.dp
                                )
                            ) {
                                Icon(
                                    Icons.Default.Send,
                                    null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Отправить")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Проверяй важную информацию: ответы ИИ могут содержать ошибки.",
                    color = Color(0xFF77728F),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp) },
        leadingIcon = { Icon(icon, null, modifier = Modifier.size(15.dp)) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Color(0xFF087F91),
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
            containerColor = Color(0xFF12343C),
            labelColor = Color(0xFFFFFFFF),
            iconColor = Color(0xFFFFFFFF)
        ),
        border = null
    )
}

@Composable
fun MessageBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (message.fromUser) Color(0xFF1596A3) else Color(0xFF07545B),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.fromUser) 18.dp else 5.dp,
                bottomEnd = if (message.fromUser) 5.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    message.text,
                    color = Color.White,
                    fontSize = 14.sp
                )
                Text(
                    message.time,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

fun demoReply(input: String, tool: String): String {
    return when (tool) {
        "Тексты" ->
            "Демонстрация инструмента «Тексты» ✍️\n\nЯ могу помочь составить письмо, объявление или пост. В полноценной версии подключим AI, который создаст готовый текст по твоему запросу.\n\nТвой запрос: «$input»"
        "Перевод" ->
            "Демонстрация переводчика 🌍\n\nВ полноценной версии я смогу переводить текст между русским, английским, румынским и другими языками. Сейчас это пример ответа."
        "Идеи" ->
            "Давай разовьём эту идею 💡\n\nВ полноценной версии AI предложит несколько вариантов, оценит плюсы и поможет составить план. Сейчас это демонстрационный ответ на запрос: «$input»"
        else ->
            "Спасибо за вопрос! ✨\n\nЭто пока демонстрационный режим: настоящий AI ещё не подключён. Следующий этап — подключить сервер к AI API, чтобы ответы генерировались нейросетью.\n\nТвой запрос: «$input»"
    }
}
