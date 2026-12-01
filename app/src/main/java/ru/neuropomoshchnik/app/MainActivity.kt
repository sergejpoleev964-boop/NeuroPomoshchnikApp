package ru.neuropomoshchnik.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private var appLightTheme by mutableStateOf(false)
private val BgTop get() = if (appLightTheme) Color(0xFFF2F8FA) else Color(0xFF03121B)
private val BgBottom get() = if (appLightTheme) Color(0xFFE5F0F3) else Color(0xFF020B12)
private val Accent get() = if (appLightTheme) Color(0xFF087F95) else Color(0xFF22D3EE)
private val Muted get() = if (appLightTheme) Color(0xFF52727B) else Color(0xFF8FB3BD)
private val TextMain get() = if (appLightTheme) Color(0xFF102B34) else Color(0xFFEAF7FA)
private val BotLine get() = if (appLightTheme) Color(0xFF9ABBC3) else Color(0xFF14586B)
private val Online = Color(0xFF19E06B)

data class ChatMessage(val text: String, val fromUser: Boolean, val time: String = nowTime())

fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { NeuroApp() }
    }
}

@Composable
fun NeuroApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("neuro_settings", Context.MODE_PRIVATE) }
    var lightTheme by remember { mutableStateOf(prefs.getBoolean("light_theme", false)) }
    var voiceEnabled by remember { mutableStateOf(prefs.getBoolean("voice_enabled", true)) }
    var settingsSection by remember { mutableStateOf<String?>(null) }
    var connectionStatus by remember { mutableStateOf("Проверка ещё не выполнялась") }
    var confirmClear by remember { mutableStateOf(false) }
    SideEffect { appLightTheme = lightTheme }
    val messages = remember { mutableStateListOf(ChatMessage("Здравствуйте! Чем могу вам помочь?", false)) }
    var input by remember { mutableStateOf("") }
val voicePermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
) { granted ->
    if (granted) {
        startSpeechRecognition(
            context,
            onResult = { recognized -> input = recognized },
            onFailure = { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        )
    } else {
        Toast.makeText(context, "Разрешите доступ к микрофону", Toast.LENGTH_SHORT).show()
    }
}
    var selectedTool by remember { mutableStateOf("Чат") }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, sending) {
        val count = messages.size + if (sending) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    fun send() {
        val clean = input.trim()
        if (clean.isEmpty() || sending) return
        val history = messages.drop(1).takeLast(10)   // до добавления нового сообщения
        val tool = selectedTool
        messages.add(ChatMessage(clean, true))
        input = ""
        sending = true
        Thread {
            val answer = askServer(clean, tool, history)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                messages.add(ChatMessage(answer, false))
                sending = false
            }
        }.start()
    }

    fun checkConnection() {
        connectionStatus = "Проверяю соединение..."
        Thread {
            val result = try {
                val url = SERVER_URL.substringBeforeLast("/chat") + "/health"
                val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                val code = connection.responseCode
                connection.disconnect()
                if (code in 200..299) "Сервер доступен (HTTP $code)"
                else "Ошибка сервера (HTTP $code)"
            } catch (_: Exception) {
                "Нет соединения с сервером"
            }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                connectionStatus = result
            }
        }.start()
    }

    MaterialTheme(
        colorScheme = if (lightTheme)
            lightColorScheme(primary = Accent, background = BgBottom, surface = BgTop)
        else
            darkColorScheme(primary = Accent, background = BgBottom, surface = BgTop)
    ) {
        Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
        ) {
            WaveBackground()
            Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                Header(
                    selectedTool,
                    onTool = { selectedTool = it },
                    onSettingsSection = { settingsSection = it }
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(messages) { MessageRow(it) }
                    if (sending) item { TypingRow() }
                }
                Composer(
                    value = input,
                    onChange = { input = it },
                    sending = sending,
                    onAttach = { Toast.makeText(context, "Вложения скоро появятся", Toast.LENGTH_SHORT).show() },
                    onAction = {
    if (input.isBlank()) {
        if (voiceEnabled) {
            voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            Toast.makeText(context, "Голосовой ввод выключен в настройках", Toast.LENGTH_SHORT).show()
        }
    } else send()
}
                )
            }
        }
        if (settingsSection != null) {
            AlertDialog(
                onDismissRequest = { settingsSection = null },
                title = { Text(settingsSection!!) },
                text = {
                    when (settingsSection) {
                        "Внешний вид" -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (lightTheme) "Светлая тема" else "Тёмная тема", modifier = Modifier.weight(1f))
                            Switch(checked = lightTheme, onCheckedChange = {
                                lightTheme = it
                                prefs.edit().putBoolean("light_theme", it).apply()
                            })
                        }
                        "Голос" -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (voiceEnabled) "Голосовой ввод включён" else "Голосовой ввод выключен", modifier = Modifier.weight(1f))
                            Switch(checked = voiceEnabled, onCheckedChange = {
                                voiceEnabled = it
                                prefs.edit().putBoolean("voice_enabled", it).apply()
                            })
                        }
                        "Чат" -> Column {
                            Text("Можно очистить историю сообщений на этом устройстве.")
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { confirmClear = true }) {
                                Text("Очистить историю")
                            }
                        }
                        "Подключение" -> Column {
                            Text(connectionStatus)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { checkConnection() }) {
                                Text("Проверить соединение")
                            }
                        }
                        "О приложении" -> Text(
                            "Нейропомощник\nВерсия приложения: 1.0\nЧат с ИИ и голосовой ввод на русском языке."
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { settingsSection = null }) {
                        Text("Готово")
                    }
                }
            )
        }
        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text("Очистить историю?") },
                text = { Text("Все сообщения в текущем чате будут удалены.") },
                confirmButton = {
                    TextButton(onClick = {
                        messages.clear()
                        messages.add(ChatMessage("История очищена. Чем могу помочь?", false))
                        confirmClear = false
                        settingsSection = null
                    }) {
                        Text("Очистить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}


private fun startSpeechRecognition(
    context: Context,
    onResult: (String) -> Unit,
    onFailure: (String) -> Unit
) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        onFailure("Распознавание речи недоступно на устройстве")
        return
    }

    val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onError(error: Int) {
            recognizer.destroy()
            onFailure("Не удалось распознать речь. Попробуйте ещё раз.")
        }

        override fun onResults(results: Bundle?) {
            val recognized = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            recognizer.destroy()
            if (recognized.isNotBlank()) onResult(recognized)
            else onFailure("Речь не распознана")
        }
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
    }

    try {
        recognizer.startListening(intent)
    } catch (e: Exception) {
        recognizer.destroy()
        onFailure("Не удалось запустить микрофон")
    }
}

@Composable
fun WaveBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        fun wave(y0: Float, y1: Float, y2: Float, alpha: Float, width: Float) {
            val p = Path().apply {
                moveTo(-20f, h * y0)
                cubicTo(w * 0.25f, h * (y0 - 0.12f), w * 0.55f, h * (y1 + 0.08f), w * 0.8f, h * y1)
                cubicTo(w * 0.95f, h * (y1 - 0.02f), w * 1.05f, h * y2, w + 20f, h * y2)
            }
            drawPath(p, Accent.copy(alpha = alpha), style = Stroke(width = width))
        }
        wave(0.83f, 0.72f, 0.60f, 0.55f, 3f)
        wave(0.90f, 0.80f, 0.70f, 0.25f, 2f)
        wave(0.96f, 0.88f, 0.80f, 0.15f, 2f)
    }
}

@Composable
fun RobotAvatar(avatarSize: Dp) {
    Box(
        Modifier.size(avatarSize).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF0B2C3A), Color(0xFF04141D))))
            .border(2.dp, Color(0xFF1FB7CF), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(avatarSize * 0.78f)) {
            val w = this.size.width
            val h = this.size.height
            // уши
            drawRoundRect(Color(0xFFBFEAF2), Offset(w * 0.02f, h * 0.38f), Size(w * 0.09f, h * 0.2f), CornerRadius(w * 0.05f))
            drawRoundRect(Color(0xFFBFEAF2), Offset(w * 0.89f, h * 0.38f), Size(w * 0.09f, h * 0.2f), CornerRadius(w * 0.05f))
            // голова
            drawRoundRect(Color(0xFFF2FAFC), Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.52f), CornerRadius(w * 0.24f))
            drawRoundRect(Color(0xFF07131B), Offset(w * 0.18f, h * 0.25f), Size(w * 0.64f, h * 0.38f), CornerRadius(w * 0.17f))
            // глаза
            drawCircle(Color(0xFF3A8BFF), w * 0.075f, Offset(w * 0.37f, h * 0.44f))
            drawCircle(Color(0xFF3A8BFF), w * 0.075f, Offset(w * 0.63f, h * 0.44f))
            drawCircle(Color(0xFFCFE5FF), w * 0.03f, Offset(w * 0.37f, h * 0.44f))
            drawCircle(Color(0xFFCFE5FF), w * 0.03f, Offset(w * 0.63f, h * 0.44f))
            // антенна
            drawRect(Color(0xFF9FDCE7), Offset(w * 0.49f, h * 0.06f), Size(w * 0.02f, h * 0.12f))
            drawCircle(Accent, w * 0.04f, Offset(w * 0.5f, h * 0.05f))
            // туловище
            drawRoundRect(Color(0xFFE4F3F7), Offset(w * 0.25f, h * 0.74f), Size(w * 0.5f, h * 0.24f), CornerRadius(w * 0.12f))
        }
    }
}

@Composable
fun Header(
    tool: String,
    onTool: (String) -> Unit,
    onSettingsSection: (String) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    var settingsMenu by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.Menu, contentDescription = "Меню", tint = TextMain, modifier = Modifier.size(30.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                listOf("Чат", "Тексты", "Перевод", "Идеи").forEach {
                    DropdownMenuItem(
                        text = { Text(if (it == tool) "✓ $it" else it) },
                        onClick = { onTool(it); menu = false }
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        RobotAvatar(64.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Нейропомощник", color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Online))
                Spacer(Modifier.width(8.dp))
                Text(if (tool == "Чат") "Онлайн" else "Онлайн · $tool", color = Muted, fontSize = 15.sp)
            }
        }
        IconButton(onClick = { settingsMenu = true }) {
            Icon(Icons.Filled.Settings, contentDescription = "Настройки", tint = TextMain, modifier = Modifier.size(30.dp))
        }
        DropdownMenu(
            expanded = settingsMenu,
            onDismissRequest = { settingsMenu = false }
        ) {
            listOf(
                "Внешний вид",
                "Голос",
                "Чат",
                "Подключение",
                "О приложении"
            ).forEach { section ->
                DropdownMenuItem(
                    text = { Text(section) },
                    onClick = {
                        settingsMenu = false
                        onSettingsSection(section)
                    }
                )
            }
        }

    }
}

@Composable
fun MessageRow(m: ChatMessage) {
    if (m.fromUser) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Top) {
            Bubble(m, user = true, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF0B3A52)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Person, null, tint = Color(0xFFBFE9F5), modifier = Modifier.size(28.dp)) }
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            RobotAvatar(46.dp)
            Spacer(Modifier.width(10.dp))
            Bubble(m, user = false, modifier = Modifier.weight(1f, fill = false))
        }
    }
}

@Composable
fun Bubble(m: ChatMessage, user: Boolean, modifier: Modifier = Modifier) {
    val shape = if (user) RoundedCornerShape(22.dp, 8.dp, 22.dp, 22.dp) else RoundedCornerShape(8.dp, 22.dp, 22.dp, 22.dp)
    val brush = if (user) Brush.linearGradient(listOf(Color(0xFF12A9BD), Color(0xFF0F8FA3)))
    else Brush.linearGradient(listOf(Color(0xFF0B3646), Color(0xFF08283A)))
    Column(
        modifier.widthIn(min = 150.dp, max = 300.dp).clip(shape).background(brush)
            .then(if (user) Modifier else Modifier.border(1.dp, BotLine, shape))
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
    ) {
        Text(
            if (user) "ВЫ" else "ПОМОЩНИК",
            color = if (user) Color(0xFFBFF4FB) else Accent,
            fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(if (user) Alignment.End else Alignment.Start)
        )
        Spacer(Modifier.height(2.dp))
        Text(m.text, color = TextMain, fontSize = 17.sp, lineHeight = 23.sp)
        Row(Modifier.align(Alignment.End).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(m.time, color = if (user) Color(0xFFD7F6FA) else Muted, fontSize = 12.sp)
            if (user) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.DoneAll, null, tint = Color(0xFFD7F6FA), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun TypingRow() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RobotAvatar(46.dp)
        Spacer(Modifier.width(10.dp))
        Text("Думаю…", color = Muted, fontSize = 15.sp)
    }
}

@Composable
fun Composer(value: String, onChange: (String) -> Unit, sending: Boolean, onAttach: () -> Unit, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f).heightIn(min = 56.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xCC041A25))
                .border(BorderStroke(2.dp, Accent), RoundedCornerShape(30.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onAttach) {
                Icon(Icons.Filled.AttachFile, "Прикрепить", tint = Color(0xFFBFE9F5), modifier = Modifier.size(28.dp))
            }
            Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFF1D4A58)))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = TextStyle(color = TextMain, fontSize = 17.sp),
                cursorBrush = SolidColor(Accent),
                maxLines = 4,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 14.dp),
                decorationBox = { inner ->
                    if (value.isEmpty()) Text("Написать сообщение…", color = Muted, fontSize = 17.sp)
                    inner()
                }
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(58.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF3FE0F2), Color(0xFF12A9BD))))
                .clickable(enabled = !sending) { onAction() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (value.isBlank()) Icons.Filled.Mic else Icons.Filled.Send,
                contentDescription = if (value.isBlank()) "Голос" else "Отправить",
                tint = Color(0xFF032028), modifier = Modifier.size(30.dp)
            )
        }
    }
}

private const val SERVER_URL = "https://neuropomoshchnikapp.onrender.com/chat"
private const val APP_KEY = "" // если задали APP_KEY на сервере, впишите то же значение

fun askServer(message: String, tool: String, history: List<ChatMessage>): String {
    var lastError = ""
    // Render на бесплатном тарифе "просыпается" до минуты, поэтому 2 попытки
    for (attempt in 1..2) {
        try {
            val connection = java.net.URL(SERVER_URL).openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 45000
            connection.readTimeout = 90000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (APP_KEY.isNotEmpty()) connection.setRequestProperty("X-App-Key", APP_KEY)
            val hist = org.json.JSONArray()
            history.forEach {
                hist.put(org.json.JSONObject().put("role", if (it.fromUser) "user" else "assistant").put("content", it.text))
            }
            val payload = org.json.JSONObject().put("message", message).put("tool", tool).put("history", hist)
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            connection.disconnect()
            if (code in 200..299) {
                val answer = org.json.JSONObject(body).optString("answer")
                return answer.ifBlank { "Сервер не прислал ответ" }
            }
            lastError = "Сервер ответил с ошибкой $code"
            if (code < 500) break
        } catch (e: Exception) {
            lastError = "Нет связи с сервером. Проверьте интернет и попробуйте ещё раз."
        }
    }
    return lastError
}
