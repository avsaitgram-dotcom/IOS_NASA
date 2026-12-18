package com.nasaa.ios

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.BLACK
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        setContent { NasaaApp() }
    }
}

// ───────────────────────── DATA & STORAGE ─────────────────────────

data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val password: String = "",
    val nasaId: String = "",
    val language: String = "Русский",
    val region: String = "Казахстан",
    val appearance: String = "Авто",
    val avatarHue: Float = 220f,
    val setupCompleted: Boolean = false,
    val recoveryCode: String = ""
)

class UserStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("nasaa_ios_user", Context.MODE_PRIVATE)

    fun load(): UserProfile = UserProfile(
        firstName = prefs.getString("firstName", "") ?: "",
        lastName = prefs.getString("lastName", "") ?: "",
        password = prefs.getString("password", "") ?: "",
        nasaId = prefs.getString("nasaId", "") ?: "",
        language = prefs.getString("language", "Русский") ?: "Русский",
        region = prefs.getString("region", "Казахстан") ?: "Казахстан",
        appearance = prefs.getString("appearance", "Авто") ?: "Авто",
        avatarHue = prefs.getFloat("avatarHue", 220f),
        setupCompleted = prefs.getBoolean("setupCompleted", false),
        recoveryCode = prefs.getString("recoveryCode", "") ?: ""
    )

    fun save(p: UserProfile) {
        prefs.edit()
            .putString("firstName", p.firstName)
            .putString("lastName", p.lastName)
            .putString("password", p.password)
            .putString("nasaId", p.nasaId)
            .putString("language", p.language)
            .putString("region", p.region)
            .putString("appearance", p.appearance)
            .putFloat("avatarHue", p.avatarHue)
            .putBoolean("setupCompleted", p.setupCompleted)
            .putString("recoveryCode", p.recoveryCode)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean("loggedIn", false)
    fun setLoggedIn(v: Boolean) = prefs.edit().putBoolean("loggedIn", v).apply()
}

// ───────────────────────── THEME / COLORS ─────────────────────────

private val wallpaper = Brush.verticalGradient(
    listOf(
        Color(0xFF0A0E1A),
        Color(0xFF152238),
        Color(0xFF2A1F4E),
        Color(0xFF4A3570),
        Color(0xFF7B5EA7),
        Color(0xFFC48B9F)
    )
)

private val glassBg = Color.White.copy(0.13f)
private val glassBorder = Color.White.copy(0.25f)
private val glassStrong = Color.White.copy(0.20f)

private enum class Stage { INTRO, BOOT, SETUP, LOGIN, HOME }

// ───────────────────────── ROOT ─────────────────────────

@Composable
fun NasaaApp() {
    val context = LocalContext.current
    val store = remember { UserStore(context) }
    var profile by remember { mutableStateOf(store.load()) }
    var loggedIn by remember { mutableStateOf(store.isLoggedIn() && profile.setupCompleted) }

    var stage by remember {
        mutableStateOf(
            when {
                loggedIn -> Stage.HOME
                profile.setupCompleted -> Stage.LOGIN
                else -> Stage.INTRO
            }
        )
    }

    var setupStep by remember { mutableIntStateOf(0) }
    var dark by remember { mutableStateOf(true) }
    var appPage by remember { mutableStateOf("Домой") }
    var control by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(false) }
    var spotlight by remember { mutableStateOf(false) }
    var powerMenu by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<String?>(null) }

    // Temporary setup fields
    var tmpLanguage by remember { mutableStateOf(profile.language) }
    var tmpRegion by remember { mutableStateOf(profile.region) }
    var tmpAppearance by remember { mutableStateOf(profile.appearance) }
    var tmpWifi by remember { mutableStateOf(true) }
    var tmpPrivacy by remember { mutableStateOf(false) }
    var tmpFaceId by remember { mutableStateOf(false) }
    var tmpFirst by remember { mutableStateOf(profile.firstName) }
    var tmpLast by remember { mutableStateOf(profile.lastName) }
    var tmpPassword by remember { mutableStateOf("") }
    var tmpPassword2 by remember { mutableStateOf("") }
    var tmpAvatarHue by remember { mutableFloatStateOf(profile.avatarHue) }
    var setupError by remember { mutableStateOf<String?>(null) }

    // Login fields
    var loginId by remember { mutableStateOf(profile.nasaId) }
    var loginPass by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf<String?>(null) }
    var showRecovery by remember { mutableStateOf(false) }
    var recoveryInput by remember { mutableStateOf("") }

    fun persist(p: UserProfile) {
        profile = p
        store.save(p)
    }

    BackHandler(enabled = true) {
        when {
            powerMenu -> powerMenu = false
            spotlight -> spotlight = false
            notifications -> notifications = false
            control -> control = false
            openFolder != null -> openFolder = null
            editMode -> editMode = false
            locked -> { /* stay locked */ }
            appPage != "Домой" -> appPage = "Домой"
            stage == Stage.HOME && !locked -> locked = true
            stage == Stage.SETUP && setupStep > 0 -> {
                setupStep--
                setupError = null
            }
            stage == Stage.LOGIN -> { /* stay */ }
            stage == Stage.HOME -> { /* lock already handled */ }
            else -> { /* intro */ }
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    (fadeIn(tween(400)) + scaleIn(initialScale = 0.97f, animationSpec = tween(400)))
                        .togetherWith(fadeOut(tween(250)) + scaleOut(targetScale = 1.02f))
                },
                label = "stage"
            ) { current ->
                when (current) {
                    Stage.INTRO -> IntroScreen { stage = Stage.BOOT }
                    Stage.BOOT -> BootScreen {
                        stage = if (profile.setupCompleted) Stage.LOGIN else Stage.SETUP
                        setupStep = 0
                    }
                    Stage.SETUP -> SetupWizard(
                        step = setupStep,
                        language = tmpLanguage, onLanguage = { tmpLanguage = it },
                        region = tmpRegion, onRegion = { tmpRegion = it },
                        appearance = tmpAppearance, onAppearance = { tmpAppearance = it },
                        wifi = tmpWifi, onWifi = { tmpWifi = it },
                        privacy = tmpPrivacy, onPrivacy = { tmpPrivacy = it },
                        faceId = tmpFaceId, onFaceId = { tmpFaceId = it },
                        first = tmpFirst, onFirst = { tmpFirst = it },
                        last = tmpLast, onLast = { tmpLast = it },
                        password = tmpPassword, onPassword = { tmpPassword = it },
                        password2 = tmpPassword2, onPassword2 = { tmpPassword2 = it },
                        avatarHue = tmpAvatarHue, onAvatarHue = { tmpAvatarHue = it },
                        error = setupError,
                        onBack = {
                            if (setupStep > 0) {
                                setupStep--
                                setupError = null
                            }
                        },
                        onNext = {
                            setupError = null
                            when (setupStep) {
                                4 -> if (!tmpPrivacy) {
                                    setupError = "Необходимо принять условия конфиденциальности"
                                    return@SetupWizard
                                }
                                8 -> {
                                    if (tmpFirst.isBlank() || tmpLast.isBlank()) {
                                        setupError = "Введите имя и фамилию"
                                        return@SetupWizard
                                    }
                                }
                                9 -> {
                                    if (tmpPassword.length < 4) {
                                        setupError = "Пароль должен быть не короче 4 символов"
                                        return@SetupWizard
                                    }
                                }
                                10 -> {
                                    if (tmpPassword2 != tmpPassword) {
                                        setupError = "Пароли не совпадают"
                                        return@SetupWizard
                                    }
                                }
                            }
                            if (setupStep < 14) {
                                setupStep++
                            } else {
                                // Finish setup — save user
                                val id = "nasaa." + tmpFirst.lowercase().filter { it.isLetterOrDigit() }.take(8).ifBlank { "user" } +
                                        (1000..9999).random()
                                val recovery = UUID.randomUUID().toString().take(8).uppercase()
                                val newProfile = UserProfile(
                                    firstName = tmpFirst.trim(),
                                    lastName = tmpLast.trim(),
                                    password = tmpPassword,
                                    nasaId = id,
                                    language = tmpLanguage,
                                    region = tmpRegion,
                                    appearance = tmpAppearance,
                                    avatarHue = tmpAvatarHue,
                                    setupCompleted = true,
                                    recoveryCode = recovery
                                )
                                persist(newProfile)
                                store.setLoggedIn(true)
                                loggedIn = true
                                stage = Stage.HOME
                            }
                        }
                    )
                    Stage.LOGIN -> {
                        if (showRecovery) {
                            RecoveryScreen(
                                recoveryInput = recoveryInput,
                                onInput = { recoveryInput = it },
                                error = loginError,
                                onBack = { showRecovery = false; loginError = null },
                                onSubmit = {
                                    if (recoveryInput.trim().uppercase() == profile.recoveryCode) {
                                        // Allow password reset
                                        loginError = null
                                        showRecovery = false
                                        // Jump to password change via simplified flow
                                        tmpPassword = ""
                                        tmpPassword2 = ""
                                        setupStep = 9
                                        stage = Stage.SETUP
                                    } else {
                                        loginError = "Неверный код восстановления"
                                    }
                                }
                            )
                        } else {
                            LoginScreen(
                                nasaId = loginId,
                                onNasaId = { loginId = it },
                                password = loginPass,
                                onPassword = { loginPass = it },
                                error = loginError,
                                displayName = profile.firstName.ifBlank { "Пользователь" },
                                avatarHue = profile.avatarHue,
                                onLogin = {
                                    when {
                                        loginId.trim() != profile.nasaId && loginId.trim() != profile.firstName -> {
                                            loginError = "Неверный NASaa ID или имя"
                                        }
                                        loginPass != profile.password -> {
                                            loginError = "Неверный пароль"
                                        }
                                        else -> {
                                            store.setLoggedIn(true)
                                            loggedIn = true
                                            loginError = null
                                            stage = Stage.HOME
                                        }
                                    }
                                },
                                onForgot = { showRecovery = true; loginError = null },
                                onNewSetup = {
                                    store.clear()
                                    profile = UserStore(context).load()
                                    loggedIn = false
                                    setupStep = 0
                                    tmpFirst = ""; tmpLast = ""; tmpPassword = ""; tmpPassword2 = ""
                                    stage = Stage.SETUP
                                }
                            )
                        }
                    }
                    Stage.HOME -> {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().background(wallpaper))
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.radialGradient(
                                        listOf(Color.Transparent, Color.Black.copy(0.4f)),
                                        radius = 1400f
                                    )
                                )
                            )

                            when {
                                locked -> LockScreen(
                                    profile = profile,
                                    onUnlock = { locked = false }
                                )
                                powerMenu -> PowerMenu(
                                    onCancel = { powerMenu = false },
                                    onLock = { powerMenu = false; locked = true },
                                    onRestart = {
                                        powerMenu = false
                                        stage = Stage.BOOT
                                    },
                                    onShutdown = {
                                        powerMenu = false
                                        stage = Stage.INTRO
                                    }
                                )
                                else -> {
                                    HomeScreen(
                                        profile = profile,
                                        dark = dark,
                                        editMode = editMode,
                                        openFolder = openFolder,
                                        onOpenApp = { appPage = it },
                                        onControl = { control = true },
                                        onNotifications = { notifications = true },
                                        onSpotlight = { spotlight = true },
                                        onLock = { locked = true },
                                        onPower = { powerMenu = true },
                                        onEditMode = { editMode = it },
                                        onOpenFolder = { openFolder = it },
                                        onCloseFolder = { openFolder = null }
                                    )
                                }
                            }

                            // Control Center
                            AnimatedVisibility(
                                visible = control && !locked,
                                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                            ) {
                                ControlCenter(
                                    dark = dark,
                                    onTheme = { dark = it },
                                    onClose = { control = false }
                                )
                            }

                            // Notifications
                            AnimatedVisibility(
                                visible = notifications && !locked,
                                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                            ) {
                                NotificationCenter(onClose = { notifications = false })
                            }

                            // Spotlight
                            AnimatedVisibility(
                                visible = spotlight && !locked,
                                enter = fadeIn() + scaleIn(initialScale = 0.95f),
                                exit = fadeOut() + scaleOut(targetScale = 0.95f)
                            ) {
                                SpotlightSearch(
                                    onClose = { spotlight = false },
                                    onOpen = { appPage = it; spotlight = false }
                                )
                            }

                            // App window
                            AnimatedVisibility(
                                visible = !locked && appPage != "Домой" && !control && !notifications && !spotlight && !powerMenu,
                                enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.90f, animationSpec = spring(0.75f, 400f)),
                                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f)
                            ) {
                                AppWindow(
                                    name = appPage,
                                    dark = dark,
                                    profile = profile,
                                    onClose = { appPage = "Домой" },
                                    onProfileUpdate = { persist(it) },
                                    onLogout = {
                                        store.setLoggedIn(false)
                                        loggedIn = false
                                        appPage = "Домой"
                                        stage = Stage.LOGIN
                                    },
                                    onTheme = { dark = it }
                                )
                            }

                            // Dynamic Island
                            if (!locked && stage == Stage.HOME) {
                                DynamicIsland(appPage = appPage)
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
        0.35f, 1f,
        infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val floatY by infinite.animateFloat(
        0f, -14f,
        infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF04060F), Color(0xFF0C152E), Color(0xFF1A1035)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(300.dp).offset((-50).dp, (-140).dp)
            .background(Brush.radialGradient(listOf(Color(0xFF4A6CF7).copy(0.32f * glow), Color.Transparent)), CircleShape))
        Box(Modifier.size(240.dp).offset(90.dp, 180.dp)
            .background(Brush.radialGradient(listOf(Color(0xFFC084FC).copy(0.28f * glow), Color.Transparent)), CircleShape))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp).offset(y = floatY.dp)
        ) {
            Text("NASaa", color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("IOS", color = Color(0xFFA5B4FC), fontSize = 20.sp, letterSpacing = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(80.dp))

            var pressed by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(0.55f, 500f), label = "btn")

            Box(
                Modifier.fillMaxWidth().height(62.dp).scale(scale)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(Color.White, Color(0xFFE8E8FF))))
                    .clickable { pressed = true; onRun() },
                contentAlignment = Alignment.Center
            ) {
                Text("Запустить", color = Color(0xFF111A38), fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(24.dp))
            Text("Визуальная симуляция интерфейса iPhone", color = Color.White.copy(0.42f), fontSize = 13.sp)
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
        for (i in 1..100) { progress = i / 100f; delay(20) }
        delay(380)
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(visible, enter = fadeIn(tween(1000)) + scaleIn(initialScale = 0.7f, animationSpec = tween(1000))) {
                AppleBootMark(Modifier.size(96.dp))
            }
            Spacer(Modifier.height(36.dp))
            Text("NASaa IOS", color = Color.White, fontSize = 18.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(28.dp))
            Box(Modifier.width(120.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(0.15f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress)
                    .background(Brush.horizontalGradient(listOf(Color.White.copy(0.7f), Color.White))))
            }
            Spacer(Modifier.height(14.dp))
            Text("Загрузка интерфейса…", color = Color.White.copy(0.4f), fontSize = 12.sp)
        }
        Text("ВИЗУАЛЬНАЯ СИМУЛЯЦИЯ", color = Color.White.copy(0.18f), fontSize = 9.sp,
            letterSpacing = 2.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp))
    }
}

// ───────────────────────── SETUP WIZARD ─────────────────────────

@Composable
private fun SetupWizard(
    step: Int,
    language: String, onLanguage: (String) -> Unit,
    region: String, onRegion: (String) -> Unit,
    appearance: String, onAppearance: (String) -> Unit,
    wifi: Boolean, onWifi: (Boolean) -> Unit,
    privacy: Boolean, onPrivacy: (Boolean) -> Unit,
    faceId: Boolean, onFaceId: (Boolean) -> Unit,
    first: String, onFirst: (String) -> Unit,
    last: String, onLast: (String) -> Unit,
    password: String, onPassword: (String) -> Unit,
    password2: String, onPassword2: (String) -> Unit,
    avatarHue: Float, onAvatarHue: (Float) -> Unit,
    error: String?,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val titles = listOf(
        "Hello", "Язык", "Страна или регион", "Внешний вид",
        "Выберите сеть Wi-Fi", "Конфиденциальность", "Face ID",
        "NASaa ID", "Регистрация", "Имя", "Пароль",
        "Подтвердите пароль", "Аватар", "Дополнительно", "Готово"
    )
    val progress = (step + 1) / titles.size.toFloat()

    Box(Modifier.fillMaxSize().background(wallpaper)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(0.28f)))

        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 36.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Progress
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(0.15f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress)
                        .background(Color.White, RoundedCornerShape(2.dp)))
                }
                Spacer(Modifier.height(28.dp))

                AnimatedContent(step, transitionSpec = {
                    (slideInHorizontally { it / 4 } + fadeIn()).togetherWith(slideOutHorizontally { -it / 4 } + fadeOut())
                }, label = "setupStep") { s ->
                    Column {
                        if (s == 0) {
                            Text("Hello", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                            Text("Здравствуйте", color = Color.White.copy(0.7f), fontSize = 28.sp)
                            Spacer(Modifier.height(16.dp))
                            Text("Настроим ваш NASaa IOS", color = Color.White.copy(0.8f), fontSize = 17.sp)
                        } else {
                            Text(titles[s], color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(16.dp))
                        }

                        when (s) {
                            1 -> ChoiceList(listOf("Русский", "English", "Қазақша", "Deutsch", "Français"), language, onLanguage)
                            2 -> ChoiceList(listOf("Казахстан", "Россия", "США", "Германия", "Франция", "Турция", "Китай"), region, onRegion)
                            3 -> ChoiceList(listOf("Светлый", "Тёмный", "Авто"), appearance, onAppearance)
                            4 -> {
                                Text("Выберите сеть Wi-Fi", color = Color.White.copy(0.8f), fontSize = 15.sp)
                                Spacer(Modifier.height(14.dp))
                                listOf("NASaa Home 5G", "Office_WiFi", "Guest Network", "iPhone_Hotspot").forEachIndexed { i, net ->
                                    GlassCard(selected = wifi && i == 0) {
                                        Row(Modifier.fillMaxWidth().clickable { onWifi(true) }.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Wifi, null, tint = Color.White)
                                            Text("  $net", color = Color.White, modifier = Modifier.weight(1f))
                                            if (i == 0 && wifi) Icon(Icons.Default.Lock, null, tint = Color.White.copy(0.6f), modifier = Modifier.size(18.dp))
                                            if (i == 0 && wifi) Icon(Icons.Default.Check, null, tint = Color(0xFF34C759), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                            5 -> {
                                Text("Ваши данные остаются на устройстве. NASaa IOS не передаёт личную информацию на внешние серверы.",
                                    color = Color.White.copy(0.85f), fontSize = 15.sp, lineHeight = 22.sp)
                                Spacer(Modifier.height(16.dp))
                                GlassCard {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(privacy, onPrivacy, colors = CheckboxDefaults.colors(checkedColor = Color.White, checkmarkColor = Color(0xFF1A2A6C)))
                                        Text("Принимаю условия и политику конфиденциальности", color = Color.White, fontSize = 14.sp)
                                    }
                                }
                            }
                            6 -> {
                                Text("Face ID позволяет быстро и безопасно разблокировать устройство.", color = Color.White.copy(0.85f), fontSize = 15.sp)
                                Spacer(Modifier.height(24.dp))
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(120.dp).clip(CircleShape)
                                        .background(if (faceId) Color(0xFF34C759).copy(0.3f) else Color.White.copy(0.1f))
                                        .border(2.dp, if (faceId) Color(0xFF34C759) else Color.White.copy(0.3f), CircleShape)
                                        .clickable { onFaceId(!faceId) },
                                        contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Face, null, tint = Color.White, modifier = Modifier.size(56.dp))
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(if (faceId) "Face ID настроен" else "Нажмите, чтобы настроить", color = Color.White.copy(0.7f),
                                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                            7 -> {
                                Text("NASaa ID — ваш аккаунт в экосистеме NASaa IOS. Он хранится только локально.",
                                    color = Color.White.copy(0.85f), fontSize = 15.sp, lineHeight = 22.sp)
                                Spacer(Modifier.height(12.dp))
                                Text("На следующем шаге вы создадите профиль.", color = Color.White.copy(0.6f), fontSize = 14.sp)
                            }
                            8 -> {
                                Text("Создайте профиль пользователя", color = Color.White.copy(0.8f), fontSize = 15.sp)
                                Spacer(Modifier.height(16.dp))
                                GlassTextField(first, onFirst, "Имя")
                                Spacer(Modifier.height(10.dp))
                                GlassTextField(last, onLast, "Фамилия")
                            }
                            9 -> {
                                Text("Пароль для входа в NASaa IOS (минимум 4 символа)", color = Color.White.copy(0.8f), fontSize = 15.sp)
                                Spacer(Modifier.height(14.dp))
                                GlassTextField(password, onPassword, "Пароль", isPassword = true)
                            }
                            10 -> {
                                Text("Повторите пароль", color = Color.White.copy(0.8f), fontSize = 15.sp)
                                Spacer(Modifier.height(14.dp))
                                GlassTextField(password2, onPassword2, "Подтверждение пароля", isPassword = true)
                            }
                            11 -> {
                                Text("Выберите цвет аватара", color = Color.White.copy(0.8f), fontSize = 15.sp)
                                Spacer(Modifier.height(20.dp))
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(90.dp).clip(CircleShape)
                                        .background(Color.hsv(avatarHue, 0.55f, 0.85f)),
                                        contentAlignment = Alignment.Center) {
                                        Text(
                                            (first.take(1) + last.take(1)).uppercase().ifBlank { "N" },
                                            color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(Modifier.height(20.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    listOf(0f, 30f, 120f, 200f, 260f, 320f).forEach { h ->
                                        Box(Modifier.size(36.dp).clip(CircleShape)
                                            .background(Color.hsv(h, 0.55f, 0.85f))
                                            .border(if (abs(avatarHue - h) < 15) 3.dp else 0.dp, Color.White, CircleShape)
                                            .clickable { onAvatarHue(h) })
                                    }
                                }
                            }
                            12 -> {
                                Text("Дополнительные параметры можно изменить позже в Настройках.",
                                    color = Color.White.copy(0.85f), fontSize = 15.sp)
                                Spacer(Modifier.height(16.dp))
                                GlassCard {
                                    Column(Modifier.padding(16.dp)) {
                                        Text("Язык: $language", color = Color.White)
                                        Text("Регион: $region", color = Color.White.copy(0.8f))
                                        Text("Внешний вид: $appearance", color = Color.White.copy(0.8f))
                                        Text("Face ID: ${if (faceId) "Вкл" else "Выкл"}", color = Color.White.copy(0.8f))
                                    }
                                }
                            }
                            13 -> {
                                Text("Всё готово!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                Text("Добро пожаловать в NASaa IOS, ${first.ifBlank { "пользователь" }}.",
                                    color = Color.White.copy(0.85f), fontSize = 17.sp)
                                Spacer(Modifier.height(20.dp))
                                GlassCard {
                                    Column(Modifier.padding(16.dp)) {
                                        Text("Имя: $first $last", color = Color.White)
                                        Text("После завершения будет создан NASaa ID", color = Color.White.copy(0.7f), fontSize = 13.sp)
                                    }
                                }
                            }
                            14 -> {
                                Text("Настройка завершена", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                Text("Нажмите «Начать», чтобы перейти на домашний экран.",
                                    color = Color.White.copy(0.8f), fontSize = 16.sp)
                            }
                        }

                        if (error != null) {
                            Spacer(Modifier.height(12.dp))
                            Text(error, color = Color(0xFFFF6B6B), fontSize = 14.sp)
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("Назад") }
                }
                Button(
                    onClick = onNext,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF111A38))
                ) {
                    Text(if (step >= 14) "Начать" else "Далее", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ───────────────────────── LOGIN ─────────────────────────

@Composable
private fun LoginScreen(
    nasaId: String, onNasaId: (String) -> Unit,
    password: String, onPassword: (String) -> Unit,
    error: String?,
    displayName: String,
    avatarHue: Float,
    onLogin: () -> Unit,
    onForgot: () -> Unit,
    onNewSetup: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(wallpaper)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(0.35f)))
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(88.dp).clip(CircleShape).background(Color.hsv(avatarHue, 0.55f, 0.85f)),
                contentAlignment = Alignment.Center) {
                Text(displayName.take(1).uppercase(), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
            Text(displayName, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text("Вход в NASaa IOS", color = Color.White.copy(0.6f), fontSize = 14.sp)
            Spacer(Modifier.height(32.dp))

            GlassTextField(nasaId, onNasaId, "NASaa ID или имя")
            Spacer(Modifier.height(12.dp))
            GlassTextField(password, onPassword, "Пароль", isPassword = true)

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error, color = Color(0xFFFF6B6B), fontSize = 13.sp)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onLogin,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF111A38))
            ) { Text("Войти", fontWeight = FontWeight.Bold) }

            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onForgot) {
                Text("Забыли пароль?", color = Color.White.copy(0.7f))
            }
            TextButton(onClick = onNewSetup) {
                Text("Настроить заново", color = Color.White.copy(0.45f), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun RecoveryScreen(
    recoveryInput: String, onInput: (String) -> Unit,
    error: String?,
    onBack: () -> Unit,
    onSubmit: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(wallpaper)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(0.35f)))
        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
            Text("Восстановление доступа", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text("Введите код восстановления, который был создан при регистрации (8 символов).",
                color = Color.White.copy(0.75f), fontSize = 15.sp)
            Spacer(Modifier.height(20.dp))
            GlassTextField(recoveryInput, onInput, "Код восстановления")
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error, color = Color(0xFFFF6B6B), fontSize = 13.sp)
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = onSubmit, modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF111A38))) {
                Text("Продолжить", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onBack) { Text("Назад", color = Color.White.copy(0.7f)) }
        }
    }
}

// ───────────────────────── SHARED UI ─────────────────────────

@Composable
private fun ChoiceList(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            val isSelected = item == selected
            GlassCard(selected = isSelected) {
                Row(Modifier.fillMaxWidth().clickable { onSelect(item) }.padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(item, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    if (isSelected) Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF34C759), modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun GlassCard(selected: Boolean = false, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(if (selected) Color.White.copy(0.22f) else glassBg)
        .border(1.dp, if (selected) Color.White.copy(0.45f) else glassBorder, RoundedCornerShape(16.dp))) {
        content()
    }
}

@Composable
private fun GlassTextField(value: String, onValueChange: (String) -> Unit, label: String, isPassword: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label, color = Color.White.copy(0.65f)) },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedBorderColor = Color.White.copy(0.55f), unfocusedBorderColor = Color.White.copy(0.22f),
            focusedContainerColor = Color.White.copy(0.1f), unfocusedContainerColor = Color.White.copy(0.06f),
            cursorColor = Color.White
        )
    )
}

// ───────────────────────── HOME SCREEN ─────────────────────────

private data class AppItem(val name: String, val icon: ImageVector, val color: Color, val folder: String? = null)

@Composable
private fun HomeScreen(
    profile: UserProfile,
    dark: Boolean,
    editMode: Boolean,
    openFolder: String?,
    onOpenApp: (String) -> Unit,
    onControl: () -> Unit,
    onNotifications: () -> Unit,
    onSpotlight: () -> Unit,
    onLock: () -> Unit,
    onPower: () -> Unit,
    onEditMode: (Boolean) -> Unit,
    onOpenFolder: (String) -> Unit,
    onCloseFolder: () -> Unit
) {
    val cal = Calendar.getInstance()
    val timeStr = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))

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
        AppItem("Календарь", Icons.Rounded.CalendarMonth, Color(0xFFFF3B30)),
        AppItem("Погода", Icons.Rounded.Cloud, Color(0xFF5AC8FA)),
        AppItem("Safari", Icons.Rounded.Language, Color(0xFF0A84FF)),
        AppItem("Файлы", Icons.Rounded.Folder, Color(0xFF0A84FF)),
        AppItem("Контакты", Icons.Rounded.Contacts, Color(0xFF64D2FF)),
        AppItem("App Store", Icons.Rounded.Shop, Color(0xFF0A84FF)),
        AppItem("Профиль", Icons.Rounded.Person, Color.hsv(profile.avatarHue, 0.55f, 0.85f))
    )

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(50.dp))
            // Status bar
            Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(timeStr, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onSpotlight() })
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Icon(Icons.Default.Wifi, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Icon(Icons.Default.BatteryFull, null, tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }

            Spacer(Modifier.height(12.dp))

            // Widgets row
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Clock widget
                GlassPanel(Modifier.weight(1f).height(110.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(timeStr, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
                        Text(
                            listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")[cal.get(Calendar.DAY_OF_WEEK) - 1] +
                                    ", ${cal.get(Calendar.DAY_OF_MONTH)} " +
                                    listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")[cal.get(Calendar.MONTH)],
                            color = Color.White.copy(0.7f), fontSize = 13.sp
                        )
                    }
                }
                // Weather widget
                GlassPanel(Modifier.weight(1f).height(110.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WbSunny, null, tint = Color(0xFFFFCC00), modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("24°", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light)
                        }
                        Text(profile.region, color = Color.White.copy(0.7f), fontSize = 13.sp)
                        Text("Ясно", color = Color.White.copy(0.55f), fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Apps grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(apps) { app ->
                    AppIcon(app, editMode,
                        onClick = { if (!editMode) onOpenApp(app.name) },
                        onLongClick = { onEditMode(true) }
                    )
                }
            }

            // Dock
            Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Color.White.copy(0.15f))
                .border(1.dp, Color.White.copy(0.2f), RoundedCornerShape(30.dp))
                .padding(vertical = 12.dp, horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    DockIcon(Icons.Rounded.Phone, Color(0xFF30D158)) { onOpenApp("Телефон") }
                    DockIcon(Icons.Rounded.Chat, Color(0xFF34C759)) { onOpenApp("Сообщения") }
                    DockIcon(Icons.Rounded.PhotoLibrary, Color(0xFFFF9F0A)) { onOpenApp("Фото") }
                    DockIcon(Icons.Rounded.Settings, Color(0xFF8E8E93)) { onOpenApp("Настройки") }
                }
            }

            // Home indicator + gestures
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.Center) {
                Box(Modifier.width(130.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(0.4f))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { onControl() },
                            onLongPress = { onPower() },
                            onDoubleTap = { onNotifications() }
                        )
                    })
            }
        }

        // Edit mode bar
        if (editMode) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 100.dp)
                .clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(0.6f)).padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Готово", color = Color.White, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onEditMode(false) })
            }
        }
    }
}

@Composable
private fun AppIcon(app: AppItem, editMode: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, spring(0.55f, 600f), label = "s")
    val wiggle by rememberInfiniteTransition(label = "w").animateFloat(
        -3f, 3f,
        infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Reverse),
        label = "wiggle"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .rotate(if (editMode) wiggle else 0f)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            }) {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(15.dp))
            .background(Brush.linearGradient(listOf(app.color.copy(0.95f), app.color.copy(0.7f))))
            .border(0.5.dp, Color.White.copy(0.22f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center) {
            Icon(app.icon, app.name, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(app.name, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DockIcon(icon: ImageVector, color: Color, onClick: () -> Unit) {
    Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
        .background(Brush.linearGradient(listOf(color.copy(0.95f), color.copy(0.7f))))
        .clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun GlassPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(0.13f))
        .border(1.dp, Color.White.copy(0.2f), RoundedCornerShape(20.dp))) { content() }
}

// ───────────────────────── LOCK SCREEN ─────────────────────────

@Composable
private fun LockScreen(profile: UserProfile, onUnlock: () -> Unit) {
    val cal = Calendar.getInstance()
    val timeStr = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    val days = listOf("воскресенье", "понедельник", "вторник", "среда", "четверг", "пятница", "суббота")
    val months = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")

    Box(Modifier.fillMaxSize().background(wallpaper).clickable { onUnlock() }) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(0.4f)))
        Column(Modifier.fillMaxSize().padding(top = 90.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(timeStr, color = Color.White, fontSize = 80.sp, fontWeight = FontWeight.Thin, letterSpacing = (-1.5).sp)
            Text("${days[cal.get(Calendar.DAY_OF_WEEK) - 1]}, ${cal.get(Calendar.DAY_OF_MONTH)} ${months[cal.get(Calendar.MONTH)]}",
                color = Color.White.copy(0.8f), fontSize = 18.sp)
            Spacer(Modifier.weight(1f))

            GlassCard {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A84FF)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Notifications, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("NASaa IOS", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Добро пожаловать, ${profile.firstName.ifBlank { "пользователь" }}", color = Color.White.copy(0.7f), fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
            Text("Нажмите, чтобы разблокировать", color = Color.White.copy(0.45f), fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.width(130.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(0.4f)))
            Spacer(Modifier.height(28.dp))
        }
    }
}

// ───────────────────────── CONTROL CENTER ─────────────────────────

@Composable
private fun ControlCenter(dark: Boolean, onTheme: (Boolean) -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(0.5f)).clickable { onClose() }) {
        Column(Modifier.fillMaxWidth().padding(top = 56.dp, start = 18.dp, end = 18.dp).clickable(enabled = false) {}) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassPanel(Modifier.weight(1f).height(145.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircleToggle(Icons.Default.Wifi, true, Color(0xFF0A84FF))
                            CircleToggle(Icons.Default.Bluetooth, true, Color(0xFF0A84FF))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircleToggle(Icons.Default.AirplanemodeActive, false, Color(0xFFFF9500))
                            CircleToggle(Icons.Default.CellTower, true, Color(0xFF30D158))
                        }
                    }
                }
                GlassPanel(Modifier.weight(1f).height(145.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text("Сейчас играет", color = Color.White.copy(0.55f), fontSize = 11.sp)
                        Text("NASaa Radio", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Icon(Icons.Default.SkipPrevious, null, tint = Color.White)
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            Icon(Icons.Default.SkipNext, null, tint = Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassPanel(Modifier.weight(1f).height(130.dp)) {
                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.WbSunny, null, tint = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.width(7.dp).height(70.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(0.2f))) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(0.65f).align(Alignment.BottomCenter)
                                .background(Color.White, RoundedCornerShape(4.dp)))
                        }
                    }
                }
                GlassPanel(Modifier.weight(1f).height(130.dp)) {
                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.VolumeUp, null, tint = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.width(7.dp).height(70.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(0.2f))) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(0.4f).align(Alignment.BottomCenter)
                                .background(Color.White, RoundedCornerShape(4.dp)))
                        }
                    }
                }
                GlassPanel(Modifier.weight(1f).height(130.dp)) {
                    Column(Modifier.fillMaxSize().clickable { onTheme(!dark) }.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(if (dark) Icons.Default.DarkMode else Icons.Default.LightMode, null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(if (dark) "Тёмная" else "Светлая", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Icons.Default.FlashlightOn to "Фонарик", Icons.Default.Timer to "Таймер",
                    Icons.Default.Calculate to "Калькулятор", Icons.Default.CameraAlt to "Камера").forEach { (icon, label) ->
                    GlassPanel(Modifier.weight(1f).height(64.dp)) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Text(label, color = Color.White.copy(0.65f), fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleToggle(icon: ImageVector, active: Boolean, activeColor: Color) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(if (active) activeColor else Color.White.copy(0.18f)),
        contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

// ───────────────────────── NOTIFICATIONS ─────────────────────────

@Composable
private fun NotificationCenter(onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(0.5f)).clickable { onClose() }) {
        Column(Modifier.fillMaxWidth().padding(top = 56.dp, start = 18.dp, end = 18.dp).clickable(enabled = false) {}) {
            Text("Уведомления", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            listOf(
                Triple("NASaa IOS", "Добро пожаловать в систему", "сейчас"),
                Triple("Календарь", "Встреча через 30 минут", "10 мин"),
                Triple("Погода", "Завтра ожидается дождь", "1 ч")
            ).forEach { (title, body, time) ->
                GlassPanel(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A84FF)),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Notifications, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(body, color = Color.White.copy(0.7f), fontSize = 13.sp)
                        }
                        Text(time, color = Color.White.copy(0.4f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

// ───────────────────────── SPOTLIGHT ─────────────────────────

@Composable
private fun SpotlightSearch(onClose: () -> Unit, onOpen: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val all = listOf("Сообщения", "Телефон", "Фото", "Камера", "Музыка", "Настройки", "Калькулятор",
        "Часы", "Заметки", "Календарь", "Погода", "Safari", "Файлы", "Контакты", "App Store", "Профиль")
    val filtered = if (query.isBlank()) all else all.filter { it.contains(query, ignoreCase = true) }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(0.7f)).clickable { onClose() }) {
        Column(Modifier.fillMaxWidth().padding(top = 60.dp, start = 20.dp, end = 20.dp).clickable(enabled = false) {}) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Поиск", color = Color.White.copy(0.5f)) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White.copy(0.6f)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White.copy(0.4f), unfocusedBorderColor = Color.White.copy(0.2f),
                    focusedContainerColor = Color.White.copy(0.12f), unfocusedContainerColor = Color.White.copy(0.1f),
                    cursorColor = Color.White
                )
            )
            Spacer(Modifier.height(12.dp))
            filtered.take(8).forEach { name ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onOpen(name) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Apps, null, tint = Color.White.copy(0.7f), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(name, color = Color.White, fontSize = 16.sp)
                }
            }
        }
    }
}

// ───────────────────────── POWER MENU ─────────────────────────

@Composable
private fun PowerMenu(onCancel: () -> Unit, onLock: () -> Unit, onRestart: () -> Unit, onShutdown: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(0.75f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("NASaa IOS", color = Color.White.copy(0.5f), fontSize = 13.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(8.dp))
            PowerButton("Блокировка", Icons.Default.Lock, Color(0xFF0A84FF), onLock)
            PowerButton("Перезагрузка", Icons.Default.Refresh, Color(0xFFFF9500), onRestart)
            PowerButton("Выключить", Icons.Default.PowerSettingsNew, Color(0xFFFF3B30), onShutdown)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onCancel) { Text("Отмена", color = Color.White.copy(0.7f)) }
        }
    }
}

@Composable
private fun PowerButton(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(Modifier.width(220.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(0.12f))
        .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, color = Color.White, fontSize = 16.sp)
    }
}

// ───────────────────────── DYNAMIC ISLAND ─────────────────────────

@Composable
private fun BoxScope.DynamicIsland(appPage: String) {
    val expanded = appPage != "Домой"
    Box(Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(Color.Black)
        .animateContentSize(spring(0.8f, 400f))
        .padding(horizontal = if (expanded) 16.dp else 20.dp, vertical = if (expanded) 8.dp else 6.dp)) {
        if (expanded) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF30D158)))
                Text(appPage, color = Color.White, fontSize = 12.sp, maxLines = 1)
            }
        } else {
            Box(Modifier.width(100.dp).height(8.dp))
        }
    }
}

// ───────────────────────── APP WINDOW ─────────────────────────

@Composable
private fun AppWindow(
    name: String, dark: Boolean, profile: UserProfile,
    onClose: () -> Unit,
    onProfileUpdate: (UserProfile) -> Unit,
    onLogout: () -> Unit,
    onTheme: (Boolean) -> Unit
) {
    val bg = if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val textColor = if (dark) Color.White else Color.Black
    var note by remember { mutableStateOf("") }
    var calc by remember { mutableStateOf("0") }
    var browserUrl by remember { mutableStateOf("https://www.google.com") }
    var browserInput by remember { mutableStateOf("google.com") }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(0.25f))) {
        Column(Modifier.fillMaxSize().padding(top = 36.dp)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(bg)) {
            // Header
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = textColor, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.size(30.dp).clip(CircleShape)
                    .background(if (dark) Color.White.copy(0.12f) else Color.Black.copy(0.08f))
                    .clickable { onClose() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, null, tint = textColor, modifier = Modifier.size(16.dp))
                }
            }
            HorizontalDivider(color = if (dark) Color.White.copy(0.07f) else Color.Black.copy(0.07f))

            Column(Modifier.fillMaxSize().padding(18.dp)) {
                when (name) {
                    "Настройки" -> SettingsApp(dark, profile, textColor, onTheme, onProfileUpdate, onLogout)
                    "Профиль" -> ProfileApp(profile, textColor, dark, onProfileUpdate, onLogout)
                    "Калькулятор" -> CalculatorApp(calc, { calc = it }, textColor, dark)
                    "Часы" -> ClockApp(textColor)
                    "Календарь" -> CalendarApp(textColor, dark)
                    "Погода" -> WeatherApp(profile, textColor)
                    "Заметки" -> {
                        Text("Заметки", color = textColor, fontSize = 16.sp)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(note, { note = it }, label = { Text("Новая заметка") },
                            modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(12.dp))
                    }
                    "Фото" -> PhotosApp(textColor)
                    "Сообщения" -> MessagesApp(textColor, dark)
                    "Телефон" -> PhoneApp(textColor, dark)
                    "Контакты" -> ContactsApp(textColor, dark)
                    "Safari" -> SafariApp(browserInput, { browserInput = it }, browserUrl, { browserUrl = it }, textColor, dark)
                    "Музыка" -> MusicApp(textColor, dark)
                    "Файлы" -> FilesApp(textColor, dark)
                    "App Store" -> AppStoreApp(textColor, dark)
                    "Камера" -> CameraApp(textColor)
                    else -> Text("Приложение $name", color = textColor)
                }
            }
        }
    }
}

@Composable
private fun SettingsApp(
    dark: Boolean, profile: UserProfile, textColor: Color,
    onTheme: (Boolean) -> Unit, onProfileUpdate: (UserProfile) -> Unit, onLogout: () -> Unit
) {
    LazyColumn {
        item {
            // Profile banner
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(if (dark) Color.White.copy(0.08f) else Color.Black.copy(0.05f))
                .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Color.hsv(profile.avatarHue, 0.55f, 0.85f)),
                    contentAlignment = Alignment.Center) {
                    Text(profile.firstName.take(1).uppercase(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("${profile.firstName} ${profile.lastName}", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(profile.nasaId, color = Color.Gray, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        val items = listOf(
            "Авиарежим", "Wi-Fi", "Bluetooth", "Уведомления", "Звуки",
            "Обои", "Экран «Домой»", "Аккумулятор", "Конфиденциальность",
            "О системе NASaa IOS"
        )
        items(items) { item ->
            Row(Modifier.fillMaxWidth().clickable {
                if (item == "Обои") onTheme(!dark)
            }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(item, color = textColor, modifier = Modifier.weight(1f), fontSize = 16.sp)
                Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
            }
            HorizontalDivider(color = if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.06f))
        }
        item {
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onLogout) {
                Text("Выйти из аккаунта", color = Color(0xFFFF3B30))
            }
        }
    }
}

@Composable
private fun ProfileApp(
    profile: UserProfile, textColor: Color, dark: Boolean,
    onProfileUpdate: (UserProfile) -> Unit, onLogout: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(90.dp).clip(CircleShape).background(Color.hsv(profile.avatarHue, 0.55f, 0.85f)),
            contentAlignment = Alignment.Center) {
            Text((profile.firstName.take(1) + profile.lastName.take(1)).uppercase(),
                color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("${profile.firstName} ${profile.lastName}", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(profile.nasaId, color = Color.Gray, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Text("Код восстановления: ${profile.recoveryCode}", color = Color.Gray, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))

        listOf("Имя" to profile.firstName, "Фамилия" to profile.lastName,
            "Язык" to profile.language, "Регион" to profile.region).forEach { (label, value) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, color = Color.Gray)
                Text(value, color = textColor)
            }
            HorizontalDivider(color = if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.06f))
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30)),
            shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Выйти из аккаунта")
        }
    }
}

@Composable
private fun CalculatorApp(calc: String, setCalc: (String) -> Unit, textColor: Color, dark: Boolean) {
    Text(calc, color = textColor, fontSize = 40.sp, fontWeight = FontWeight.Light,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.End)
    val buttons = listOf(
        listOf("C", "±", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )
    buttons.forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { key ->
                val isOp = key in listOf("÷", "×", "-", "+", "=")
                val w = if (key == "0") 2f else 1f
                Box(Modifier.weight(w).aspectRatio(if (key == "0") 2.15f else 1f).clip(CircleShape)
                    .background(when {
                        isOp -> Color(0xFFFF9F0A)
                        key in listOf("C", "±", "%") -> if (dark) Color(0xFF636366) else Color(0xFFD4D4D8)
                        else -> if (dark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA)
                    }).clickable {
                        setCalc(when (key) {
                            "C" -> "0"
                            "=" -> evaluateSimple(calc)
                            else -> if (calc == "0" && key !in listOf(".", "÷", "×", "-", "+")) key else calc + key
                        })
                    }, contentAlignment = Alignment.Center) {
                    Text(key, color = if (isOp || (key in listOf("C", "±", "%") && dark)) Color.White else textColor,
                        fontSize = 22.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ClockApp(textColor: Color) {
    val cal = Calendar.getInstance()
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val c = Calendar.getInstance()
    Text("%02d:%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND)),
        color = textColor, fontSize = 52.sp, fontWeight = FontWeight.Thin,
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Spacer(Modifier.height(20.dp))
    Text("Мировые часы", color = textColor, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(10.dp))
    listOf("Алматы" to "+5", "Москва" to "+3", "Лондон" to "+0", "Нью-Йорк" to "-5").forEach { (city, offset) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(city, color = textColor)
            Text("UTC$offset", color = Color.Gray)
        }
    }
}

@Composable
private fun CalendarApp(textColor: Color, dark: Boolean) {
    val cal = Calendar.getInstance()
    Text("${listOf("Январь","Февраль","Март","Апрель","Май","Июнь","Июль","Август","Сентябрь","Октябрь","Ноябрь","Декабрь")[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}",
        color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf("Пн","Вт","Ср","Чт","Пт","Сб","Вс").forEach {
            Text(it, color = Color.Gray, fontSize = 12.sp, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
        }
    }
    Spacer(Modifier.height(8.dp))
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = cal.get(Calendar.DAY_OF_MONTH)
    Column {
        var day = 1
        repeat(6) {
            if (day > daysInMonth) return@repeat
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(7) {
                    if (day <= daysInMonth) {
                        val d = day
                        Box(Modifier.size(36.dp).clip(CircleShape)
                            .background(if (d == today) Color(0xFFFF3B30) else Color.Transparent),
                            contentAlignment = Alignment.Center) {
                            Text("$d", color = if (d == today) Color.White else textColor, fontSize = 14.sp)
                        }
                        day++
                    } else {
                        Spacer(Modifier.size(36.dp))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun WeatherApp(profile: UserProfile, textColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(profile.region, color = textColor, fontSize = 22.sp)
        Icon(Icons.Default.WbSunny, null, tint = Color(0xFFFFCC00), modifier = Modifier.size(64.dp))
        Text("24°", color = textColor, fontSize = 56.sp, fontWeight = FontWeight.Thin)
        Text("Ясно", color = Color.Gray, fontSize = 16.sp)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Сейчас" to "24°", "12:00" to "25°", "13:00" to "26°", "14:00" to "25°", "15:00" to "24°").forEach { (t, temp) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t, color = Color.Gray, fontSize = 12.sp)
                    Text(temp, color = textColor, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun PhotosApp(textColor: Color) {
    Text("Галерея", color = textColor, fontSize = 17.sp)
    Spacer(Modifier.height(14.dp))
    val colors = listOf(Color(0xFF6886C8), Color(0xFFE3A8C4), Color(0xFF6AAB9C), Color(0xFFF5C17A), Color(0xFF9B8EC4), Color(0xFF7EC8E3))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in colors.chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c ->
                    Box(Modifier.weight(1f).height(100.dp).clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(c, c.copy(0.5f)))))
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("Демонстрационные изображения", color = Color.Gray, fontSize = 12.sp)
}

@Composable
private fun MessagesApp(textColor: Color, dark: Boolean) {
    val chats = listOf(
        "Анна" to "Привет! Как дела?",
        "Мама" to "Не забудь купить хлеб",
        "Работа" to "Встреча в 15:00",
        "Алекс" to "Ок, договорились"
    )
    chats.forEach { (name, msg) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF0A84FF).copy(0.7f)),
                contentAlignment = Alignment.Center) {
                Text(name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(name, color = textColor, fontWeight = FontWeight.SemiBold)
                Text(msg, color = Color.Gray, fontSize = 13.sp, maxLines = 1)
            }
        }
        HorizontalDivider(color = if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.06f))
    }
}

@Composable
private fun PhoneApp(textColor: Color, dark: Boolean) {
    Text("Недавние", color = textColor, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(12.dp))
    listOf("+7 701 123 45 67" to "Исходящий", "+7 777 987 65 43" to "Входящий", "Анна" to "Пропущенный").forEach { (num, type) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Phone, null, tint = if (type == "Пропущенный") Color(0xFFFF3B30) else Color(0xFF34C759))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(num, color = textColor)
                Text(type, color = Color.Gray, fontSize = 12.sp)
            }
        }
        HorizontalDivider(color = if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.06f))
    }
}

@Composable
private fun ContactsApp(textColor: Color, dark: Boolean) {
    listOf("Анна", "Борис", "Виктория", "Григорий", "Дарья", "Егор").forEach { name ->
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color.hsv((name.hashCode() % 360).toFloat().let { if (it < 0) it + 360 else it }, 0.5f, 0.8f)),
                contentAlignment = Alignment.Center) {
                Text(name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Text(name, color = textColor, fontSize = 16.sp)
        }
        HorizontalDivider(color = if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.06f))
    }
}

@Composable
private fun SafariApp(input: String, onInput: (String) -> Unit, url: String, onUrl: (String) -> Unit, textColor: Color, dark: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(input, onInput, modifier = Modifier.weight(1f), singleLine = true,
            shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textColor, unfocusedTextColor = textColor))
        Spacer(Modifier.width(8.dp))
        Button(onClick = { onUrl("https://${input.trim().removePrefix("https://").removePrefix("http://")}") },
            shape = RoundedCornerShape(12.dp)) { Text("Go") }
    }
    Spacer(Modifier.height(16.dp))
    GlassPanel(Modifier.fillMaxWidth().height(200.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("Safari", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("URL: $url", color = Color.White.copy(0.7f), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Text("Это демонстрационный браузер. Реальная загрузка веб-страниц в этой версии не выполняется.",
                color = Color.White.copy(0.55f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun MusicApp(textColor: Color, dark: Boolean) {
    Text("Медиатека", color = textColor, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(12.dp))
    listOf("NASaa Hits", "Chill Mix", "Evening Jazz", "Workout").forEach { playlist ->
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFF2D55), Color(0xFFFF9F0A)))))
            Spacer(Modifier.width(12.dp))
            Text(playlist, color = textColor)
        }
    }
}

@Composable
private fun FilesApp(textColor: Color, dark: Boolean) {
    listOf("Документы", "Загрузки", "Изображения", "NASaa").forEach { folder ->
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Folder, null, tint = Color(0xFF0A84FF))
            Spacer(Modifier.width(12.dp))
            Text(folder, color = textColor, fontSize = 16.sp)
        }
        HorizontalDivider(color = if (dark) Color.White.copy(0.06f) else Color.Black.copy(0.06f))
    }
}

@Composable
private fun AppStoreApp(textColor: Color, dark: Boolean) {
    Text("Сегодня", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    listOf("NASaa Notes+", "Glass Weather", "Focus Timer", "Pixel Camera").forEach { app ->
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)))))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app, color = textColor, fontWeight = FontWeight.SemiBold)
                Text("Демонстрационное приложение", color = Color.Gray, fontSize = 12.sp)
            }
            Button(onClick = {}, shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF)),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                Text("GET", fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun CameraApp(textColor: Color) {
    Box(Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(16.dp))
        .background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.CameraAlt, null, tint = Color.White.copy(0.5f), modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(8.dp))
            Text("Камера устройства", color = Color.White.copy(0.5f), fontSize = 14.sp)
            Text("Требуется разрешение CAMERA", color = Color.White.copy(0.35f), fontSize = 12.sp)
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("В полной версии здесь открывается системная камера через ActivityResultContracts.",
        color = Color.Gray, fontSize = 13.sp)
}

private fun evaluateSimple(source: String): String {
    val match = Regex("""(-?\d+(?:\.\d+)?)([+\-×÷])(-?\d+(?:\.\d+)?)""")
        .matchEntire(source.replace(" ", "")) ?: return source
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
