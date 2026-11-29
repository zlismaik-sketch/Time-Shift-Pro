package com.timeshiftpro.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import java.util.Locale

private val Bg = Color(0xFF090B10)
private val Panel = Color(0xFF171B24)
private val Panel2 = Color(0xFF202633)
private val Blue = Color(0xFF2788FF)
private val Muted = Color(0xFF9AA5B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val player = ExoPlayer.Builder(this).build()
        setContent { TimeShiftApp(player) }
    }
    override fun onDestroy() { super.onDestroy() }
}

@Composable
private fun TimeShiftApp(player: ExoPlayer) {
    var page by remember { mutableStateOf(0) }
    var delayMs by remember { mutableLongStateOf(0L) }
    var status by remember { mutableStateOf("لا يوجد مصدر صوتي") }
    var currentName by remember { mutableStateOf("لم يتم اختيار ملف") }
    var isPlaying by remember { mutableStateOf(false) }
    var syncMode by remember { mutableStateOf("تلقائي") }
    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var library by remember { mutableStateOf(listOf<String>()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                sourceUri = uri
                contentName(uri)?.let { currentName = it; library = (library + it).distinct() }
                player.setMediaItem(MediaItem.fromUri(uri)); player.prepare()
                status = "تم تحميل المصدر — جاهز للتشغيل"
            } catch (_: Exception) { status = "تعذر فتح الملف" }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Bg, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Bg).padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("TIME SHIFT PRO", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    Text("المزامنة والتحكم بالتوقيت", color = Muted, fontSize = 11.sp)
                }
                Surface(color = Color(0xFF123321), shape = RoundedCornerShape(30.dp)) { Text("مجاني", Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = Color(0xFF64D99A), fontSize = 12.sp) }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavChip("الرئيسية", page == 0) { page = 0 }
                NavChip("التأخير", page == 1) { page = 1 }
                NavChip("المكتبات", page == 2) { page = 2 }
            }
            Spacer(Modifier.height(18.dp))
            when (page) {
                0 -> HomePage(status, currentName, syncMode, { syncMode = it }, { picker.launch(arrayOf("audio/*", "application/vnd.apple.mpegurl", "text/plain")) }, { 
                    if (sourceUri == null) status = "أضف مصدراً صوتياً أولاً" else {
                        // Automatic matching requires a reference signal and microphone capture; never report a match without analysis.
                        status = "جاهز للتحليل — يلزم تفعيل الميكروفون ووجود مرجع صوتي متزامن"
                    }
                }, isPlaying, { if (sourceUri != null) { if (player.isPlaying) player.pause() else player.play(); isPlaying = player.isPlaying } }, { player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)); }, { player.seekTo(player.currentPosition + 10_000) })
                1 -> DelayPage(delayMs, { delayMs += it }, { delayMs -= it }, { delayMs = 0L })
                else -> LibraryPage(library, { picker.launch(arrayOf("audio/*", "application/vnd.apple.mpegurl", "text/plain")) }, { name -> currentName = name })
            }
            Spacer(Modifier.weight(1f))
            Text("TIME SHIFT PRO  •  الإصدار 1.0", Modifier.fillMaxWidth().padding(bottom = 12.dp), color = Color(0xFF596273), fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable private fun NavChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(modifier = Modifier.clickable { onClick() }, color = if (selected) Blue.copy(alpha = .20f) else Panel, shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Blue else Color.Transparent)) {
        Text(label, Modifier.padding(horizontal = 17.dp, vertical = 11.dp), color = if (selected) Color.White else Muted, fontSize = 13.sp)
    }
}

@Composable private fun HomePage(status: String, file: String, mode: String, onMode: (String)->Unit, onAdd:()->Unit, onSync:()->Unit, playing:Boolean, onPlay:()->Unit, onBack:()->Unit, onForward:()->Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(12.dp))
        Text("اضغط لبدء المزامنة", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Surface(color = Panel2, shape = RoundedCornerShape(30.dp)) { Text(status, Modifier.padding(horizontal = 15.dp, vertical = 9.dp), color = Blue, fontSize = 12.sp) }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(210.dp).background(Color(0xFF111722), CircleShape).padding(15.dp).background(Color(0xFF252D3A), CircleShape).clickable { onSync() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Fingerprint, null, tint = Color.White, modifier = Modifier.size(108.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(file, color = Muted, fontSize = 12.sp, maxLines = 1)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("وضع المزامنة", color = Muted, fontSize = 12.sp)
            FilterChip(selected = mode == "تلقائي", onClick = { onMode("تلقائي") }, label = { Text("تلقائي") })
            FilterChip(selected = mode == "يدوي", onClick = { onMode("يدوي") }, label = { Text("يدوي") })
        }
        Button(onClick = onSync, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("بدء المزامنة") }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            PlayerButton(Icons.Default.SkipPrevious, "السابق", onBack)
            PlayerButton(Icons.Default.FolderOpen, "إضافة", onAdd)
            PlayerButton(Icons.Default.PlayArrow.let { if (playing) Icons.Default.Pause else it }, if (playing) "إيقاف" else "تشغيل", onPlay, true)
            PlayerButton(Icons.Default.SkipNext, "التالي", onForward)
            PlayerButton(Icons.Default.Tune, "التأخير") { }
        }
    }
}

@Composable private fun PlayerButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick:()->Unit, prominent:Boolean=false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }.padding(3.dp)) {
        Surface(color = if (prominent) Blue else Panel2, shape = CircleShape, modifier = Modifier.size(if (prominent) 56.dp else 44.dp)) { Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White) } }
        Spacer(Modifier.height(5.dp)); Text(label, color = Muted, fontSize = 10.sp)
    }
}

@Composable private fun DelayPage(value: Long, plus:(Long)->Unit, minus:(Long)->Unit, reset:()->Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("التأخير والضبط", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("التأخير المباشر", color = Muted)
                    Text(String.format(Locale.US, "%+.2f ث", value / 1000.0), color = Blue, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                    Text("قيمة موجبة: تأخير  •  قيمة سالبة: تقديم", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp)); OutlinedButton(onClick = reset) { Text("إعادة ضبط") }
                }
            }
        }
        item { Text("شريط التأخير والضبط الدقيق", color = Color.White, fontWeight = FontWeight.Bold) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(250L to "0.25 ثانية", 1000L to "1 ثانية", 10000L to "10 ثوانٍ").forEach { (step, label) ->
                        Text(label, color = Muted, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { minus(step) }, modifier = Modifier.weight(1f)) { Text("−") }
                            OutlinedButton(onClick = { plus(step) }, modifier = Modifier.weight(1f)) { Text("+") }
                        }
                    }
                }
            }
        }
        item { Text("المزامنة اليدوية", color = Color.White, fontWeight = FontWeight.Bold) }
        item { Text("استخدم أزرار التقديم والتأخير لضبط التوقيت تدريجياً. ستتم إضافة ربط قيمة التأخير بمسار الصوت في مرحلة محرك التشغيل.", color = Muted, fontSize = 12.sp) }
    }
}

@Composable private fun LibraryPage(items: List<String>, add:()->Unit, select:(String)->Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("المكتبات", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Button(onClick = add) { Icon(Icons.Default.Add, null); Text("إضافة") }
        }
        Spacer(Modifier.height(10.dp))
        Text("أضف ملفات صوتية أو قوائم تشغيل من جهازك", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) Text("لا توجد مكتبات بعد", color = Muted, modifier = Modifier.fillMaxWidth().padding(35.dp), textAlign = TextAlign.Center)
        items.forEach { name ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { select(name) }, colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.LibraryMusic, null, tint = Blue); Spacer(Modifier.width(12.dp)); Text(name, color = Color.White) }
            }
        }
    }
}

private fun contentName(uri: Uri): String? = uri.lastPathSegment?.substringAfterLast('/') ?: uri.toString().substringAfterLast('/')
