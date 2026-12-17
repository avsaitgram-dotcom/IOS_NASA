package com.nasaa.ios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.BLACK
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        setContent { NasaaApp() }
    }
}

private enum class Stage { INTRO, BOOT, SETUP, HOME }
private val wallpaper = Brush.linearGradient(
    listOf(Color(0xFF101D54), Color(0xFF496BC5), Color(0xFFB5A8E8), Color(0xFFF1B8D1))
)

@Composable
fun NasaaApp() {
    var stage by remember { mutableStateOf(Stage.INTRO) }
    var step by remember { mutableIntStateOf(0) }
    var language by remember { mutableStateOf("Русский") }
    var region by remember { mutableStateOf("Казахстан") }
    var wifi by remember { mutableStateOf(true) }
    var privacy by remember { mutableStateOf(true) }
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var dark by remember { mutableStateOf(true) }
    var appPage by remember { mutableStateOf("Домой") }
    var control by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }

    BackHandler(enabled = stage != Stage.INTRO || control || appPage != "Домой" || locked) {
        when {
            control -> control = false
            locked -> locked = false
            appPage != "Домой" -> appPage = "Домой"
            stage == Stage.HOME -> stage = Stage.INTRO
            stage == Stage.SETUP && step > 0 -> step--
            else -> stage = Stage.INTRO
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            AnimatedContent(stage, transitionSpec = {
                fadeIn(tween(500)) togetherWith fadeOut(tween(250))
            }, label = "stage") { current ->
                when (current) {
                    Stage.INTRO -> IntroScreen { stage = Stage.BOOT }
                    Stage.BOOT -> BootScreen {
                        stage = Stage.SETUP
                        step = 0
                    }
                    Stage.SETUP -> SetupScreen(
                        step, { step = it }, language, { language = it },
                        region, { region = it }, wifi, { wifi = it },
                        privacy, { privacy = it }, first, { first = it },
                        last, { last = it }, password, { password = it },
                        onFinish = { stage = Stage.HOME }
                    )
                    Stage.HOME -> {
                        Box(Modifier.fillMaxSize()) {
                            if (locked) LockScreen(first.ifBlank { "Пользователь" }) { locked = false }
                            else if (control) ControlCenter(dark, { dark = it }, { control = false })
                            else HomeScreen(
                                first.ifBlank { "Пользователь" }, dark,
                                onOpen = { appPage = it },
                                onControl = { control = true },
                                onLock = { locked = true }
                            ) { dark = it }
                            if (!locked && !control && appPage != "Домой") {
                                AppWindow(appPage, dark, onClose = { appPage = "Домой" })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroScreen(onRun: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF070B18), Color(0xFF202D58), Color(0xFF090D1A)))),
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Text("NASaa", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("IOS", color = Color(0xFFB9C9FF), fontSize = 18.sp, letterSpacing = 9.sp)
            Spacer(Modifier.height(90.dp))
            var pressed by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(if (pressed) .94f else 1f, label = "button")
            Button(
                onClick = { pressed = true; onRun() },
                modifier = Modifier.fillMaxWidth().height(66.dp).scale(scale),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF111A38))
            ) { Text("RUN IOS NASA", fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
            Spacer(Modifier.height(22.dp))
            Text("Визуальная симуляция интерфейса", color = Color.White.copy(.58f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun AppleBootMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 100f
        val sy = size.height / 100f
        drawContext.transform.scale(sx, sy, pivot = androidx.compose.ui.geometry.Offset.Zero)

        val body = Path().apply {
            moveTo(50f, 29f)
            cubicTo(42f, 22f, 29f, 21f, 20f, 29f)
            cubicTo(9f, 39f, 13f, 57f, 19f, 71f)
            cubicTo(25f, 85f, 31f, 96f, 41f, 95f)
            cubicTo(46f, 95f, 49f, 91f, 56f, 91f)
            cubicTo(63f, 91f, 67f, 96f, 73f, 94f)
            cubicTo(83f, 91f, 90f, 74f, 94f, 61f)
            cubicTo(80f, 56f, 77f, 39f, 89f, 29f)
            cubicTo(80f, 19f, 65f, 20f, 57f, 27f)
            cubicTo(54f, 29f, 52f, 30f, 50f, 29f)
            close()
        }
        val leaf = Path().apply {
            moveTo(54f, 23f)
            cubicTo(54f, 12f, 63f, 4f, 76f, 3f)
            cubicTo(77f, 14f, 68f, 22f, 54f, 23f)
            close()
        }
        drawPath(body, Color.White)
        drawPath(leaf, Color.White)
    }
}

@Composable
private fun BootScreen(onDone: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        visible = true
        for (i in 1..100) { progress = i / 100f; delay(28) }
        delay(350)
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(visible, enter = fadeIn(tween(1300)) + scaleIn(initialScale = .75f)) {
                AppleBootMark(Modifier.size(92.dp))
            }
            Spacer(Modifier.height(34.dp))
            Text("NASaa IOS", color = Color.White, fontSize = 18.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(24.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.width(110.dp).height(2.dp),
                color = Color.White, trackColor = Color.White.copy(.2f))
            Spacer(Modifier.height(10.dp))
            Text("Загрузка интерфейса…", color = Color.White.copy(.5f), fontSize = 11.sp)
        }
        Text("ВИЗУАЛЬНАЯ СИМУЛЯЦИЯ", color = Color.White.copy(.25f), fontSize = 9.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp), letterSpacing = 2.sp)
    }
}

@Composable
private fun SetupScreen(
    step: Int, setStep: (Int) -> Unit,
    language: String, setLanguage: (String) -> Unit,
    region: String, setRegion: (String) -> Unit,
    wifi: Boolean, setWifi: (Boolean) -> Unit,
    privacy: Boolean, setPrivacy: (Boolean) -> Unit,
    first: String, setFirst: (String) -> Unit,
    last: String, setLast: (String) -> Unit,
    password: String, setPassword: (String) -> Unit,
    onFinish: () -> Unit
) {
    val titles = listOf("Здравствуйте", "Язык", "Регион", "Wi-Fi", "Конфиденциальность", "Ваш профиль", "Пароль", "Всё готово")
    Box(Modifier.fillMaxSize().background(wallpaper).padding(24.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("NASaa IOS  •  НАСТРОЙКА", color = Color.White.copy(.7f), fontSize = 11.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(40.dp))
                AnimatedContent(step, label = "setup-step") { current ->
                    Column {
                        Text(titles[current], color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        when (current) {
                            0 -> Text("Добро пожаловать. Давайте подготовим ваше устройство.", color = Color.White, fontSize = 17.sp)
                            1 -> ChoiceList(listOf("Русский", "English", "Қазақша"), language, setLanguage)
                            2 -> ChoiceList(listOf("Казахстан", "Россия", "США", "Германия", "Франция"), region, setRegion)
                            3 -> {
                                Text("Подключитесь к сети (демонстрационный режим).", color = Color.White)
                                Spacer(Modifier.height(16.dp))
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(.18f)).clickable { setWifi(!wifi) }.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Wifi, null, tint = Color.White)
                                    Text(" NASaa Wi-Fi", color = Color.White, modifier = Modifier.weight(1f))
                                    Switch(wifi, setWifi)
                                }
                            }
                            4 -> {
                                Text("Ваши настройки и данные профиля остаются локально в этой демонстрации.", color = Color.White, fontSize = 16.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(privacy, setPrivacy, colors = CheckboxDefaults.colors(checkedColor = Color.White, checkmarkColor = Color(0xFF24335D)))
                                    Text("Принимаю условия конфиденциальности", color = Color.White, fontSize = 13.sp)
                                }
                            }
                            5 -> {
                                OutlinedTextField(first, setFirst, label = { Text("Имя") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(last, setLast, label = { Text("Фамилия") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            6 -> {
                                Text("Создайте локальный пароль NASaa IOS. Это не пароль Apple ID.", color = Color.White)
                                Spacer(Modifier.height(14.dp))
                                OutlinedTextField(password, setPassword, label = { Text("Локальный пароль") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            7 -> Text("Язык: $language\nРегион: $region\nWi-Fi: ${if (wifi) "Подключён" else "Пропущен"}\nПрофиль: ${first.ifBlank { "Пользователь" }} $last",
                                color = Color.White, fontSize = 16.sp, lineHeight = 28.sp)
                        }
                    }
                }
            }
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(titles.size) { i ->
                        Box(Modifier.padding(3.dp).size(if (i == step) 18.dp else 6.dp, 6.dp)
                            .clip(CircleShape).background(if (i == step) Color.White else Color.White.copy(.35f)))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { if (step == 7) onFinish() else setStep(step + 1) },
                    enabled = when (step) { 4 -> privacy; 5 -> first.isNotBlank(); 6 -> password.length >= 4; else -> true },
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF24335D))
                ) { Text(if (step == 7) "Начать работу" else "Продолжить", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                if (step > 0) TextButton(onClick = { setStep(step - 1) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Назад", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ChoiceList(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(if (item == selected) .32f else .15f))
                .clickable { onSelect(item) }.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(item, color = Color.White, modifier = Modifier.weight(1f), fontSize = 16.sp)
                if (item == selected) Icon(Icons.Default.Check, null, tint = Color.White)
            }
        }
    }
}

private data class AppItem(val name: String, val emoji: String, val color: Color)
private val apps = listOf(
    AppItem("Телефон", "☎", Color(0xFF45C66B)), AppItem("Сообщения", "●", Color(0xFF35C96B)),
    AppItem("Фото", "✿", Color(0xFFE7A7C8)), AppItem("Камера", "◉", Color(0xFF555B68)),
    AppItem("Карты", "⌖", Color(0xFF4E9F82)), AppItem("Часы", "◷", Color(0xFF343A4B)),
    AppItem("Калькулятор", "＋", Color(0xFF59616D)), AppItem("Настройки", "⚙", Color(0xFF737D8E))
)

@Composable
private fun HomeScreen(
    user: String, dark: Boolean, onOpen: (String) -> Unit,
    onControl: () -> Unit, onLock: () -> Unit, setDark: (Boolean) -> Unit
) {
    val time = remember { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()) }
    var clock by remember { mutableStateOf(time.format(java.util.Date())) }
    LaunchedEffect(Unit) { while (true) { clock = time.format(java.util.Date()); delay(15000) } }
    Box(Modifier.fillMaxSize().background(wallpaper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("NASaa", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                Text("●  ▮▮▮  100%", color = Color.White, fontSize = 12.sp)
            }
            Spacer(Modifier.height(36.dp))
            Text(clock, color = Color.White, fontSize = 62.sp, fontWeight = FontWeight.Light)
            Text(java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale("ru")).format(java.util.Date()),
                color = Color.White.copy(.85f), fontSize = 16.sp)
            Spacer(Modifier.height(28.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(22.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(apps.size) { index ->
                    val app = apps[index]
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onOpen(app.name) }) {
                        Box(Modifier.size(58.dp).clip(RoundedCornerShape(17.dp)).background(app.color),
                            contentAlignment = Alignment.Center) {
                            Text(app.emoji, color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(app.name, color = Color.White, fontSize = 10.sp, textAlign = TextAlign.Center)
                    }
                }
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onOpen("Браузер") }) {
                        Box(Modifier.size(58.dp).clip(RoundedCornerShape(17.dp)).background(Color(0xFF62B9E8)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Explore, null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Text("Обзор", color = Color.White, fontSize = 10.sp)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White.copy(.22f)).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Телефон", "Сообщения", "Фото", "Музыка").forEach { name ->
                    Text("●", color = Color.White, fontSize = 28.sp, modifier = Modifier.clickable { onOpen(name) }.padding(6.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onControl) { Text("Центр управления", color = Color.White, fontSize = 11.sp) }
                TextButton(onClick = onLock) { Text("Блокировка", color = Color.White, fontSize = 11.sp) }
                TextButton(onClick = { setDark(!dark) }) { Text(if (dark) "Тёмная" else "Светлая", color = Color.White, fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun LockScreen(user: String, onUnlock: () -> Unit) {
    var now by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { while (true) { now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()); delay(10000) } }
    Box(Modifier.fillMaxSize().background(wallpaper).clickable { onUnlock() }, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(now, color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Light)
            Text(java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale("ru")).format(java.util.Date()),
                color = Color.White, fontSize = 17.sp)
            Spacer(Modifier.height(170.dp))
            Text("NASaa IOS", color = Color.White, fontSize = 17.sp)
            Text("Нажмите, чтобы разблокировать", color = Color.White.copy(.7f), fontSize = 12.sp)
        }
        Text("◉", color = Color.White, fontSize = 25.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 25.dp))
    }
}

@Composable
private fun ControlCenter(dark: Boolean, setDark: (Boolean) -> Unit, close: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xDD10182D)).clickable { close() }.padding(22.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xFF293653)).clickable(enabled = false) {}.padding(22.dp)) {
            Text("Центр управления", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ControlTile("Wi-Fi", Icons.Default.Wifi, Modifier.weight(1f))
                ControlTile("Bluetooth", Icons.Default.Bluetooth, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ControlTile("Фокус", Icons.Default.DoNotDisturbOn, Modifier.weight(1f))
                ControlTile("Яркость", Icons.Default.Brightness6, Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            Button(onClick = { setDark(!dark) }, modifier = Modifier.fillMaxWidth()) { Text(if (dark) "Включить светлую тему" else "Включить тёмную тему") }
            Text("Нажмите вне панели, чтобы закрыть", color = Color.White.copy(.6f), fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp))
        }
    }
}

@Composable
private fun ControlTile(title: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(.13f)).padding(17.dp)) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.height(8.dp))
        Text(title, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun AppWindow(name: String, dark: Boolean, onClose: () -> Unit) {
    var calc by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Color(0xFF101522)).padding(top = 28.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(if (dark) Color(0xFF171D2A) else Color(0xFFF4F5FA)).padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontSize = 25.sp, fontWeight = FontWeight.Bold,
                    color = if (dark) Color.White else Color(0xFF17213A), modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, null, tint = if (dark) Color.White else Color.Black) }
            }
            when (name) {
                "Калькулятор" -> {
                    Text(calc, color = if (dark) Color.White else Color.Black, fontSize = 48.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = TextAlign.End)
                    val keys = listOf("7","8","9","÷","4","5","6","×","1","2","3","−","C","0","=","+")
                    LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(9.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(keys.size) { i ->
                            val key = keys[i]
                            Button(onClick = {
                                calc = when (key) {
                                    "C" -> "0"
                                    "=" -> try { evaluateSimple(calc) } catch (_: Exception) { "Ошибка" }
                                    else -> if (calc == "0" || calc == "Ошибка") key else calc + key
                                }
                            }, shape = CircleShape, contentPadding = PaddingValues(0.dp), modifier = Modifier.aspectRatio(1f)) { Text(key, fontSize = 20.sp) }
                        }
                    }
                }
                "Часы" -> Column(Modifier.fillMaxWidth().padding(top = 50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date()), color = if (dark) Color.White else Color.Black, fontSize = 42.sp)
                    Text("Мировые часы • Таймер • Секундомер", color = Color.Gray)
                }
                "Настройки" -> {
                    listOf("Авиарежим", "Wi-Fi", "Bluetooth", "Уведомления", "Обои", "О приложении NASaa IOS").forEach {
                        Row(Modifier.fillMaxWidth().clickable {}.padding(vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(it, color = if (dark) Color.White else Color.Black, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
                        }
                        HorizontalDivider(color = Color.Gray.copy(.2f))
                    }
                }
                "Фото" -> {
                    Text("Ваша галерея NASaa", color = if (dark) Color.White else Color.Black, fontSize = 17.sp)
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(Color(0xFF6886C8), Color(0xFFE3A8C4), Color(0xFF6AAB9C)).forEach { color ->
                            Box(Modifier.weight(1f).height(120.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(color, Color.White.copy(.2f)))))
                        }
                    }
                    Text("Демонстрационные изображения", color = Color.Gray, fontSize = 12.sp)
                }
                else -> {
                    Text(when (name) {
                        "Телефон" -> "Избранное     Недавние     Контакты"
                        "Сообщения" -> "Здесь будут ваши демонстрационные диалоги."
                        "Музыка" -> "Ваша музыкальная библиотека"
                        else -> "Демонстрационное приложение NASaa IOS"
                    }, color = if (dark) Color.White else Color.Black, fontSize = 16.sp)
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(note, { note = it }, label = { Text("Заметка") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

private fun evaluateSimple(source: String): String {
    val match = Regex("""(-?\d+(?:\.\d+)?)([+\-×÷])(-?\d+(?:\.\d+)?)""").matchEntire(source.replace(" ", ""))
        ?: return source
    val a = match.groupValues[1].toDouble()
    val b = match.groupValues[3].toDouble()
    val result = when (match.groupValues[2]) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) return "Ошибка" else a / b
        else -> return "Ошибка"
    }
    return if (result % 1.0 == 0.0) result.toLong().toString() else result.toString()
}
