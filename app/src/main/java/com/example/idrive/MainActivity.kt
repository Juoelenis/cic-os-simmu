package com.example.idrive

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.viewinterop.AndroidView
import androidx.documentfile.provider.DocumentFile
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView as OsmView
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

val Bg = Brush.verticalGradient(listOf(Color(0xFF101010), Color(0xFF000000)))
val Panel = Color(0xFF161616)
val Sel = Brush.verticalGradient(0f to Color(0xFFF47A2E), 0.5f to Color(0xFFE2540F), 0.51f to Color(0xFFC8430A), 1f to Color(0xFFA33406))
val Txt = Color(0xFFE8EEF4)
val Dim = Color(0xFF8A9BAD)
val Accent = Color(0xFFEA6A2C)

enum class M(val label: String, val icon: ImageVector, val subs: List<String>) {
    MM("Multimedia", Icons.Default.PlayArrow, listOf("Music library", "Now playing", "Select folder", "Bluetooth audio", "USB / Apps")),
    RAD("Radio", Icons.Default.Search, listOf("FM", "AM", "DAB")),
    TEL("Telephone", Icons.Default.Call, listOf("Telephone", "Contacts", "Call lists", "Messages", "Bluetooth")),
    NAV("Navigation", Icons.Default.Place, listOf("Map", "Enter address", "Destination list", "Traffic", "Route")),
    OFF("Office", Icons.Default.Email, listOf("Calendar", "Tasks", "Notes", "Addresses")),
    CD("ConnectedDrive", Icons.Default.Star, listOf("Services", "Concierge", "Online search", "Internet", "Apps")),
    CAR("Vehicle information", Icons.Default.Info, listOf("Vehicle status", "Trip computer", "Check Control", "Service", "Tire pressure", "Gauges")),
    SET("Settings", Icons.Default.Settings, listOf("Time / Date", "Language / Units", "Display", "Speech", "Vehicle / Lights", "Bluetooth")),
}

class Sim {
    var speed by mutableStateOf(0)
    var rpm by mutableStateOf(780)
    var fuel by mutableStateOf(37.5)
    var oil by mutableStateOf(92)
    var coolant by mutableStateOf(88)
    var outside by mutableStateOf(11)
    var odo by mutableStateOf(48213.0)
    var trip by mutableStateOf(0.0)
    var cons by mutableStateOf(7.4)
    var avg by mutableStateOf(38)
    var time by mutableStateOf(LocalTime.now())
    val tires = listOf(2.3, 2.3, 2.5, 2.5)
    val range get() = (fuel / cons * 100).toInt()

    suspend fun run() {
        while (true) {
            delay(1000)
            speed = (speed + Random.nextInt(-6, 9)).coerceIn(0, 130)
            rpm = if (speed < 3) 780 else 1100 + speed * 24 + Random.nextInt(-40, 40)
            fuel = (fuel - (0.0008 + speed * 0.00009)).coerceAtLeast(0.0)
            trip += speed / 3600.0; odo += speed / 3600.0
            cons = (cons + Random.nextDouble(-0.2, 0.2)).coerceIn(5.0, 12.0)
            oil = (oil + Random.nextInt(-1, 2)).coerceIn(85, 110)
            coolant = (coolant + Random.nextInt(-1, 2)).coerceIn(84, 96)
            time = LocalTime.now()
        }
    }
}

val detail: Map<String, List<Pair<String, String>>> = mapOf(
    "FM" to listOf("BBC Radio 1" to "98.8 MHz", "Capital FM" to "95.8 MHz", "Classic FM" to "100.9 MHz", "Heart" to "106.2 MHz", "Absolute" to "105.8 MHz"),
    "AM" to listOf("Talk" to "693 kHz", "Sport" to "909 kHz"),
    "DAB" to listOf("BBC Radio 2" to "12B", "Kiss" to "11D"),
    "CD/Multimedia" to listOf("No disc inserted" to ""),
    "Bluetooth audio" to listOf("Paired device" to "Connected"),
    "USB / Apps" to listOf("USB device" to "Not connected"),
    "Telephone" to listOf("Dial number" to "", "Last dialed" to "07700 900123", "Voicemail" to ""),
    "Contacts" to listOf("Alex" to "Mobile", "Home" to "Landline", "Mum" to "Mobile", "Workshop" to "Office"),
    "Call lists" to listOf("Missed" to "2", "Received" to "5", "Dialed" to "8"),
    "Messages" to listOf("Inbox" to "3 new", "Sent" to ""),
    "Bluetooth" to listOf("Phone 1" to "Connected", "Pair new device" to ""),
    "Calendar" to listOf("09:30 Meeting" to "Today", "18:00 Gym" to "Today"),
    "Tasks" to listOf("Refuel" to "Open", "Book service" to "Open"),
    "Notes" to listOf("Parking level 2" to ""),
    "Addresses" to listOf("Home" to "", "Work" to ""),
    "Enter address" to listOf("Country" to "United Kingdom", "City" to "", "Street" to "", "House number" to ""),
    "Destination list" to listOf("Home" to "12 km", "Work" to "8 km", "Last destination" to "34 km"),
    "Traffic" to listOf("M25 J10-J12" to "Slow +6 min", "A3" to "Free flow"),
    "Route" to listOf("Guidance" to "Off", "Route criteria" to "Fast", "Avoid motorways" to "Off"),
    "Time / Date" to listOf("Time" to "Auto", "Format" to "24h", "Date" to "Auto"),
    "Language / Units" to listOf("Language" to "English (UK)", "Speed" to "mph", "Consumption" to "l/100km", "Temp" to "°C"),
    "Display" to listOf("Brightness" to "70%", "Night mode" to "Auto", "Split screen" to "On"),
    "Speech" to listOf("Voice volume" to "5", "Voice commands" to "Short"),
    "Vehicle / Lights" to listOf("Welcome lights" to "On", "Auto locking" to "On", "Pathway lighting" to "20 s"),
    "Services" to listOf("Real Time Traffic" to "Active", "Remote services" to "Active", "Send to car" to "Active"),
    "Concierge" to listOf("Call BMW Concierge" to ""),
    "Online search" to listOf("Search POI" to ""),
    "Internet" to listOf("Browser" to ""),
    "Apps" to listOf("Weather" to "", "News" to "", "Facebook" to "")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent { App() }
    }
}

@Composable
fun App() {
    val sim = remember { Sim() }
    LaunchedEffect(Unit) { sim.run() }
    val ctx = LocalContext.current
    val lib = remember { MusicLib(ctx.applicationContext) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u -> if (u != null) lib.setFolder(u) }
    lib.pickFolder = { picker.launch(null) }
    LaunchedEffect(Unit) { lib.saved()?.let { lib.scan(it) } }
    DisposableEffect(Unit) { onDispose { lib.release() } }
    val face = remember {
        try { FontFamily(android.graphics.Typeface.createFromAsset(ctx.assets, "font.ttf")) } catch (e: Exception) { FontFamily.SansSerif }
    }
    var menu by remember { mutableStateOf(M.MM) }
    var sub by remember { mutableStateOf(0) }
    var home by remember { mutableStateOf(true) }
    var booting by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(2600); booting = false }
    val night = Ui.mode == 2 || (Ui.mode == 0 && sim.time.hour.let { it >= 19 || it < 7 })
    val dim by animateFloatAsState(if (night) 0.45f else 0f, tween(600), label = "dim")
    val bootA by animateFloatAsState(if (booting) 1f else 0f, tween(700), label = "boot")
    fun step(d: Int) {
        if (home) menu = M.values()[(menu.ordinal + d + M.values().size) % M.values().size]
        else sub = (sub + d + menu.subs.size) % menu.subs.size
    }
    ProvideTextStyle(TextStyle(fontFamily = face, letterSpacing = 0.3.sp)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val avail = maxWidth - 130.dp
            val w = if (avail / maxHeight > 8f / 3f) maxHeight * (8f / 3f) else avail
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Box(Modifier.width(w).height(w * (3f / 8f)).clip(RoundedCornerShape(12.dp))
                    .border(2.dp, Color(0xFF2A2A2A), RoundedCornerShape(12.dp)).background(Bg).drawBehind { swirl() }) {
                    Column(Modifier.fillMaxSize()) {
                        TopBar(sim, if (home) "Main menu" else menu.label)
                        AnimatedContent(home, Modifier.weight(1f).fillMaxWidth(),
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) }, label = "page") { isHome ->
                            if (isHome) CicMenu(menu, sim, { menu = it }) { menu = it; sub = 0; home = false }
                            else Row(Modifier.fillMaxSize()) {
                                Column(Modifier.width(220.dp).fillMaxHeight().padding(6.dp)) {
                                    Item("◀  Main menu", false) { home = true }
                                    menu.subs.forEachIndexed { i, n -> Item(n, i == sub) { sub = i } }
                                }
                                Box(Modifier.weight(1f).fillMaxHeight().padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Panel)) {
                                    Crossfade(sub, label = "content") { i -> Content(menu, menu.subs[i.coerceIn(0, menu.subs.size - 1)], sim, lib) }
                                }
                            }
                        }
                    }
                    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = dim)))
                    if (bootA > 0f) Box(Modifier.matchParentSize().alpha(bootA)) { BootScreen() }
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Rotary({ step(it) }) { if (home) { sub = 0; home = false } }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Key("MENU") { home = true }
                        Key("BACK") { home = true }
                    }
                }
            }
        }
    }
}

@Composable
fun Rotary(onStep: (Int) -> Unit, onPress: () -> Unit) {
    var ang by remember { mutableStateOf(0f) }
    var acc by remember { mutableStateOf(0f) }
    val h = LocalHapticFeedback.current
    val shown by animateFloatAsState(ang, tween(90), label = "rot")
    Box(Modifier.size(100.dp)
        .pointerInput(Unit) { detectTapGestures(onTap = { h.performHapticFeedback(HapticFeedbackType.LongPress); onPress() }) }
        .pointerInput(Unit) {
            detectDragGestures { change, _ ->
                val c = Offset(size.width / 2f, size.height / 2f)
                val a1 = atan2(change.previousPosition.y - c.y, change.previousPosition.x - c.x)
                val a2 = atan2(change.position.y - c.y, change.position.x - c.x)
                var d = Math.toDegrees((a2 - a1).toDouble()).toFloat()
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                ang += d; acc += d
                if (acc >= 24f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); onStep(1); acc = 0f } else if (acc <= -24f) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); onStep(-1); acc = 0f }
                change.consume()
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(Brush.verticalGradient(listOf(Color(0xFF6A6A6A), Color(0xFF111111))), r)
            rotate(shown) {
                for (i in 0 until 24) {
                    val t = Math.toRadians(i * 15.0)
                    val dir = Offset(cos(t).toFloat(), sin(t).toFloat())
                    drawLine(Color(0xFF9A9A9A), center + dir * (r * 0.84f), center + dir * (r * 0.96f), 3f)
                }
            }
            drawCircle(Brush.radialGradient(listOf(Color(0xFF3C3C3C), Color(0xFF0E0E0E))), r * 0.62f)
            drawCircle(Color(0xFF5A5A5A), r * 0.62f, style = Stroke(2f))
        }
    }
}

@Composable
fun TopBar(sim: Sim, title: String) {
    Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF2A2A2A)).border(1.dp, Color(0xFF444444), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Menu, null, tint = Txt, modifier = Modifier.size(14.dp))
            Text("  $title", color = Txt, fontSize = 13.sp)
            Text("   |   ", color = Dim, fontSize = 13.sp)
            Text(sim.time.format(DateTimeFormatter.ofPattern("H:mm")), color = Txt, fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("${sim.outside}°C", color = Txt, fontSize = 13.sp)
    }
}

@Composable
fun Key(label: String, onClick: () -> Unit) {
    val h = LocalHapticFeedback.current
    Box(Modifier.height(30.dp).width(52.dp).clip(RoundedCornerShape(15.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF151515))))
        .border(1.dp, Color(0xFF555555), RoundedCornerShape(15.dp)).clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); onClick() }, contentAlignment = Alignment.Center) {
        Text(label, color = Txt, fontSize = 12.sp)
    }
}

fun DrawScope.swirl() {
    val w = size.width; val h = size.height
    for (i in 0..6) {
        val p = Path().apply {
            moveTo(0f, h * (0.55f + i * 0.05f))
            cubicTo(w * 0.3f, h * (0.05f + i * 0.04f), w * 0.55f, h * (0.95f - i * 0.04f), w, h * (0.35f + i * 0.05f))
        }
        drawPath(p, Color.White.copy(alpha = 0.06f), style = Stroke(2f))
    }
    drawCircle(Color.White.copy(alpha = 0.04f), radius = h * 0.55f, center = Offset(w * 0.22f, h * 0.5f))
}

@Composable
fun Item(label: String, sel: Boolean, onClick: () -> Unit) {
    val h = LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(44.dp).clip(RoundedCornerShape(4.dp))
        .background(if (sel) Sel else Brush.verticalGradient(listOf(Panel, Panel)))
        .clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); onClick() }.padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
        Text(label, color = Txt, fontSize = 16.sp)
    }
}

@Composable
fun Content(m: M, sub: String, sim: Sim, lib: MusicLib) {
    when {
        sub == "Map" -> OsmMap()
        sub == "Display" -> Column(Modifier.fillMaxSize()) { CicRow("Night mode", listOf("Auto", "Day", "Night")[Ui.mode], true) { Ui.mode = (Ui.mode + 1) % 3 }; CicRow("Brightness", "70%", false) {}; CicRow("Split screen", "On", false) {} }
        sub == "Music library" -> MusicList(lib)
        sub == "Now playing" -> NowPlaying(lib)
        sub == "Select folder" -> Column(Modifier.fillMaxSize()) { CicRow("Choose music folder…", "", true) { lib.pickFolder() }; CicRow(lib.status, "", false) {} }
        sub == "Gauges" -> Gauges(sim)
        m == M.CAR -> Rows(carRows(sub, sim))
        else -> Rows(detail[sub] ?: listOf("No data" to ""))
    }
}

fun carRows(sub: String, s: Sim): List<Pair<String, String>> = when (sub) {
    "Vehicle status" -> listOf("Model" to "BMW 118i (F21)", "Engine" to "1.6 l turbo, 170 hp", "Odometer" to "%.0f km".format(s.odo),
        "Fuel level" to "%.1f / 52 l".format(s.fuel), "Range" to "${s.range} km", "Oil temp" to "${s.oil} °C", "Coolant" to "${s.coolant} °C", "Doors / bonnet / boot" to "Closed")
    "Trip computer" -> listOf("Trip" to "%.1f km".format(s.trip), "Consumption Ø" to "%.1f l/100km".format(s.cons),
        "Speed Ø" to "${s.avg} km/h", "Range" to "${s.range} km", "Time" to "00:${"%02d".format((s.trip * 1.5).toInt() % 60)}")
    "Check Control" -> listOf("No Check Control messages" to "OK", "Tires" to "OK", "Brakes" to "OK", "Engine oil" to "OK")
    "Service" -> listOf("Engine oil" to "in 9,800 km", "Front brake pads" to "in 14,000 km", "Rear brake pads" to "in 22,000 km", "Vehicle check" to "in 12 months", "Brake fluid" to "in 8 months")
    "Tire pressure" -> listOf("Front left" to "${s.tires[0]} bar", "Front right" to "${s.tires[1]} bar", "Rear left" to "${s.tires[2]} bar", "Rear right" to "${s.tires[3]} bar", "Status" to "Pressures OK")
    else -> emptyList()
}

@Composable
fun Rows(r: List<Pair<String, String>>) {
    var sel by remember(r.size) { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) { r.forEachIndexed { i, (a, b) -> CicRow(a, b, i == sel) { sel = i } } }
}

@Composable
fun CicRow(label: String, value: String, selected: Boolean, onClick: () -> Unit) {
    val h = LocalHapticFeedback.current
    Column {
        Row(Modifier.fillMaxWidth().height(38.dp).background(if (selected) Sel else Brush.verticalGradient(listOf(Color(0xFF0B0B0B), Color(0xFF0B0B0B))))
            .clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); onClick() }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = if (selected) Color.White else Color(0xFFE0E0E0), fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text(value, color = if (selected) Color.White else Accent, fontSize = 14.sp)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF262626)))
    }
}

@Composable
fun Gauges(sim: Sim) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Dial("km/h", sim.speed.toFloat(), 220f)
        Dial("rpm x100", sim.rpm / 100f, 70f)
    }
}

@Composable
fun Dial(unit: String, v: Float, max: Float) {
    Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val st = Stroke(14f, cap = StrokeCap.Round)
            drawArc(Color(0xFF2A3A4C), 135f, 270f, false, style = st)
            drawArc(Accent, 135f, 270f * (v / max).coerceIn(0f, 1f), false, style = st)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${v.toInt()}", color = Txt, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text(unit, color = Dim, fontSize = 13.sp)
        }
    }
}

@Composable
fun MapView(sim: Sim) {
    Canvas(Modifier.fillMaxSize().background(Color(0xFF1E2A1E))) {
        val w = size.width; val h = size.height
        for (i in 1..8) { drawLine(Color(0xFF3A4A3A), Offset(w * i / 9, 0f), Offset(w * i / 9 + 40f, h), 3f) }
        for (i in 1..5) { drawLine(Color(0xFF3A4A3A), Offset(0f, h * i / 6), Offset(w, h * i / 6 - 30f), 3f) }
        drawLine(Color(0xFFE9B64A), Offset(0f, h * 0.7f), Offset(w, h * 0.3f), 10f)
        val p = Path().apply { moveTo(w * 0.5f, h * 0.8f); lineTo(w * 0.5f, h * 0.5f); lineTo(w * 0.75f, h * 0.35f); lineTo(w * 0.9f, h * 0.2f) }
        drawPath(p, Accent, style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val c = Offset(w * 0.5f, h * 0.8f)
        drawPath(Path().apply { moveTo(c.x, c.y - 26f); lineTo(c.x + 18f, c.y + 18f); lineTo(c.x, c.y + 8f); lineTo(c.x - 18f, c.y + 18f); close() }, Color.White)
    }
}

@Composable
fun CicMenu(selected: M, sim: Sim, onMove: (M) -> Unit, onOpen: (M) -> Unit) {
    val h = LocalHapticFeedback.current
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxHeight(0.62f).aspectRatio(1f).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF454545), Color(0xFF0C0C0C))))
                .border(3.dp, Brush.verticalGradient(listOf(Color(0xFF9A9A9A), Color(0xFF1E1E1E))), CircleShape), contentAlignment = Alignment.Center) {
                Crossfade(selected, label = "icon") { m -> Icon(m.icon, null, tint = Color(0xFFE6E6E6), modifier = Modifier.size(52.dp)) }
                Box(Modifier.fillMaxWidth().fillMaxHeight(0.5f).align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent))))
            }
        }
        Column(Modifier.weight(1.25f).fillMaxHeight()) {
            M.values().forEach { m ->
                val s = m == selected
                val a by animateFloatAsState(if (s) 1f else 0f, tween(160), label = "sel")
                Box(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF0B0B0B)).clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); if (s) onOpen(m) else onMove(m) }) {
                    Box(Modifier.matchParentSize().alpha(a).background(Sel))
                    Text(m.label, color = if (s) Color.White else Color(0xFFE0E0E0), fontSize = 15.sp,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF262626)))
            }
        }
    }
}

class MusicLib(val ctx: Context) {
    val tracks = mutableStateListOf<Pair<String, Uri>>()
    var current by mutableStateOf(-1)
    var playing by mutableStateOf(false)
    var status by mutableStateOf("No folder selected")
    var pickFolder: () -> Unit = {}
    private var mp: MediaPlayer? = null
    private val prefs = ctx.getSharedPreferences("idrive", Context.MODE_PRIVATE)

    fun saved(): Uri? = prefs.getString("folder", null)?.let { Uri.parse(it) }

    fun setFolder(uri: Uri) {
        try { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) {}
        prefs.edit().putString("folder", uri.toString()).apply()
        scan(uri)
    }

    fun scan(uri: Uri) {
        status = "Scanning…"
        Thread {
            val out = mutableListOf<Pair<String, Uri>>()
            fun walk(d: DocumentFile) {
                d.listFiles().forEach { f ->
                    if (f.isDirectory) walk(f)
                    else if (f.type?.startsWith("audio/") == true) out.add((f.name ?: "Track").substringBeforeLast('.') to f.uri)
                }
            }
            try { DocumentFile.fromTreeUri(ctx, uri)?.let { walk(it) } } catch (e: Exception) {}
            out.sortBy { it.first.lowercase() }
            Handler(Looper.getMainLooper()).post { tracks.clear(); tracks.addAll(out); status = "${out.size} tracks" }
        }.start()
    }

    fun play(i: Int) {
        if (i !in tracks.indices) return
        mp?.release(); current = i
        try {
            mp = MediaPlayer().apply {
                setDataSource(ctx, tracks[i].second)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { next() }
                prepareAsync()
            }
            playing = true
        } catch (e: Exception) { playing = false; status = "Cannot play file" }
    }

    fun toggle() {
        val p = mp
        if (p == null) play(if (current < 0) 0 else current)
        else if (p.isPlaying) { p.pause(); playing = false } else { p.start(); playing = true }
    }
    fun next() { if (tracks.isNotEmpty()) play((current + 1) % tracks.size) }
    fun prev() { if (tracks.isNotEmpty()) play((current - 1 + tracks.size) % tracks.size) }
    fun release() { mp?.release(); mp = null }
}

@Composable
fun MusicList(lib: MusicLib) {
    if (lib.tracks.isEmpty()) Column(Modifier.fillMaxSize()) { CicRow(lib.status, "", false) {}; CicRow("Go to 'Select folder' to add music", "", false) {} }
    else LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(lib.tracks) { i, t -> CicRow(t.first, if (i == lib.current && lib.playing) "▶" else "", i == lib.current) { lib.play(i) } }
    }
}

@Composable
fun NowPlaying(lib: MusicLib) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (lib.current >= 0) lib.tracks[lib.current].first else "No track", color = Txt, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2)
        Text(if (lib.playing) "Playing" else "Paused", color = Accent, fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Key("◀◀") { lib.prev() }; Key(if (lib.playing) "II" else "▶") { lib.toggle() }; Key("▶▶") { lib.next() }
        }
    }
}

@Composable
fun OsmMap() {
    AndroidView(factory = { c ->
        Configuration.getInstance().apply {
            userAgentValue = c.packageName
            osmdroidBasePath = c.cacheDir
            osmdroidTileCache = File(c.cacheDir, "tiles")
        }
        OsmView(c).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            overlayManager.tilesOverlay.setColorFilter(TilesOverlay.INVERT_COLORS)
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(51.5074, -0.1278))
        }
    }, modifier = Modifier.fillMaxSize(), onRelease = { it.onDetach() })
}

object Ui { var mode by mutableStateOf(0) }

@Composable
fun BootScreen() {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val a by animateFloatAsState(if (go) 1f else 0f, tween(900), label = "a")
    val wd by animateFloatAsState(if (go) 1f else 0f, tween(1600), label = "w")
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("iDrive", color = Color.White.copy(alpha = a), fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.width(200.dp * wd).height(3.dp).background(Sel))
        }
    }
}
