import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import gamenight.shared.generated.resources.Res
import gamenight.shared.generated.resources.quiz_art
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ArrowBack
import kotlin.math.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lockrion.gamenight.hub.readDeskSetting
import com.lockrion.gamenight.hub.writeDeskSetting
import com.lockrion.gamenight.ui.theme.GameNightColors

@Composable
fun App() {
    var russian by remember { mutableStateOf(readDeskSetting("language") == "RU") }
    var settings by remember { mutableStateOf(false) }
    var players by remember { mutableStateOf(1) }
    var setup by remember { mutableStateOf(false) }
    var game by remember { mutableStateOf<com.lockrion.gamenight.quiz.QuizGame?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    var theme by remember { mutableStateOf(readDeskSetting("theme") ?: "dark") }
    var voice by remember { mutableStateOf(readDeskSetting("voice") != "false") }
    var sound by remember { mutableStateOf(readDeskSetting("sound") != "false") }
    var vibration by remember { mutableStateOf(readDeskSetting("vibration") != "false") }
    val dark = when(theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    fun tr(ru: String, en: String) = if (russian) ru else en
    MaterialTheme(colors = if (dark) darkColors(primary = GameNightColors.EmeraldPrimary, secondary = GameNightColors.EmeraldPrimary, background = GameNightColors.BgCharcoal, surface = GameNightColors.CardSurface, onBackground = GameNightColors.TextPrimary, onSurface = GameNightColors.TextPrimary, onPrimary = Color(0xFF130D25)) else lightColors(primary = Color(0xFF6941A5), secondary = Color(0xFF916000), background = Color(0xFFF7F2FC), surface = Color.White, onPrimary = Color.White), shapes = Shapes(RoundedCornerShape(12.dp), RoundedCornerShape(20.dp), RoundedCornerShape(28.dp))) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colors.background)) {
            HexBackground(Modifier.fillMaxSize(), if (dark) GameNightColors.HexStroke else Color(0xFFE5D9F0))
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colors.onBackground) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (!settings && !setup) {
                        Spacer(Modifier.width(48.dp))
                        Column(Modifier.weight(1f).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("GameNight", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(tr("Выберите игру", "Choose a game"), fontSize = 13.sp,
                                color = MaterialTheme.colors.onBackground.copy(alpha = .75f))
                        }
                    } else {
                        Text(if (settings) tr("НАСТРОЙКИ", "SETTINGS") else tr("ЭРУДИТ", "QUIZ"),
                            modifier = Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Black,
                            letterSpacing = if (settings) 0.sp else 3.sp)
                    }
                    IconButton(onClick = { if (settings) settings = false else if (game != null) confirmExit = true else if (setup) setup = false else settings = true }) {
                        Icon(if (settings || setup || game != null) Icons.Default.ArrowBack else Icons.Default.Settings, contentDescription = if (settings || setup) tr("Назад", "Back") else tr("Настройки", "Settings"), tint = MaterialTheme.colors.primary)
                    }
                }
                if (confirmExit) {
                    AlertDialog(onDismissRequest = { confirmExit = false }, title = { Text(tr("Завершить игру?", "End game?")) }, text = { Text(tr("Прогресс партии будет потерян.", "Game progress will be lost.")) }, confirmButton = { TextButton(onClick = { confirmExit = false; game = null; setup = false }) { Text(tr("Выйти", "Exit")) } }, dismissButton = { TextButton(onClick = { confirmExit = false }) { Text(tr("Продолжить", "Continue")) } })
                }
                if (settings) {
                    Surface(shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colors.primary.copy(alpha = .45f)), color = MaterialTheme.colors.surface) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(tr("Язык", "Language"), fontWeight = FontWeight.Bold)
                        Row { listOf(false, true).forEach { ru -> TextButton(onClick = { russian = ru; writeDeskSetting("language", if (ru) "RU" else "EN") }) { Text(if (ru) "Русский" else "English", color = if (ru == russian) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface.copy(alpha = .6f)) } } }
                        Divider()
                        Text(tr("Тема", "Theme"))
                        Row { listOf("system", "light", "dark").forEach { item -> TextButton(onClick = { theme = item; writeDeskSetting("theme", item) }) { Text((if (theme == item) "✓ " else "") + when(item) { "system" -> tr("Системная", "System"); "light" -> tr("Светлая", "Light"); else -> tr("Тёмная", "Dark") }) } } }
                        Divider()
                        SettingSwitch(tr("Голосовой ведущий", "Voice host"), voice) { voice = it; writeDeskSetting("voice", it.toString()) }
                        SettingSwitch(tr("Звуковые эффекты", "Sound effects"), sound) { sound = it; writeDeskSetting("sound", it.toString()) }
                        SettingSwitch(tr("Вибрация", "Vibration"), vibration) { vibration = it; writeDeskSetting("vibration", it.toString()) }
                        Divider()
                        Text(tr("О GAMENIGHT", "About GAMENIGHT"), color = MaterialTheme.colors.primary)
                        Text("Lockrion · 1.0.0", color = MaterialTheme.colors.onSurface.copy(alpha = .6f))
                    }
                }
                } else if (setup) {
                    Card(Modifier.fillMaxWidth(), elevation = 0.dp) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (game == null) {
                                Image(painterResource(Res.drawable.quiz_art), contentDescription = null, modifier = Modifier.size(180.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Fit)
                                Text(tr("Количество игроков", "Number of players"))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    OutlinedButton(onClick = { players-- }, enabled = players > 1) { Text("−") }
                                    Text(players.toString(), style = MaterialTheme.typography.h3, fontWeight = FontWeight.Bold, color = MaterialTheme.colors.secondary)
                                    OutlinedButton(onClick = { players++ }, enabled = players < 12) { Text("+") }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${60 / players}", style = MaterialTheme.typography.h5, fontWeight = FontWeight.Bold)
                                        Text(tr("Раундов", "Rounds"))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${remember(russian) { com.lockrion.gamenight.quiz.quizQuestions(russian).size }}", style = MaterialTheme.typography.h5, fontWeight = FontWeight.Bold)
                                        Text(tr("Вопросов в базе", "Questions in bank"))
                                    }
                                }
                                Button(onClick = { game = com.lockrion.gamenight.quiz.QuizGame(players, com.lockrion.gamenight.quiz.quizQuestions(russian), history = com.lockrion.gamenight.quiz.QuizHistory(readDeskSetting("quiz_seen_ids").orEmpty(), { writeDeskSetting("quiz_seen_ids", it) })) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), colors = ButtonDefaults.buttonColors(backgroundColor = GameNightColors.AmberAccent, contentColor = Color(0xFF130D25))) { Text(tr("Начать игру", "Start game"), fontWeight = FontWeight.Bold) }
                            } else {
                                com.lockrion.gamenight.quiz.QuizGameScreen(game!!, russian, voice) { game = null; setup = false }
                            }
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val accent = if (dark) GameNightColors.AmberAccent else Color(0xFF916000)
                        val shape = RoundedCornerShape(16.dp)
                        val surface = if (dark) Color(0xFF151023) else MaterialTheme.colors.surface
                        val openLabel = tr("Открыть", "Open")
                        Column(
                            Modifier.weight(1f).clip(shape).background(surface)
                                .border(1.dp, accent, shape)
                                .clickable(onClickLabel = openLabel, role = androidx.compose.ui.semantics.Role.Button) { setup = true },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                Image(painterResource(Res.drawable.quiz_art), contentDescription = null,
                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.2f)
                                    .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0f), surface))))
                            }
                            Text(tr("Эрудит", "Quiz"), fontWeight = FontWeight.Bold,
                                fontSize = 16.sp, color = MaterialTheme.colors.onSurface)
                            Spacer(Modifier.height(10.dp))
                            Text(tr("1–12 игроков", "1–12 players"),
                                color = MaterialTheme.colors.onSurface.copy(alpha = .76f), fontSize = 12.sp)
                            val buttonShape = RoundedCornerShape(9.dp)
                            Box(Modifier.fillMaxWidth().padding(9.dp).heightIn(min = 40.dp)
                                .background(accent.copy(alpha = .16f), buttonShape)
                                .border(1.dp, accent.copy(alpha = .75f), buttonShape),
                                contentAlignment = Alignment.Center) {
                                Text(openLabel, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                    color = MaterialTheme.colors.onSurface)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colors.primary))
    }
}

@Composable
private fun HexBackground(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val radius = 34.dp.toPx()
        val hexHeight = sqrt(3f) * radius
        val step = 1.5f * radius
        val path = Path()
        for (col in 0..(size.width / step).toInt() + 2) {
            for (row in 0..(size.height / hexHeight).toInt() + 2) {
                val cx = col * step
                val cy = row * hexHeight + if (col % 2 == 1) hexHeight / 2f else 0f
                path.reset()
                for (i in 0 until 6) {
                    val angle = i * PI / 3
                    val x = cx + radius * cos(angle).toFloat()
                    val y = cy + radius * sin(angle).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color, style = Stroke(width = 1.dp.toPx()))
            }
        }
    }
}
