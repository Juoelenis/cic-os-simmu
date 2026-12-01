package com.example.idrive

import android.os.Bundle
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
    MM("Multimedia", Icons.Default.PlayArrow, listOf("CD/Multimedia", "Bluetooth audio", "USB / Apps")),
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
    var menu by remember { mutableStateOf(M.MM) }
    var sub by remember { mutableStateOf(0) }
    var home by remember { mutableStateOf(true) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val w = if (maxWidth / maxHeight > 8f / 3f) maxHeight * (8f / 3f) else maxWidth
        Box(Modifier.width(w).height(w * (3f / 8f)).clip(RoundedCornerShape(12.dp))
            .border(2.dp, Color(0xFF2A2A2A), RoundedCornerShape(12.dp)).background(Bg).drawBehind { swirl() }) {
            Column(Modifier.fillMaxSize()) {
                TopBar(sim, if (home) "Main menu" else menu.label)
                if (home) Box(Modifier.weight(1f).fillMaxWidth()) { CicMenu(menu, sim, { menu = it }) { menu = it; sub = 0; home = false } }
                else Row(Modifier.weight(1f).fillMaxWidth()) {
                    Column(Modifier.width(220.dp).fillMaxHeight().padding(6.dp)) {
                        Item("◀  Main menu", false) { home = true }
                        menu.subs.forEachIndexed { i, n -> Item(n, i == sub) { sub = i } }
                    }
                    Box(Modifier.weight(1f).fillMaxHeight().padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Panel)) {
                        Content(menu, menu.subs[sub], sim)
                    }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Key("MENU") { home = true }
            Key("BACK") { home = true }
            Key("▲") { if (home) menu = M.values()[(menu.ordinal + M.values().size - 1) % M.values().size] else sub = (sub + menu.subs.size - 1) % menu.subs.size }
            Key("▼") { if (home) menu = M.values()[(menu.ordinal + 1) % M.values().size] else sub = (sub + 1) % menu.subs.size }
            Key("OK") { if (home) { sub = 0; home = false } }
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
    Box(Modifier.height(30.dp).width(64.dp).clip(RoundedCornerShape(15.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF151515))))
        .border(1.dp, Color(0xFF555555), RoundedCornerShape(15.dp)).clickable { onClick() }, contentAlignment = Alignment.Center) {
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
    Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(44.dp).clip(RoundedCornerShape(4.dp))
        .background(if (sel) Sel else Brush.verticalGradient(listOf(Panel, Panel)))
        .clickable { onClick() }.padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
        Text(label, color = Txt, fontSize = 16.sp)
    }
}

@Composable
fun Content(m: M, sub: String, sim: Sim) {
    when {
        sub == "Map" -> MapView(sim)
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
    Column(Modifier.fillMaxSize().padding(10.dp)) {
        r.forEach { (a, b) ->
            Row(Modifier.fillMaxWidth().height(42.dp).border(0.5.dp, Color(0xFF2A3A4C)).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(a, color = Txt, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(b, color = Accent, fontSize = 16.sp)
            }
        }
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
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxHeight(0.62f).aspectRatio(1f).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFF454545), Color(0xFF0C0C0C))))
                .border(3.dp, Brush.verticalGradient(listOf(Color(0xFF9A9A9A), Color(0xFF1E1E1E))), CircleShape), contentAlignment = Alignment.Center) {
                Icon(selected.icon, null, tint = Color(0xFFE6E6E6), modifier = Modifier.fillMaxSize(0.45f))
            }
        }
        Column(Modifier.weight(1.25f).fillMaxHeight()) {
            M.values().forEach { m ->
                val s = m == selected
                Box(Modifier.fillMaxWidth().weight(1f)
                    .background(if (s) Sel else Brush.verticalGradient(listOf(Color(0xFF0B0B0B), Color(0xFF0B0B0B))))
                    .clickable { if (s) onOpen(m) else onMove(m) }.padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
                    Text(m.label, color = if (s) Color.White else Color(0xFFE0E0E0), fontSize = 15.sp)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF262626)))
            }
        }
    }
}
