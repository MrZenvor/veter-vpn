package com.veter.vpn

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

private const val GITHUB_URL = "https://github.com/MrZenvor/veter-vpn"

private val Navy = Color(0xFF070D1F)
private val Card = Color(0xE60D1526)
private val Border = Color(0xFF24365E)
private val Blue = Color(0xFF3B82F6)
private val BlueLight = Color(0xFF60A5FA)
private val TextMain = Color(0xFFE8EEF9)
private val TextMuted = Color(0xFF93A4C3)
private val Green = Color(0xFF22C55E)
private val Yellow = Color(0xFFEAB308)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
        setContent { VeterApp() }
    }
}

@Composable
fun VeterApp() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue,
            onPrimary = Color.White,
            background = Navy,
            surface = Color(0xFF0D1526),
            onBackground = TextMain,
            onSurface = TextMain
        )
    ) {
        var screen by remember { mutableStateOf("main") }
        when (screen) {
            "settings" -> SettingsScreen(onBack = { screen = "main" })
            else -> MainScreen(onSettings = { screen = "settings" })
        }
    }
}

@Composable
fun MainScreen(onSettings: () -> Unit) {
    val ctx = LocalContext.current
    val phase by VpnBus.phase.collectAsState()
    val error by VpnBus.error.collectAsState()
    var ipInfo by remember { mutableStateOf<IpInfo?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refreshIp() {
        scope.launch { ipInfo = Net.fetchIpInfo() }
    }

    LaunchedEffect(Unit) { refreshIp() }
    LaunchedEffect(phase) {
        if (phase == VpnPhase.ON || phase == VpnPhase.OFF) refreshIp()
    }
    LaunchedEffect(error) {
        error?.let {
            Toast.makeText(ctx, it, Toast.LENGTH_LONG).show()
            VpnBus.error.value = null
        }
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) VeterVpnService.start(ctx)
        else Toast.makeText(ctx, "Нужно разрешение на VPN", Toast.LENGTH_SHORT).show()
    }

    fun toggle() {
        when (phase) {
            VpnPhase.OFF -> {
                val prep = VpnService.prepare(ctx)
                if (prep != null) vpnLauncher.launch(prep) else VeterVpnService.start(ctx)
            }
            VpnPhase.ON -> VeterVpnService.stop(ctx)
            else -> {}
        }
    }

    Box(Modifier.fillMaxSize().background(Navy)) {
        Image(
            painter = painterResource(R.drawable.bg_winter),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color(0xB8071028),
                    0.42f to Color(0x5C071028),
                    1f to Color(0xD9071028)
                )
            )
        )
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(painterResource(R.drawable.ic_menu), "Меню", tint = TextMain)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.background(Color(0xFF0D1526))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Настройки", color = TextMain) },
                            onClick = { menuOpen = false; onSettings() }
                        )
                        DropdownMenuItem(
                            text = { Text("Проверить IP", color = TextMain) },
                            onClick = { menuOpen = false; ipInfo = null; refreshIp() }
                        )
                        DropdownMenuItem(
                            text = { Text("О приложении", color = TextMain) },
                            onClick = { menuOpen = false; aboutOpen = true }
                        )
                        DropdownMenuItem(
                            text = { Text("GitHub", color = TextMain) },
                            onClick = {
                                menuOpen = false
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL)))
                            }
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onSettings) {
                    Icon(painterResource(R.drawable.ic_settings), "Настройки", tint = TextMain)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_shield), null,
                    tint = Color.Unspecified, modifier = Modifier.size(42.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append("Veter ")
                        }
                        withStyle(SpanStyle(color = Blue, fontWeight = FontWeight.Bold)) {
                            append("VPN")
                        }
                    },
                    fontSize = 30.sp
                )
            }
            Spacer(Modifier.height(18.dp))
            StatusPill(phase)
            Spacer(Modifier.weight(1f))
            PowerButton(phase, onClick = ::toggle)
            Spacer(Modifier.height(14.dp))
            Text(
                when (phase) {
                    VpnPhase.OFF -> "Нажмите, чтобы\nвключить VPN"
                    VpnPhase.CONNECTING -> "Подключение…"
                    VpnPhase.ON -> "Нажмите, чтобы\nвыключить VPN"
                    VpnPhase.STOPPING -> "Отключение…"
                },
                color = TextMain,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            InfoCard(ipInfo)
            Spacer(Modifier.height(12.dp))
            ProtectionCard(phase)
            Spacer(Modifier.height(14.dp))
        }
    }
    if (aboutOpen) AboutDialog { aboutOpen = false }
}

@Composable
fun StatusPill(phase: VpnPhase) {
    val (dot, label) = when (phase) {
        VpnPhase.OFF -> Color(0xFF64748B) to "Выключен"
        VpnPhase.CONNECTING -> Yellow to "Подключение…"
        VpnPhase.ON -> Green to "Подключен"
        VpnPhase.STOPPING -> Yellow to "Отключение…"
    }
    Row(
        Modifier.clip(RoundedCornerShape(50))
            .background(Color(0xCC0D1526))
            .border(1.dp, Border, RoundedCornerShape(50))
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(10.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                    append("Статус: ")
                }
                withStyle(SpanStyle(color = TextMuted)) { append(label) }
            },
            fontSize = 16.sp
        )
    }
}

@Composable
fun PowerButton(phase: VpnPhase, onClick: () -> Unit) {
    val connecting = phase == VpnPhase.CONNECTING || phase == VpnPhase.STOPPING
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (connecting) 1.06f else 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val ringBrush = Brush.sweepGradient(
        listOf(BlueLight, Blue, Color(0xFF93C5FD), Blue, BlueLight)
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(216.dp)) {
        Box(Modifier.size(210.dp).scale(pulse).border(2.dp, Blue.copy(alpha = 0.25f), CircleShape))
        Box(Modifier.size(198.dp).scale(pulse).border(5.dp, Blue.copy(alpha = 0.35f), CircleShape))
        Box(
            Modifier.size(182.dp).scale(pulse)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF232C42), Color(0xFF0A0F1E))))
                .border(3.dp, ringBrush, CircleShape)
                .clickable(
                    enabled = phase == VpnPhase.OFF || phase == VpnPhase.ON,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_power), "Включить/выключить VPN",
                tint = if (phase == VpnPhase.ON) BlueLight else Color.White,
                modifier = Modifier.size(70.dp)
            )
        }
    }
}

private data class Flake(
    val x: Float, val y: Float, val r: Float,
    val speed: Float, val drift: Float, val alpha: Float
)

@Composable
fun SnowOverlay(modifier: Modifier = Modifier) {
    val flakes = remember {
        val rnd = Random(7)
        List(70) {
            Flake(
                rnd.nextFloat(), rnd.nextFloat(),
                1f + rnd.nextFloat() * 2.6f,
                0.03f + rnd.nextFloat() * 0.07f,
                rnd.nextFloat() * 6.28f,
                0.35f + rnd.nextFloat() * 0.55f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "snow")
    val t by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(40000, easing = LinearEasing), RepeatMode.Restart),
        label = "snow"
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        flakes.forEach { f ->
            val y = ((f.y + t * f.speed * 40f) % 1.05f) * h
            val x = (f.x + 0.012f * sin(t * 6.28f * 3f + f.drift)) * w
            drawCircle(
                Color.White.copy(alpha = f.alpha),
                radius = f.r.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun InfoCard(info: IpInfo?) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF20A1428))
            .border(1.dp, Border.copy(alpha = 0.9f), RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_globe), null, tint = BlueLight, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Ваш регион", color = TextMuted, fontSize = 13.sp)
            Text(
                info?.let { "${Net.flag(it.code)} ${it.country}".trim() } ?: "Неизвестно",
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1
            )
        }
        Box(Modifier.width(1.dp).height(44.dp).background(Border))
        Spacer(Modifier.width(14.dp))
        Icon(painterResource(R.drawable.ic_signal), null, tint = BlueLight, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("IP-адрес", color = TextMuted, fontSize = 12.sp)
            Text(info?.ip ?: "Неизвестно", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
fun ProtectionCard(phase: VpnPhase) {
    val on = phase == VpnPhase.ON
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF20A1428))
            .border(1.dp, if (on) Blue.copy(alpha = 0.6f) else Border, RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.ic_shield_check), null,
            tint = Color.Unspecified,
            modifier = Modifier.size(34.dp).alpha(if (on) 1f else 0.45f)
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                if (on) "Обход DPI активен" else "Обход выключен",
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
            )
            Text(
                if (on) "Трафик проходит через локальный ByeDPI"
                else "Нажмите кнопку выше, чтобы начать подключение",
                color = TextMuted, fontSize = 12.sp
            )
        }
    }
}

@Composable
fun AboutDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Закрыть") } },
        title = { Text("Veter VPN 1.0.0") },
        text = {
            Text(
                "Зимний VPN-клиент для обхода блокировок.\n\n" +
                    "Движок: ByeDPI 17.3 — hufrea (MIT)\n" +
                    "Туннель: hev-socks5-tunnel — hev (MIT)\n\n" +
                    "Приложение не меняет IP-адрес и не шифрует трафик: " +
                    "оно обходит DPI-блокировки провайдера."
            )
        },
        containerColor = Color(0xFF0D1526),
        titleContentColor = Color.White,
        textContentColor = TextMuted
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var preset by remember { mutableStateOf(Prefs.preset(ctx)) }
    var custom by remember { mutableStateOf(Prefs.customArgs(ctx)) }
    var autoStart by remember { mutableStateOf(Prefs.autoStart(ctx)) }
    var expanded by remember { mutableStateOf(false) }
    val options = Prefs.presets.keys.toList() + Prefs.PRESET_CUSTOM

    Column(
        Modifier.fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), "Назад", tint = TextMain)
            }
            Spacer(Modifier.width(6.dp))
            Text("Настройки", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(18.dp))
        Text("Профиль обхода (ByeDPI)", color = TextMuted, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = preset,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Blue,
                    unfocusedBorderColor = Border
                )
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt) },
                        onClick = {
                            preset = opt
                            Prefs.setPreset(ctx, opt)
                            expanded = false
                        }
                    )
                }
            }
        }
        if (preset == Prefs.PRESET_CUSTOM) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = custom,
                onValueChange = { custom = it; Prefs.setCustomArgs(ctx, it) },
                label = { Text("Аргументы ciadpi") },
                placeholder = { Text("-s1 -q1 -Y") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Blue,
                    unfocusedBorderColor = Border
                )
            )
        } else {
            Spacer(Modifier.height(10.dp))
            Text(Prefs.presets[preset] ?: "", color = TextMuted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text("Изменения применяются при следующем включении VPN.", color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Автозапуск при включении телефона", color = Color.White, fontSize = 16.sp)
                Text("Если VPN уже был разрешён", color = TextMuted, fontSize = 12.sp)
            }
            Switch(checked = autoStart, onCheckedChange = { autoStart = it; Prefs.setAutoStart(ctx, it) })
        }
        Spacer(Modifier.height(26.dp))
        Text("О приложении", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Veter VPN 1.0.0\n" +
                "Движок: ByeDPI 17.3 (MIT, hufrea)\n" +
                "Туннель: hev-socks5-tunnel (MIT, hev)\n\n" +
                "Приложение обходит DPI-блокировки, но не меняет IP-адрес и не шифрует трафик.",
            color = TextMuted, fontSize = 13.sp
        )
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))) },
            border = BorderStroke(1.dp, Border)
        ) {
            Text("Открыть GitHub", color = BlueLight)
        }
        Spacer(Modifier.height(30.dp))
    }
}
