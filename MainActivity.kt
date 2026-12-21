package com.kkgamex

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val Bg = Color(0xFF090B12)
private val Panel = Color(0xFF141925)
private val Panel2 = Color(0xFF1B2331)
private val Cyan = Color(0xFF00E5FF)
private val Pink = Color(0xFFFF3CAC)
private val Green = Color(0xFF9DFF00)
private val Purple = Color(0xFF9B7BFF)
private val Muted = Color(0xFF929BAD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KKGameApp(this) }
    }
}

data class DeviceStats(val ramUsed: Long, val ramTotal: Long, val battery: Int, val temp: String, val thermal: String)

private fun readStats(context: Context): DeviceStats {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    val total = mi.totalMem / (1024 * 1024)
    val avail = mi.availMem / (1024 * 1024)
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    val batteryTemp = runCatching {
        val i = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val t = i?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        if (t > 0) String.format(Locale.US, "%.1f°C", t / 10f) else "ไม่พร้อมใช้งาน"
    }.getOrDefault("ไม่พร้อมใช้งาน")
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val thermal = if (Build.VERSION.SDK_INT >= 29) {
        when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "ปกติ"
            PowerManager.THERMAL_STATUS_LIGHT -> "อุ่นเล็กน้อย"
            PowerManager.THERMAL_STATUS_MODERATE -> "อุ่น"
            PowerManager.THERMAL_STATUS_SEVERE -> "ร้อนมาก"
            PowerManager.THERMAL_STATUS_CRITICAL -> "วิกฤต"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "ฉุกเฉิน"
            else -> "ไม่ทราบ"
        }
    } else "Android รุ่นนี้ไม่รองรับ"
    return DeviceStats((total - avail).coerceAtLeast(0), total, level, batteryTemp, thermal)
}

@Composable
fun KKGameApp(context: Context) {
    var page by remember { mutableStateOf("Dashboard") }
    var stats by remember { mutableStateOf(readStats(context)) }
    var games by remember { mutableStateOf(loadGames(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            stats = readStats(context)
            games = loadGames(context)
            delay(2500)
        }
    }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Cyan, secondary = Pink,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = Bg, contentColor = Color.White) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(
                containerColor = Color(0xFF0E121B),
                header = {
                    Box(Modifier.padding(vertical = 20.dp).size(42.dp).background(
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Cyan, Pink)),
                        shape = RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Bolt, null, tint = Bg)
                    }
                }
            ) {
                val entries = listOf(
                    Triple("Dashboard", Icons.Default.Dashboard, "หน้าแรก"),
                    Triple("Game Center", Icons.Default.SportsEsports, "เกม"),
                    Triple("Performance", Icons.Default.QueryStats, "ประสิทธิภาพ"),
                    Triple("Settings", Icons.Default.Settings, "ตั้งค่า")
                )
                entries.forEach { (key, icon, label) ->
                    NavigationRailItem(
                        selected = page == key,
                        onClick = { page = key },
                        icon = { Icon(icon, null) },
                        label = { Text(label, fontSize = 9.sp) },
                        alwaysShowLabel = true,
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = Cyan, selectedTextColor = Cyan,
                            indicatorColor = Color(0xFF17313A),
                            unselectedIconColor = Muted, unselectedTextColor = Muted
                        )
                    )
                }
            }
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("KK GAME X", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("GAMING PERFORMANCE CENTER", color = Cyan, fontSize = 9.sp, letterSpacing = 1.5.sp)
                    }
                    Box(Modifier.size(9.dp).background(Green, CircleShape))
                }
                when (page) {
                    "Dashboard" -> Dashboard(stats, games.size)
                    "Game Center" -> GameCenter(context, games)
                    "Performance" -> Performance(stats)
                    else -> SettingsPage()
                }
            }
        }
        }
    }
}

data class GameInfo(val name: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

private fun loadGames(context: Context): List<GameInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return runCatching {
        pm.queryIntentActivities(intent, 0)
            .mapNotNull { r ->
                val ai = r.activityInfo.applicationInfo
                val label = r.loadLabel(pm).toString()
                if (ai.packageName == context.packageName) null
                else GameInfo(label, ai.packageName, r.loadIcon(pm))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.name.lowercase() }
    }.getOrDefault(emptyList())
}

@Composable
private fun Dashboard(s: DeviceStats, gameCount: Int) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column {
                Text("SYSTEM OVERVIEW", color = Muted, fontSize = 11.sp, letterSpacing = 1.4.sp)
                Text("พร้อมลุยเกมหรือยัง?", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("RAM USED", "${s.ramUsed} MB", "${s.ramTotal} MB total", Cyan, Modifier.weight(1f))
                StatCard("BATTERY", "${s.battery}%", "ระดับแบตเตอรี่", Pink, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("BATTERY TEMP", s.temp, "อุณหภูมิแบตเตอรี่", Green, Modifier.weight(1f))
                StatCard("THERMAL", s.thermal, "สถานะระบบ", Purple, Modifier.weight(1f))
            }
        }
        item {
            SectionTitle("LIVE MONITOR")
            PanelCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("External Game FPS", color = Muted, fontSize = 12.sp)
                        Text("ยังไม่มีแหล่งข้อมูล FPS", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("ไม่แสดงตัวเลขจำลอง", color = Green, fontSize = 11.sp)
                    }
                    Icon(Icons.Default.Speed, null, tint = Cyan, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(12.dp))
                Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                    val colors = listOf(Cyan, Pink, Purple)
                    val points = listOf(.68f, .42f, .56f, .30f, .47f, .25f, .40f, .18f, .34f)
                    val path = androidx.compose.ui.graphics.Path()
                    points.forEachIndexed { i, v ->
                        val x = size.width * i / (points.size - 1)
                        val y = size.height * v
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, colors.first(), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                Text("กราฟตัวอย่าง UI เท่านั้น • ยังไม่ใช่ข้อมูล FPS จริง", color = Muted, fontSize = 10.sp)
            }
        }
        item {
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SportsEsports, null, tint = Cyan)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Game Center", fontWeight = FontWeight.Bold)
                        Text("$gameCount แอปที่เปิดใช้งานได้", color = Muted, fontSize = 11.sp)
                    }
                    Text("PHASE 1", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GameCenter(context: Context, games: List<GameInfo>) {
    Column(Modifier.fillMaxSize()) {
        Text("GAME CENTER", color = Muted, fontSize = 11.sp, letterSpacing = 1.4.sp)
        Text("คลังเกมและแอป", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("${games.size} แอปที่เปิดใช้งานได้", color = Cyan, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(games, key = { it.packageName }) { game ->
                Row(
                    Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp))
                        .clickable {
                            context.packageManager.getLaunchIntentForPackage(game.packageName)?.let(context::startActivity)
                        }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { android.widget.ImageView(it).apply { setImageDrawable(game.icon) } },
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(game.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(game.packageName, color = Muted, fontSize = 9.sp, maxLines = 1)
                    }
                    Icon(Icons.Default.PlayArrow, null, tint = Green)
                }
            }
        }
    }
}

@Composable
private fun Performance(s: DeviceStats) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Text("PERFORMANCE", color = Muted, fontSize = 11.sp, letterSpacing = 1.4.sp)
            Text("สถานะอุปกรณ์", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        item { StatCard("RAM IN USE", "${s.ramUsed} MB", "จาก ${s.ramTotal} MB", Cyan, Modifier.fillMaxWidth()) }
        item { StatCard("BATTERY", "${s.battery}%", "Battery level", Pink, Modifier.fillMaxWidth()) }
        item { StatCard("BATTERY TEMPERATURE", s.temp, "อ่านจาก Android battery intent", Green, Modifier.fillMaxWidth()) }
        item { StatCard("THERMAL STATUS", s.thermal, "PowerManager thermal status", Purple, Modifier.fillMaxWidth()) }
        item {
            PanelCard {
                Text("FPS / FRAME TIME", color = Cyan, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Phase 1 ยังไม่อ่าน FPS ของเกมอื่นโดยตรง", fontWeight = FontWeight.SemiBold)
                Text("Android ไม่เปิด API สาธารณะทั่วไปให้แอปภายนอกอ่าน FPS ของทุกเกม เราจะเพิ่มแหล่งข้อมูลที่รองรับใน Phase 2 โดยไม่สร้างตัวเลขปลอม", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingsPage() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("SETTINGS", color = Muted, fontSize = 11.sp, letterSpacing = 1.4.sp)
        Text("ตั้งค่าแอป", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        PanelCard {
            Text("KK Game x", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Custom Gaming RGB • Side Navigation", color = Cyan, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("Version 1.0.0 • Phase 1", color = Muted, fontSize = 11.sp)
        }
        PanelCard {
            Text("ความเป็นส่วนตัว", fontWeight = FontWeight.Bold)
            Text("แอปอ่านข้อมูล RAM, แบตเตอรี่ และสถานะความร้อนจาก Android และแสดงรายการแอปที่เปิดใช้งานได้ ไม่มีการส่งข้อมูลออกจากเครื่อง", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp,
        modifier = Modifier.padding(bottom = 8.dp, top = 4.dp))
}

@Composable
private fun StatCard(title: String, value: String, sub: String, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(13.dp).animateContentSize()) {
        Text(title, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
        Spacer(Modifier.height(8.dp))
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(sub, color = Muted, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(14.dp), content = content)
}
