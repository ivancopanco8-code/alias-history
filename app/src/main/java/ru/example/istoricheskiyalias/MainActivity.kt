package ru.example.istoricheskiyalias

import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import org.json.JSONArray

private val Navy = Color(0xFF142338)
private val Panel = Color(0xFF203650)
private val Gold = Color(0xFFD8B875)
private val Parchment = Color(0xFFF3E8D0)
private val Ink = Color(0xFF30271D)
private val Wine = Color(0xFF8C3945)
private val Green = Color(0xFF287A5A)

private data class CardData(val word:String, val epoch:String, val difficulty:String, val category:String, val art:String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // === СКРЫВАЕМ СИСТЕМНУЮ НАВИГАЦИОННУЮ ПАНЕЛЬ ===
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
        // =============================================

        val deck = try {
            val text = assets.open("cards.json").bufferedReader().use { it.readText() }
            val a = JSONArray(text)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                CardData(o.getString("word"), o.getString("epoch"), o.getString("difficulty"), o.getString("category"), o.getString("art"))
            }
        } catch (_: Exception) { emptyList() }

        setContent { AliasApp(deck) }
    }
}

@Composable private fun AliasApp(deck:List<CardData>) {
    var roundWords by remember { mutableStateOf(listOf<Pair<String, Boolean>>()) } // слово + угадано ли
    var skipped by rememberSaveable { mutableIntStateOf(0) }
    var rounds by rememberSaveable { mutableIntStateOf(6) }
    var page by rememberSaveable { mutableStateOf("home") }
    var aName by rememberSaveable { mutableStateOf("Команда 1") }
    var bName by rememberSaveable { mutableStateOf("Команда 2") }
    var targetScore by rememberSaveable { mutableIntStateOf(20) }
var turnTime by rememberSaveable { mutableIntStateOf(60) }
var penalty by rememberSaveable { mutableStateOf(true) }
var lastWordTime by rememberSaveable { mutableIntStateOf(0) } // 0 = без ограничения
var difficulties by rememberSaveable { mutableStateOf(setOf("Лёгкий", "Средний", "Сложный")) }
    var seconds by rememberSaveable { mutableIntStateOf(60) }
    var round by rememberSaveable { mutableIntStateOf(1) }
    var active by rememberSaveable { mutableIntStateOf(0) }
    var aScore by rememberSaveable { mutableIntStateOf(0) }
    var bScore by rememberSaveable { mutableIntStateOf(0) }
    var remaining by rememberSaveable { mutableIntStateOf(60) }
    var running by rememberSaveable { mutableStateOf(false) }
    var hardcore by rememberSaveable { mutableStateOf(false) }
    var epochs by remember { mutableStateOf(deck.map{it.epoch}.toSet()) }
    var playDeck by remember { mutableStateOf<List<CardData>>(filtered.shuffled()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val filtered = deck.filter { it.epoch in epochs && it.difficulty in difficulties && (!hardcore || it.difficulty=="Сложный") }
    val card = playDeck.getOrNull(index)
    val team = if(active==0) aName else bName
    LaunchedEffect(running,remaining) {
        if(running && remaining>0) { delay(1000); remaining-- }
        else if(running && remaining==0) { running=false; page="roundresults" }
    }
    MaterialTheme(colorScheme=darkColorScheme(primary=Gold,secondary=Wine,background=Navy,surface=Panel,onPrimary=Ink,onBackground=Color.White,onSurface=Color.White)) {
        Surface(Modifier.fillMaxSize(),color=Navy) {
            when(page) {
    "home" -> Home(
        onNewGame = { page = "teams" },
        onSettings = { page = "home" }
    )
    "teams" -> TeamsScreen(
        team1 = aName,
        onTeam1Change = { aName = it },
        team2 = bName,
        onTeam2Change = { bName = it },
        onBack = { page = "home" },
        onNext = { page = "settings" }
    )
    "pregame" -> PreGameScreen(
    team = team,
    score = if (active == 0) aScore else bScore,
    skipped = 0, // пока 0, позже можно считать
    time = turnTime,
    onStart = { remaining = turnTime; running = true; page = "game" }
)
    "settings" -> GameSettingsScreen(
        targetScore = targetScore,
        onTargetScore = { targetScore = it },
        turnTime = turnTime,
        onTurnTime = { turnTime = it },
        penalty = penalty,
        onPenalty = { penalty = it },
        lastWordTime = lastWordTime,
        onLastWordTime = { lastWordTime = it },
        difficulties = difficulties,
        onDifficulties = { difficulties = it },
        onBack = { page = "teams" },
        onNext = {
        aScore = 0
        bScore = 0
        round = 1
        active = 0
        remaining = turnTime
        playDeck = filtered.shuffled()
        index = 0
        skipped = 0
        roundWords = emptyList()
        page = "ready"    
        }
    )

"roundresults" -> RoundResultsScreen(
    team = team,
    words = roundWords,
    onWordsChange = { roundWords = it },
    onContinue = {
        val finalCorrect = roundWords.count { it.second }
        if (active == 0) aScore = finalCorrect else bScore = finalCorrect
        roundWords = emptyList()
        skipped = 0
        if (round >= rounds) {
            page = "result"
        } else {
            round++
            active = 1 - active
            remaining = turnTime
            playDeck = filtered.shuffled()   // ← добавь эту строку
            index = 0
            page = "ready"
        }
    }
)
    
    "ready" -> Ready(
    team = team,
    round = round,
    aName = aName,
    aScore = aScore,
    bName = bName,
    bScore = bScore,
    targetScore = targetScore,
    onStart = { page = "pregame" },
    onHome = { page = "home" }
)
"game" -> if (card != null) {
    val currentCard = card
    Game(
        team = team,
        card = currentCard,
        time = remaining,
        score = if (active == 0) aScore else bScore,
        skipped = skipped,
        onCorrect = {
            roundWords = roundWords + (currentCard.word to true)
            if (active == 0) aScore++ else bScore++
            index++
        },
        onSkip = {
            roundWords = roundWords + (currentCard.word to false)
            skipped++
            index++
        },
        onFinish = { running = false; page = "roundresults" }
    )
} else Ready(
    team = "Нет карточек",
    round = round,
    aName = aName,
    aScore = aScore,
    bName = bName,
    bScore = bScore,
    targetScore = targetScore,
    onStart = { page = "settings" },
    onHome = { page = "settings" }
)
"end" -> RoundEnd(team, if (active == 0) aScore else bScore, aName, aScore, bName, bScore, round, rounds,
    { if (round >= rounds) page = "result" else { round++; active = 1 - active; remaining = turnTime; skipped = 0; page = "ready" } },
    { running = false; page = "home" }
)
"result" -> Result(aName, aScore, bName, bScore, { page = "settings" }, { page = "home" })
"cards" -> Cards(deck, { page = "home" })
            }
        }
    }
}
@Composable private fun Brand() {
    Text("✦",color=Gold,fontSize=32.sp)
    Text("ИСТОРИЧЕСКИЙ",color=Gold,fontSize=14.sp,fontWeight=FontWeight.Bold,letterSpacing=3.sp)
    Text("ALIAS",color=Color.White,fontSize=42.sp,fontWeight=FontWeight.Black,letterSpacing=5.sp)
    Text("ИСТОРИЯ РОССИИ В ТВОИХ РУКАХ",color=Parchment,fontSize=10.sp,letterSpacing=2.sp)
}

@Composable
private fun Home(
    onNewGame: () -> Unit,
    onSettings: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        // Фон
        Image(
            painter = painterResource(R.drawable.bg_home),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.8f))

            // Логотип
            // Вместо Image с logo_title поставь это:
Text(
    text = "Исторический",
    color = Color(0xFFFFD700),
    fontSize = 28.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 1.sp
)
Text(
    text = "ALIAS",
    color = Color(0xFFFFD700),
    fontSize = 48.sp,
    fontWeight = FontWeight.Black,
    letterSpacing = 2.sp
)

            // Белая нижняя панель с кнопками
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = Color.Black.copy(alpha = 0.95f),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Новая игра
                    Button(
                        onClick = onNewGame,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00)),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Text(
                            "Новая игра",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Настройки
                    OutlinedButton(
                        onClick = onSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(2.dp, Color(0xFFFF8C00))
                    ) {
                        Text(
                            "Настройки",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF8C00)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamsScreen(
    team1: String,
    onTeam1Change: (String) -> Unit,
    team2: String,
    onTeam2Change: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    // Если имена пустые — сразу ставим случайные
    LaunchedEffect(Unit) {
        if (team1.isBlank()) onTeam1Change(randomTeamNames.random())
        if (team2.isBlank()) onTeam2Change(randomTeamNames.random())
    }
    
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        // Верхняя панель
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFFFF8C00))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = Color.White)
            }
            Text(
                "Команды",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        // Команды
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TeamNameCard(team1, onTeam1Change)
            TeamNameCard(team2, onTeam2Change)
        }

        Spacer(Modifier.weight(1f))

        // Нижние подсказки
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Shuffle, contentDescription = null, tint = Color.Gray)
                Text("Случайное название", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Gray)
                Text("Дважды нажмите\nна название", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = Color.Gray)
                Text("Своё название", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Gray)
                Text("Удерживайте\nназвание команды", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            }
        }

        // Кнопка Далее
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("Далее", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TeamNameCard(name: String, onChange: (String) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .combinedClickable(
                onClick = { onChange(randomTeamNames.random()) },
                onLongClick = { showDialog = true }
            ),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = if (name.isBlank()) "Нажми для случайного названия" else name,
                modifier = Modifier.padding(horizontal = 20.dp),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = if (name.isBlank()) Color.Gray else Color.Black
            )
        }
    }

    if (showDialog) {
        var text by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Название команды") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(text.ifBlank { randomTeamNames.random() })
                    showDialog = false
                }) { Text("ОК") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Отмена") }
            }
        )
    }
}

private val randomTeamNames = listOf(
    "Рюриковичи", "Бояре", "Стрельцы", "Казаки", "Опричники",
    "Декабристы", "Народники", "Большевики", "Белогвардейцы",
    "Красная Армия", "Партизаны", "Космонавты", "Целинники",
    "Перестройщики", "Новые русские", "Кремлёвские", "Московиты"
)
@Composable
private fun GameSettingsScreen(
    targetScore: Int,
    onTargetScore: (Int) -> Unit,
    turnTime: Int,
    onTurnTime: (Int) -> Unit,
    penalty: Boolean,
    onPenalty: (Boolean) -> Unit,
    lastWordTime: Int,
    onLastWordTime: (Int) -> Unit,
    difficulties: Set<String>,
    onDifficulties: (Set<String>) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        // Верхняя панель
        Row(
            Modifier.fillMaxWidth().background(Color(0xFFFF8C00)).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = Color.Black)
            }
            Text("Настройки", color = Color.Black, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }

        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { Spacer(Modifier.height(8.dp)) }

            // Количество очков
            item {
                SettingSlider(
                    title = "Количество очков", 
                    subtitle = "для достижения победы",
                    value = targetScore.toFloat(),
                    valueRange = 10f..50f,
                    steps = 7,
                    onValueChange = { onTargetScore(it.toInt()) },
                    display = "$targetScore"
                )
            }

            // Время хода
            item {
                SettingSlider(
                    title = "Время хода",
                    subtitle = "продолжительность в секундах", 
                    value = turnTime.toFloat(),
                    valueRange = 30f..120f,
                    steps = 5,
                    onValueChange = { onTurnTime(it.toInt()) },
                    display = "$turnTime"
                )
            }

            // Штраф
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Штраф за пропуск", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                        Text("минус один балл за пропущенное слово", fontSize = 13.sp, color = Color.DarkGray)
                    }
                    Switch(checked = penalty, onCheckedChange = onPenalty, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFFFF8C00)))
                }
            }

            // Дополнительное время
            item {
                SettingSlider(
                    title = "Дополнительное время", 
                    subtitle = "на последнее слово в секундах",
                    value = lastWordTime.toFloat(),
                    valueRange = 0f..15f,
                    steps = 14,
                    onValueChange = { onLastWordTime(it.toInt()) },
                    display = if (lastWordTime == 0) "∞" else "$lastWordTime"
                )
            }

            // Сложность
            item {
                Text("Сложность карточек", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Лёгкий", "Средний", "Сложный").forEach { level ->
                        FilterChip(
                            selected = level in difficulties,
                            onClick = {
                                onDifficulties(
                                    if (level in difficulties) difficulties - level else difficulties + level
                                )
                            },
                            label = { Text(level) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }

        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("Далее", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun SettingSlider(
    title: String,
    subtitle: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    display: String
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                Text(subtitle, fontSize = 13.sp, color = Color.Black)
            }
            Text(display, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF8C00))
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(thumbColor = Color(0xFFFF8C00), activeTrackColor = Color(0xFFFF8C00))
        )
    }
}

@Composable
private fun Ready(
    team: String,
    round: Int,
    aName: String,
    aScore: Int,
    bName: String,
    bScore: Int,
    targetScore: Int,
    onStart: () -> Unit,
    onHome: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        // Верхняя оранжевая панель с рейтингом
        Box(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFFFF8C00))
                .padding(bottom = 24.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("РЕЙТИНГ", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                        Text("$targetScore", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(aName, color = Color.White, fontSize = 18.sp)
                        Text(bName, color = Color.White, fontSize = 18.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$aScore", color = Color.White, fontSize = 18.sp)
                        Text("$bScore", color = Color.White, fontSize = 18.sp)
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Центр экрана
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Раунд $round \\ Ход 1", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            Spacer(Modifier.height(8.dp))
            Text("следующая команда", fontSize = 16.sp, color = Color.Gray)
            Spacer(Modifier.height(8.dp))
            Text(team, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF8C00))
        }

        Spacer(Modifier.weight(1f))

        // Кнопка
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("Поехали!", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun Game(
    team: String,
    card: CardData,
    time: Int,
    score: Int,
    skipped: Int,
    onCorrect: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit
) {
    var offsetY by remember { mutableStateOf(0f) }
    val threshold = 150f

    Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        // Верхняя оранжевая панель
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFFFF8C00))
                .padding(top = 48.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(team, color = Color.White, fontSize = 22.sp)
            Text("$score", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
            Text("ОТГАДАНО", color = Color.White, fontSize = 14.sp)
        }

        // Карточка со словом (свайпаемая)
        Box(
            Modifier
                .align(Alignment.Center)
                .offset { IntOffset(0, offsetY.roundToInt()) }
                .size(280.dp)
                .background(Color.White, CircleShape)
                .border(2.dp, Color.LightGray, CircleShape)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            when {
                                offsetY < -threshold -> onCorrect()
                                offsetY > threshold -> onSkip()
                            }
                            offsetY = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            offsetY += dragAmount
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                card.word,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp)
            )
        }

        // Нижняя серая панель
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xFF9E9E9E))
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("ПРОПУЩЕНО", color = Color.White, fontSize = 14.sp)
            Text("$skipped", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                Text(
                    "%02d:%02d".format(time / 60, time % 60),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
private fun RoundResultsScreen(
    team: String,
    words: List<Pair<String, Boolean>>,
    onWordsChange: (List<Pair<String, Boolean>>) -> Unit,
    onContinue: () -> Unit
) {
    val correctCount = words.count { it.second }

    Column(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        // Верхняя панель
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFFFF8C00))
                .padding(top = 48.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("РЕЗУЛЬТАТЫ", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(team, color = Color.White, fontSize = 18.sp)
                Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
                    Text("+$correctCount", modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = Color(0xFFFF8C00), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Список слов
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            itemsIndexed(words) { index, (word, isCorrect) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clickable {
                            val newList = words.toMutableList()
                            newList[index] = word to !isCorrect
                            onWordsChange(newList)
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(word, fontSize = 18.sp, color = Color.Black)
                    Icon(
                        Icons.Default.ThumbUp,
                        contentDescription = null,
                        tint = if (isCorrect) Color(0xFFFF8C00) else Color.LightGray,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // Кнопка
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("Продолжить", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable private fun RoundEnd(team: String, gained: Int, a: String, ascore: Int, b: String, bscore: Int, round: Int, limit: Int, next: () -> Unit, home: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("ВРЕМЯ ВЫШЛО!", color = Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Text(team, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Очки команды: $gained", color = Parchment)
        Spacer(Modifier.height(24.dp))
        Score(a, ascore, b, bscore)
        Text("Раунд $round из $limit", color = Parchment)
        Spacer(Modifier.height(20.dp))
        GoldButton(if (round >= limit) "ИТОГИ ИГРЫ" else "СЛЕДУЮЩАЯ КОМАНДА", next)
        GhostButton("ЗАВЕРШИТЬ ИГРУ", home)
    }
}

@Composable private fun Result(a: String, ascore: Int, b: String, bscore: Int, again: () -> Unit, home: () -> Unit) {
    val winner = when { ascore > bscore -> a; bscore > ascore -> b; else -> null }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("✦", color = Gold, fontSize = 44.sp)
        Text("ИТОГИ ПАРТИИ", color = Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Text(winner?.let { "ПОБЕДИТЕЛЬ — $it" } ?: "НИЧЬЯ!", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Score(a, ascore, b, bscore)
        Spacer(Modifier.height(30.dp))
        GoldButton("СЫГРАТЬ ЕЩЁ", again)
        GhostButton("В ГЛАВНОЕ МЕНЮ", home)
    }
}

@Composable private fun Cards(cards: List<CardData>, back: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("КОЛОДА ИСТОРИИ РОССИИ", color = Gold, fontWeight = FontWeight.Bold)
        Text("${cards.size} карточек • эпохи • уровни сложности", color = Parchment, fontSize = 12.sp)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(cards) { c ->
                Surface(color = Panel, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(c.art, fontSize = 24.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.word, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("${c.epoch} • ${c.category}", color = Parchment, fontSize = 10.sp)
                        }
                        Text(c.difficulty, color = Gold, fontSize = 10.sp)
                    }
                }
            }
        }
        GhostButton("НАЗАД", back)
    }
}

@Composable private fun Score(a: String, ascore: Int, b: String, bscore: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(a, color = Parchment, textAlign = TextAlign.Center)
            Text("$ascore", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Text(":", color = Parchment, fontSize = 24.sp)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(b, color = Parchment, textAlign = TextAlign.Center)
            Text("$bscore", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun GoldButton(label: String, action: () -> Unit) {
    Button(action, Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink), shape = RoundedCornerShape(14.dp)) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable private fun GhostButton(label: String, action: () -> Unit) {
    OutlinedButton(action, Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Parchment), shape = RoundedCornerShape(14.dp)) {
        Text(label)
    }
}

@Composable
private fun PreGameScreen(
    team: String,
    score: Int,
    skipped: Int,
    time: Int,
    onStart: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5))) {
        // Декоративные овалы (можно упростить)
        // Верхняя оранжевая часть
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFFFF8C00))
                .padding(top = 48.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(team, color = Color.White, fontSize = 22.sp)
            Text("$score", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
            Text("ОТГАДАНО", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }

        // Большая кнопка по центру
        Box(
            Modifier
                .align(Alignment.Center)
                .size(220.dp)
                .background(Color(0xFF2196F3), CircleShape)
                .clickable { onStart() },
            contentAlignment = Alignment.Center
        ) {
            Text("Начать", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        }

        // Нижняя серая часть
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xFF9E9E9E))
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("ПРОПУЩЕНО", color = Color.White, fontSize = 16.sp)
            Text("$skipped", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                Text(
                    "%02d:%02d".format(time / 60, time % 60),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            
        }
    }
}
