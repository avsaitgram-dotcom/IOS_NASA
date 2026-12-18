package com.nasaa.ios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.sin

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

// Современный градиентный фон в стиле iOS 18 / liquid glass
private val wallpaper = Brush.verticalGradient(
    listOf(
        Color(0xFF0B1226),
        Color(0xFF1A2A6C),
        Color(0xFF4A3F8C),
        Color(0xFF8B5FBF),
        Color(0xFFD4A5C9)
    )
)

private val glassColor = Color.White.copy(alpha = 0.14f)
private val glassBorder = Color.White.copy(alpha = 0.28f)
private val glassHighlight = Color.White.copy(alpha = 0.45f)

@Composable
fun NasaaApp() {
    var stage by remember { mutableStateOf(Stage.INTRO) }
    var step by remember { mutableIntStateOf(0) }
    var language by remember { mutableStateOf("Русский") }
    var region by remember { mutableStateOf("Казахстан") }
    var wifi by remember { mutableStateOf(true) }
    var privacy by remember { mutableStateOf(false) }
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
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    (fadeIn(tween(450, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(450)))
                        .togetherWith(
                            fadeOut(tween(280)) + scaleOut(targetScale = 1.02f, animationSpec = tween(280))
                        )
                },
                label = "stage"
            ) { current ->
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
                            // Живой фон
                            Box(Modifier.fillMaxSize().background(wallpaper))
                            // Лёгкий виньеточный оверлей
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            listOf(Color.Transparent, Color.Black.copy(0.35f)),
                                            radius = 1200f
                                        )
                                    )
                            )

                            if (locked) {
                                LockScreen(first.ifBlank { "Пользователь" }) { locked = false }
                            } else if (control) {
                                ControlCenter(dark, { dark = it }, { control = false })
                            } else {
                                HomeScreen(
                                    name = first.ifBlank { "Пользователь" },
                                    dark = dark,
                                    onOpen = { appPage = it },
                                    onControl = { control = true },
                                    onLock = { locked = true },
                                    onTheme = { dark = it }
                                )
                            }

                            // Окно приложения с плавным появлением
                            AnimatedVisibility(
                                visible = !locked && !control && appPage != "Домой",
                                enter = fadeIn(tween(280)) +
                                        scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)),
                                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f)
                            ) {
                                AppWindow(appPage, dark, onClose = { appPage = "Домой" })
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────── INTRO ─────────────────────────

@Composable
private fun IntroScreen(onRun: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "intro")
    val glow by infinite.animateFloat(
        0.4f, 1f,
        infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val floatY by infinite.animateFloat(
        0f, -12f,
        infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF050812), Color(0xFF0F1A3A), Color(0xFF1A1040))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Мягкие световые пятна
        Box(
            Modifier
                .size(280.dp)
                .offset(x = (-40).dp, y = (-120).dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFF4A6CF7).copy(0.35f * glow), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .size(220.dp)
                .offset(x = 80.dp, y = 160.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFC084FC).copy(0.3f * glow), Color.Transparent)),
                    CircleShape
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(32.dp)
                .offset(y = floatY.dp)
        ) {
            Text(
                "NASaa",
                color = Color.White,
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            Text(
                "IOS",
                color = Color(0xFFA5B4FC),
                fontSize = 20.sp,
                letterSpacing = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(72.dp))

            var pressed by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                if (pressed) 0.94f else 1f,
                spring(dampingRatio = 0.6f, stiffness = 500f),
                label = "btn"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.White, Color(0xFFE8E8FF))
                        )
                    )
                    .clickable {
                        pressed = true
                        onRun()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Запустить",
                    color = Color(0xFF111A38),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(Modifier.height(28.dp))
            Text(
                "Визуальная симуляция интерфейса",
                color = Color.White.copy(0.45f),
                fontSize = 13.sp
            )
        }
    }
}

// ───────────────────────── BOOT ─────────────────────────

@Composable
private fun AppleBootMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 100f
        val sy = size.height / 100f
        drawContext.transform.scale(sx, sy, pivot = Offset.Zero)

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
        for (i in 1..100) {
            progress = i / 100f
            delay(22)
        }
        delay(400)
        onDone()
    }

    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(
                visible,
                enter = fadeIn(tween(1100)) + scaleIn(initialScale = 0.7f, animationSpec = tween(1100, easing = FastOutSlowInEasing))
            ) {
                AppleBootMark(Modifier.size(96.dp))
            }
            Spacer(Modifier.height(36.dp))
            Text(
                "NASaa IOS",
                color = Color.White,
                fontSize = 18.sp,
                letterSpacing = 4.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(28.dp))
            // Кастомный тонкий прогресс
            Box(
                Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(0.15f))
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.White.copy(0.7f), Color.White)
                            )
                        )
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Загрузка интерфейса…",
                color = Color.White.copy(0.4f),
                fontSize = 12.sp
            )
        }
        Text(
            "ВИЗУАЛЬНАЯ СИМУЛЯЦИЯ",
            color = Color.White.copy(0.2f),
            fontSize = 9.sp,
            letterSpacing = 2.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
        )
    }
}

// ───────────────────────── SETUP ─────────────────────────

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
    val titles = listOf(
        "Здравствуйте", "Язык", "Регион", "Wi-Fi",
        "Конфиденциальность", "Ваш профиль", "Пароль", "Всё готово"
    )
    var privacyError by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(wallpaper)) {
        // Лёгкий стеклянный оверлей
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(0.25f))
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "NASaa IOS  •  НАСТРОЙКА",
                    color = Color.White.copy(0.55f),
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp
                )
                Spacer(Modifier.height(36.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn())
                            .togetherWith(slideOutHorizontally { -it / 3 } + fadeOut())
                    },
                    label = "setup"
                ) { current ->
                    Column {
                        Text(
                            titles[current],
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(18.dp))

                        when (current) {
                            0 -> Text(
                                "Добро пожаловать. Давайте подготовим ваше устройство.",
                                color = Color.White.copy(0.85f),
                                fontSize = 17.sp,
                                lineHeight = 24.sp
                            )
                            1 -> ChoiceList(listOf("Русский", "English", "Қазақша"), language, setLanguage)
                            2 -> ChoiceList(
                                listOf("Казахстан", "Россия", "США", "Германия", "Франция"),
                                region, setRegion
                            )
                            3 -> {
                                Text(
                                    "Подключитесь к сети (демонстрационный режим).",
                                    color = Color.White.copy(0.85f)
                                )
                                Spacer(Modifier.height(18.dp))
                                GlassCard {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { setWifi(!wifi) }
                                            .padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Wifi, null, tint = Color.White)
                                        Text(
                                            "  NASaa Wi-Fi",
                                            color = Color.White,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            wifi, setWifi,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF34C759)
                                            )
                                        )
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                GlassCard {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                setPrivacy(!privacy)
                                                privacyError = false
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = privacy,
                                            onCheckedChange = {
                                                setPrivacy(it)
                                                privacyError = false
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = Color(0xFF34C759),
                                                checkmarkColor = Color.White,
                                                uncheckedColor = Color.White
                                            )
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "Я принимаю политику конфиденциальности",
                                                color = Color.White,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                "Ознакомьтесь с условиями перед продолжением",
                                                color = Color.White.copy(alpha = 0.65f),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                                if (privacyError) {
                                    Text(
                                        "Поставьте галочку, чтобы продолжить.",
                                        color = Color(0xFFFF8A8A),
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                            4 -> {
                                Text(
                                    "Ваши настройки и данные профиля остаются локально в этой демонстрации.",
                                    color = Color.White.copy(0.85f),
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp
                                )
                                Spacer(Modifier.height(16.dp))
                                GlassCard {
                                    Row(
                                        Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.VerifiedUser,
                                            contentDescription = null,
                                            tint = if (privacy) Color(0xFF34C759) else Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            if (privacy) "Политика конфиденциальности принята." else "Вернитесь на шаг Wi-Fi и примите политику конфиденциальности.",
                                            color = Color.White,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                            5 -> {
                                GlassTextField(first, setFirst, "Имя")
                                Spacer(Modifier.height(12.dp))
                                GlassTextField(last, setLast, "Фамилия")
                            }
                            6 -> {
                                Text(
                                    "Создайте локальный пароль NASaa IOS. Это не пароль Apple ID.",
                                    color = Color.White.copy(0.85f),
                                    fontSize = 15.sp
                                )
                                Spacer(Modifier.height(16.dp))
                                GlassTextField(
                                    password, setPassword, "Пароль",
                                    isPassword = true
                                )
                            }
                            7 -> {
                                Text(
                                    "Устройство готово к использованию.",
                                    color = Color.White.copy(0.9f),
                                    fontSize = 18.sp
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    "Имя: ${first.ifBlank { "Пользователь" }}\nРегион: $region\nЯзык: $language",
                                    color = Color.White.copy(0.7f),
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }
            }

            // Кнопки навигации
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { setStep(step - 1) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("Назад")
                    }
                }
                Button(
                    onClick = {
                        if (step == 3 && !privacy) {
                            privacyError = true
                        } else if (step < titles.lastIndex) {
                            privacyError = false
                            setStep(step + 1)
                        } else onFinish()
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF111A38)
                    )
                ) {
                    Text(
                        if (step == titles.lastIndex) "Начать" else "Далее",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceList(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { item ->
            val isSelected = item == selected
            GlassCard(selected = isSelected) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(item) }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        item,
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            Icons.Default.CheckCircle,
                            null,
                            tint = Color(0xFF34C759),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCard(
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) Color.White.copy(0.22f)
                else glassColor
            )
            .border(
                1.dp,
                if (selected) glassHighlight else glassBorder,
                RoundedCornerShape(18.dp)
            )
    ) {
        content()
    }
}

@Composable
private fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color.White.copy(0.7f)) },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color.White.copy(0.6f),
            unfocusedBorderColor = Color.White.copy(0.25f),
            focusedContainerColor = Color.White.copy(0.1f),
            unfocusedContainerColor = Color.White.copy(0.06f),
            cursorColor = Color.White
        )
    )
}

// ───────────────────────── HOME ─────────────────────────

@Composable
private fun HomeScreen(
    name: String,
    dark: Boolean,
    onOpen: (String) -> Unit,
    onControl: () -> Unit,
    onLock: () -> Unit,
    onTheme: (Boolean) -> Unit
) {
    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val timeStr = "%02d:%02d".format(hour, minute)

    val apps = listOf(
        AppItem("Сообщения", Icons.Rounded.Chat, Color(0xFF34C759)),
        AppItem("Телефон", Icons.Rounded.Phone, Color(0xFF30D158)),
        AppItem("Фото", Icons.Rounded.PhotoLibrary, Color(0xFFFF9F0A)),
        AppItem("Камера", Icons.Rounded.CameraAlt, Color(0xFF8E8E93)),
        AppItem("Музыка", Icons.Rounded.MusicNote, Color(0xFFFF2D55)),
        AppItem("Настройки", Icons.Rounded.Settings, Color(0xFF8E8E93)),
        AppItem("Калькулятор", Icons.Rounded.Calculate, Color(0xFFFF9500)),
        AppItem("Часы", Icons.Rounded.AccessTime, Color(0xFF64D2FF)),
        AppItem("Заметки", Icons.Rounded.Notes, Color(0xFFFFCC00)),
        AppItem("Карты", Icons.Rounded.Map, Color(0xFF64D2FF)),
        AppItem("Погода", Icons.Rounded.Cloud, Color(0xFF5AC8FA)),
        AppItem("Файлы", Icons.Rounded.Folder, Color(0xFF0A84FF))
    )

    Column(Modifier.fillMaxSize()) {
        // Status bar + время
        Spacer(Modifier.height(48.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                timeStr,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Icon(Icons.Default.Wifi, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Icon(Icons.Default.BatteryFull, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(28.dp))

        // Приветствие
        Text(
            "Привет, $name",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 28.dp)
        )
        Text(
            "Что хотите открыть?",
            color = Color.White.copy(0.55f),
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 4.dp)
        )

        Spacer(Modifier.height(24.dp))

        // Сетка приложений
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(apps) { app ->
                AppIcon(app) { onOpen(app.name) }
            }
        }

        // Dock
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Color.White.copy(0.16f))
                .border(1.dp, Color.White.copy(0.22f), RoundedCornerShape(32.dp))
                .padding(vertical = 14.dp, horizontal = 18.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DockIcon(Icons.Rounded.Phone, Color(0xFF30D158)) { onOpen("Телефон") }
                DockIcon(Icons.Rounded.Chat, Color(0xFF34C759)) { onOpen("Сообщения") }
                DockIcon(Icons.Rounded.PhotoLibrary, Color(0xFFFF9F0A)) { onOpen("Фото") }
                DockIcon(Icons.Rounded.Settings, Color(0xFF8E8E93)) { onOpen("Настройки") }
            }
        }

        // Нижняя панель жестов
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            // Home indicator
            Box(
                Modifier
                    .width(130.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(0.45f))
                    .clickable { onControl() }
            )
        }
    }
}

private data class AppItem(val name: String, val icon: ImageVector, val color: Color)

@Composable
private fun AppIcon(app: AppItem, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (pressed) 0.88f else 1f,
        spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "iconScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() }
                )
            }
    ) {
        Box(
            Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(app.color.copy(0.95f), app.color.copy(0.7f))
                    )
                )
                .border(0.5.dp, Color.White.copy(0.25f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                app.icon,
                contentDescription = app.name,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.name,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DockIcon(icon: ImageVector, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.linearGradient(listOf(color.copy(0.95f), color.copy(0.7f)))
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

// ───────────────────────── LOCK SCREEN ─────────────────────────

@Composable
private fun LockScreen(name: String, onUnlock: () -> Unit) {
    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val timeStr = "%02d:%02d".format(hour, minute)
    val dayNames = listOf("воскресенье", "понедельник", "вторник", "среда", "четверг", "пятница", "суббота")
    val monthNames = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )
    val day = dayNames[calendar.get(Calendar.DAY_OF_WEEK) - 1]
    val dateStr = "${calendar.get(Calendar.DAY_OF_MONTH)} ${monthNames[calendar.get(Calendar.MONTH)]}"

    Box(
        Modifier
            .fillMaxSize()
            .background(wallpaper)
            .clickable { onUnlock() }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(0.35f))
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                timeStr,
                color = Color.White,
                fontSize = 78.sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = (-1).sp
            )
            Text(
                "$day, $dateStr",
                color = Color.White.copy(0.8f),
                fontSize = 18.sp
            )

            Spacer(Modifier.weight(1f))

            // Уведомление-заглушка
            GlassCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A84FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Notifications, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("NASaa IOS", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Нажмите, чтобы разблокировать", color = Color.White.copy(0.7f), fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(48.dp))

            Text(
                "Нажмите, чтобы открыть",
                color = Color.White.copy(0.5f),
                fontSize = 14.sp
            )
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .width(130.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(0.45f))
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

// ───────────────────────── CONTROL CENTER ─────────────────────────

@Composable
private fun ControlCenter(dark: Boolean, onTheme: (Boolean) -> Unit, onClose: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.45f))
            .clickable { onClose() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 60.dp, start = 20.dp, end = 20.dp)
                .clickable(enabled = false) {}
        ) {
            // Верхний ряд
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Connectivity
                GlassPanel(Modifier.weight(1f).height(150.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircleToggle(Icons.Default.Wifi, true, Color(0xFF0A84FF))
                            CircleToggle(Icons.Default.Bluetooth, true, Color(0xFF0A84FF))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircleToggle(Icons.Default.AirplanemodeActive, false, Color(0xFFFF9500))
                            CircleToggle(Icons.Default.CellTower, true, Color(0xFF30D158))
                        }
                    }
                }
                // Music
                GlassPanel(Modifier.weight(1f).height(150.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Сейчас играет", color = Color.White.copy(0.6f), fontSize = 12.sp)
                        Text("NASaa Radio", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Icon(Icons.Default.SkipPrevious, null, tint = Color.White)
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
                            Icon(Icons.Default.SkipNext, null, tint = Color.White)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Яркость и громкость
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel(Modifier.weight(1f).height(140.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.WbSunny, null, tint = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier
                                .width(8.dp)
                                .height(80.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(0.2f))
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.65f)
                                    .align(Alignment.BottomCenter)
                                    .background(Color.White, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
                GlassPanel(Modifier.weight(1f).height(140.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.VolumeUp, null, tint = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier
                                .width(8.dp)
                                .height(80.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(0.2f))
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.45f)
                                    .align(Alignment.BottomCenter)
                                    .background(Color.White, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
                // Тема
                GlassPanel(Modifier.weight(1f).height(140.dp)) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .clickable { onTheme(!dark) }
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (dark) Icons.Default.DarkMode else Icons.Default.LightMode,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (dark) "Тёмная" else "Светлая",
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Быстрые действия
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    Icons.Default.FlashlightOn to "Фонарик",
                    Icons.Default.Timer to "Таймер",
                    Icons.Default.Calculate to "Калькулятор",
                    Icons.Default.CameraAlt to "Камера"
                ).forEach { (icon, label) ->
                    GlassPanel(Modifier.weight(1f).height(70.dp)) {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                            Text(label, color = Color.White.copy(0.7f), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(0.14f))
            .border(1.dp, Color.White.copy(0.22f), RoundedCornerShape(22.dp))
    ) {
        content()
    }
}

@Composable
private fun CircleToggle(icon: ImageVector, active: Boolean, activeColor: Color) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(0.2f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

// ───────────────────────── APP WINDOW ─────────────────────────

@Composable
private fun AppWindow(name: String, dark: Boolean, onClose: () -> Unit) {
    val bg = if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val textColor = if (dark) Color.White else Color.Black
    var note by remember { mutableStateOf("") }
    var calc by remember { mutableStateOf("0") }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.3f))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 40.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(bg)
        ) {
            // Header
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    name,
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (dark) Color.White.copy(0.12f) else Color.Black.copy(0.08f))
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, null, tint = textColor, modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider(color = if (dark) Color.White.copy(0.08f) else Color.Black.copy(0.08f))

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                when (name) {
                    "Настройки" -> {
                        listOf(
                            "Авиарежим", "Wi-Fi", "Bluetooth", "Уведомления",
                            "Звуки", "Обои", "Экран «Домой»", "О приложении NASaa IOS"
                        ).forEach {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {}
                                    .padding(vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(it, color = textColor, modifier = Modifier.weight(1f), fontSize = 16.sp)
                                Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
                            }
                            HorizontalDivider(color = if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.06f))
                        }
                    }
                    "Фото" -> {
                        Text("Ваша галерея NASaa", color = textColor, fontSize = 17.sp)
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(Color(0xFF6886C8), Color(0xFFE3A8C4), Color(0xFF6AAB9C)).forEach { color ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(listOf(color, color.copy(0.5f)))
                                        )
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Демонстрационные изображения", color = Color.Gray, fontSize = 12.sp)
                    }
                    "Калькулятор" -> {
                        Text(
                            calc,
                            color = textColor,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            textAlign = TextAlign.End
                        )
                        val buttons = listOf(
                            listOf("C", "±", "%", "÷"),
                            listOf("7", "8", "9", "×"),
                            listOf("4", "5", "6", "-"),
                            listOf("1", "2", "3", "+"),
                            listOf("0", ".", "=")
                        )
                        buttons.forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { key ->
                                    val isOp = key in listOf("÷", "×", "-", "+", "=")
                                    val weight = if (key == "0") 2f else 1f
                                    Box(
                                        Modifier
                                            .weight(weight)
                                            .aspectRatio(if (key == "0") 2.15f else 1f)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isOp -> Color(0xFFFF9F0A)
                                                    key in listOf("C", "±", "%") -> if (dark) Color(0xFF636366) else Color(0xFFD4D4D8)
                                                    else -> if (dark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA)
                                                }
                                            )
                                            .clickable {
                                                calc = when (key) {
                                                    "C" -> "0"
                                                    "=" -> evaluateSimple(calc)
                                                    else -> {
                                                        if (calc == "0" && key !in listOf(".", "÷", "×", "-", "+")) key
                                                        else calc + key
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            key,
                                            color = if (isOp || (key in listOf("C", "±", "%") && dark)) Color.White else textColor,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    "Часы" -> {
                        val cal = Calendar.getInstance()
                        Text(
                            "%02d:%02d:%02d".format(
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                cal.get(Calendar.SECOND)
                            ),
                            color = textColor,
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Thin,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(24.dp))
                        Text("Мировые часы", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(12.dp))
                        listOf("Алматы" to "+5", "Москва" to "+3", "Нью-Йорк" to "-5").forEach { (city, offset) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(city, color = textColor)
                                Text("UTC$offset", color = Color.Gray)
                            }
                        }
                    }
                    else -> {
                        Text(
                            when (name) {
                                "Телефон" -> "Избранное     Недавние     Контакты"
                                "Сообщения" -> "Здесь будут ваши демонстрационные диалоги."
                                "Музыка" -> "Ваша музыкальная библиотека"
                                "Заметки" -> "Быстрые заметки"
                                else -> "Демонстрационное приложение NASaa IOS"
                            },
                            color = textColor,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            note,
                            { note = it },
                            label = { Text("Заметка") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun evaluateSimple(source: String): String {
    val match = Regex("""(-?\d+(?:\.\d+)?)([+\-×÷])(-?\d+(?:\.\d+)?)""")
        .matchEntire(source.replace(" ", ""))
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
    return if (result % 1.0 == 0.0) result.toLong().toString() else "%.4f".format(result).trimEnd('0').trimEnd('.')
}
