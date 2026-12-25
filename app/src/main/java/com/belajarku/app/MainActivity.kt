package com.belajarku.app

import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

private val Ink = Color(0xFF171717)
private val Paper = Color(0xFFF7F7F5)
private val Line = Color(0xFFD5D5D2)
private val Muted = Color(0xFF626262)
private fun newId() = UUID.randomUUID().toString()
private fun now() = LocalDate.now().toString()

data class Record(
    val id: String = newId(), val kind: String = "", val name: String = "",
    val date: String = now(), val category: String = "", val teacher: String = "",
    val minutes: Int = 0, val text: String = "", val mood: String = "",
    val priority: String = "Medium", val status: String = "To Do",
    val favorite: Boolean = false
) {
    fun json() = JSONObject().apply {
        put("id", id); put("kind", kind); put("name", name); put("date", date)
        put("category", category); put("teacher", teacher); put("minutes", minutes)
        put("text", text); put("mood", mood); put("priority", priority)
        put("status", status); put("favorite", favorite)
    }
    companion object {
        fun from(o: JSONObject) = Record(
            o.optString("id", newId()), o.optString("kind"), o.optString("name"),
            o.optString("date", now()), o.optString("category"), o.optString("teacher"),
            o.optInt("minutes"), o.optString("text"), o.optString("mood"),
            o.optString("priority", "Medium"), o.optString("status", "To Do"),
            o.optBoolean("favorite")
        )
    }
}

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("belajarku", Context.MODE_PRIVATE)
    val records = mutableStateListOf<Record>()
    var indonesian by mutableStateOf(prefs.getBoolean("id", false))
    var goal by mutableIntStateOf(prefs.getInt("goal", 60))
    var sunday by mutableStateOf(prefs.getBoolean("sunday", true))
    var dayOff by mutableStateOf(prefs.getString("dayOff", "") ?: "")
    var timerStart by mutableLongStateOf(prefs.getLong("timerStart", 0))
    var timerElapsed by mutableLongStateOf(prefs.getLong("timerElapsed", 0))
    init {
        runCatching {
            val a = JSONArray(prefs.getString("records", "[]"))
            for (i in 0 until a.length()) records.add(Record.from(a.getJSONObject(i)))
        }
    }
    fun save() {
        val a = JSONArray()
        records.forEach { a.put(it.json()) }
        prefs.edit().putString("records", a.toString()).putBoolean("id", indonesian)
            .putInt("goal", goal).putBoolean("sunday", sunday).putString("dayOff", dayOff)
            .putLong("timerStart", timerStart).putLong("timerElapsed", timerElapsed).apply()
    }
    fun upsert(r: Record) {
        val index = records.indexOfFirst { it.id == r.id }
        if (index < 0) records.add(r) else records[index] = r
        save()
    }
    fun elapsed() = timerElapsed + if (timerStart > 0) System.currentTimeMillis() - timerStart else 0
    fun toggleTimer() {
        if (timerStart > 0) { timerElapsed = elapsed(); timerStart = 0 }
        else timerStart = System.currentTimeMillis()
        save()
    }
    fun stopTimer(): Int {
        val minutes = ((elapsed() + 59999) / 60000).toInt().coerceAtLeast(1)
        timerStart = 0; timerElapsed = 0; save()
        return minutes
    }
    fun t(en: String, ind: String) = if (indonesian) ind else en
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(applicationContext)
        window.statusBarColor = android.graphics.Color.rgb(247, 247, 245)
        window.navigationBarColor = android.graphics.Color.rgb(247, 247, 245)
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent { BelajarKu(store) }
    }
}

@Composable
fun BelajarKu(s: Store) {
    var page by remember { mutableStateOf("home") }
    var parent by remember { mutableStateOf("home") }
    var editing by remember { mutableStateOf<Record?>(null) }
    var kind by remember { mutableStateOf("") }
    var view by remember { mutableStateOf("list") }
    fun home() { page = "home"; view = "list" }
    fun openEditor(k: String, record: Record? = null) {
        parent = page; kind = k; editing = record ?: Record(kind = k, minutes = if (k == "study") 30 else 0); page = "edit"
    }
    fun back() { if (page == "edit") page = parent else home() }
    BackHandler(page != "home") { back() }
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Ink, onPrimary = Color.White, background = Paper,
        surface = Color.White, onSurface = Ink, outline = Line
    )) {
        Surface(Modifier.fillMaxSize(), color = Paper) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 20.dp)) {
                AnimatedContent(targetState = page, transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                }, label = "page") { current ->
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val title = when (current) {
                            "study" -> s.t("Learning Tracker", "Pelacak Belajar")
                            "journal" -> s.t("Daily Journal", "Jurnal Harian")
                            "tasks" -> s.t("To-Do", "Tugas")
                            "settings" -> s.t("Settings", "Pengaturan")
                            "edit" -> s.t("Edit entry", "Ubah catatan")
                            else -> "BelajarKu"
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (current == "home") Arrangement.Center else Arrangement.Start) {
                            if (current == "home") BookIcon(Modifier.size(32.dp), Ink)
                            else TextButton(onClick = { back() }) { Text("←", fontSize = 24.sp, color = Ink) }
                            Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp))
                            if (current == "home") {
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { page = "settings" }) { Text("⚙", fontSize = 23.sp, color = Ink) }
                            }
                        }
                        HorizontalDivider(color = Line)
                        when (current) {
                            "home" -> {
                                Spacer(Modifier.height(12.dp))
                                Text(s.t("Choose a feature", "Pilih fitur"), Modifier.fillMaxWidth(),
                                    fontSize = 27.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text(s.t("Your learning and daily life, organized.", "Belajar dan kegiatan harianmu."),
                                    Modifier.fillMaxWidth(), color = Muted, textAlign = TextAlign.Center)
                                MenuCard("book", s.t("Learning Tracker", "Pelacak Belajar"),
                                    s.t("Track your study sessions", "Catat sesi belajar")) { page = "study" }
                                MenuCard("journal", s.t("Daily Journal", "Jurnal Harian"),
                                    s.t("Write and reflect", "Tulis jurnal harian")) { view = "list"; page = "journal" }
                                MenuCard("tasks", "To-Do", s.t("Manage your tasks", "Kelola tugas")) {
                                    view = "list"; page = "tasks"
                                }
                            }
                            "study" -> StudyScreen(s, { minutes ->
                                openEditor("study")
                                if (minutes > 0) editing = editing?.copy(minutes = minutes)
                            }, { openEditor("study", it) })
                            "journal", "tasks" -> CollectionScreen(s, current, view, { view = it },
                                { openEditor(current) }, { openEditor(current, it) })
                            "settings" -> SettingsScreen(s)
                            "edit" -> editing?.let { r ->
                                Editor(s, r, { s.upsert(it); page = parent }, {
                                    s.records.removeAll { it.id == r.id }; s.save(); page = parent
                                }, { page = parent })
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BookIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * .08f, h * .18f)
            quadraticTo(w * .28f, h * .08f, w * .5f, h * .25f)
            quadraticTo(w * .72f, h * .08f, w * .92f, h * .18f)
            lineTo(w * .92f, h * .79f)
            quadraticTo(w * .72f, h * .71f, w * .5f, h * .9f)
            quadraticTo(w * .28f, h * .71f, w * .08f, h * .79f); close()
            moveTo(w * .5f, h * .25f); lineTo(w * .5f, h * .9f)
        }
        drawPath(p, color, style = Stroke(width = w * .055f))
    }
}

@Composable
fun MenuCard(icon: String, title: String, description: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(16.dp))
        .background(Color.White, RoundedCornerShape(16.dp)).clickable(onClick = click).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).background(Ink, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            if (icon == "book") BookIcon(Modifier.size(32.dp))
            else Text(if (icon == "journal") "▤" else "✓", color = Color.White, fontSize = 27.sp)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(description, color = Muted, fontSize = 13.sp)
        }
        Text("›", fontSize = 26.sp, color = Muted)
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp))
        .border(1.dp, Line, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun Action(label: String, primary: Boolean = true, click: () -> Unit) {
    if (primary) Button(onClick = click, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Ink)) {
        Text(label, Modifier.padding(4.dp))
    } else OutlinedButton(onClick = click, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)) { Text(label, color = Ink) }
}

@Composable
fun StudyScreen(s: Store, new: (Int) -> Unit, edit: (Record) -> Unit) {
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(s.timerStart) {
        while (s.timerStart > 0) { tick = System.currentTimeMillis(); delay(500) }
        tick = System.currentTimeMillis()
    }
    val todayMinutes = s.records.filter { it.kind == "study" && it.date == now() }.sumOf { it.minutes }
    val seconds = (s.timerElapsed + if (s.timerStart > 0) (tick - s.timerStart).coerceAtLeast(0) else 0) / 1000
    Panel {
        Text(s.t("Today's progress", "Progres hari ini"), color = Muted)
        Text("$todayMinutes / ${s.goal} min", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(progress = { (todayMinutes.toFloat() / s.goal).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(), color = Ink, trackColor = Paper)
    }
    if (s.timerStart > 0 || s.timerElapsed > 0) {
        Panel {
            Text("%02d:%02d".format(seconds / 60, seconds % 60), fontSize = 28.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Action(if (s.timerStart > 0) s.t("Pause", "Jeda") else s.t("Resume", "Lanjut"), false) { s.toggleTimer() }
            Action("Stop") { new(s.stopTimer()) }
        }
    } else Action(s.t("Start Timer", "Mulai Timer")) { s.toggleTimer() }
    Action(s.t("+ New Session", "+ Sesi Baru"), false) { new(0) }
    Action(if (s.dayOff == now()) s.t("Undo Day Off", "Batalkan Libur") else "Day Off", false) {
        s.dayOff = if (s.dayOff == now()) "" else now(); s.save()
    }
    Text(s.t("Weekly Progress", "Progres Mingguan"), fontSize = 20.sp, fontWeight = FontWeight.Bold)
    val today = LocalDate.now()
    val startDay = if (s.sunday) DayOfWeek.SUNDAY else DayOfWeek.MONDAY
    val start = today.minusDays(((today.dayOfWeek.value - startDay.value + 7) % 7).toLong())
    val days = (0..6).map { start.plusDays(it.toLong()) }
    val mins = days.map { d -> s.records.filter { it.kind == "study" && it.date == d.toString() }.sumOf { it.minutes } }
    Panel {
        Row(Modifier.fillMaxWidth().height(100.dp), verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceEvenly) {
            days.forEachIndexed { i, d ->
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(18.dp).height((4 + 68 * mins[i] / (mins.maxOrNull() ?: 1).coerceAtLeast(60)).dp)
                        .background(Ink, RoundedCornerShape(4.dp)))
                    Text(d.dayOfWeek.name.take(3), fontSize = 10.sp, color = Muted)
                }
            }
        }
        s.records.filter { it.kind == "study" && it.date in start.toString()..days.last().toString() }
            .forEach { if (it.text.isNotBlank()) Text("${it.name} · ${it.text}", fontSize = 13.sp, color = Muted) }
    }
    Text(s.t("History", "Riwayat"), fontSize = 20.sp, fontWeight = FontWeight.Bold)
    s.records.filter { it.kind == "study" }.sortedByDescending { it.date }.forEach {
        Box(Modifier.clickable { edit(it) }) {
            Panel { Text(it.name, fontWeight = FontWeight.Bold); Text("${it.date} · ${it.minutes} min", color = Muted) }
        }
    }
}

@Composable
fun DateChoice(s: Store, label: String, value: String, maxToday: Boolean = false, onChange: (String) -> Unit) {
    val context = LocalContext.current
    var date by remember(value) { mutableStateOf(runCatching { LocalDate.parse(value) }.getOrDefault(LocalDate.now())) }
    Action("$label · $value", false) {
        val dialog = DatePickerDialog(context, { _, y, m, d ->
            date = LocalDate.of(y, m + 1, d); onChange(date.toString())
        }, date.year, date.monthValue - 1, date.dayOfMonth)
        if (maxToday) dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }
}

@Composable
fun Choice(s: Store, label: String, value: String, options: List<String>, onChange: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    fun display(v: String) = when (v) {
        "Low" -> s.t(v, "Rendah")
        "Medium" -> s.t(v, "Sedang")
        "High" -> s.t(v, "Tinggi")
        "To Do" -> s.t(v, "Belum Mulai")
        "In Progress" -> s.t(v, "Sedang Dikerjakan")
        "Completed" -> s.t(v, "Selesai")
        else -> v
    }
    Action("$label · ${display(value)}  ▾", false) { show = true }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = {
        Text(label, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
    }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { item ->
                if (item == value) Action(display(item)) { onChange(item); show = false }
                else Action(display(item), false) { onChange(item); show = false }
            }
        }
    }, confirmButton = { TextButton(onClick = { show = false }) { Text(s.t("Close", "Tutup"), color = Ink) } },
        containerColor = Paper)
}

@Composable
fun CollectionScreen(s: Store, kind: String, view: String, setView: (String) -> Unit,
                     new: () -> Unit, edit: (Record) -> Unit) {
    val journal = kind == "journal"
    var query by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(now()) }
    var favorites by remember { mutableStateOf(false) }
    val items = s.records.filter {
        it.kind == kind && (it.name + " " + it.text).contains(query, ignoreCase = true) &&
            (view != "calendar" || it.date == date) && (!favorites || it.favorite)
    }.sortedByDescending { it.date }
    Action(if (journal) s.t("+ Write Entry", "+ Tulis Jurnal") else s.t("+ New Task", "+ Tugas Baru")) { new() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("list", "calendar").forEach {
            val label = if (it == "list") s.t("List", "Daftar") else s.t("Calendar", "Kalender")
            Box(Modifier.weight(1f)) { Action(label, view == it) { setView(it) } }
        }
    }
    if (view == "calendar") DateChoice(s, s.t("Select date", "Pilih tanggal"), date, journal) { date = it }
    OutlinedTextField(value = query, onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(s.t("Search", "Cari")) })
    if (journal) Action(if (favorites) s.t("All entries", "Semua jurnal") else s.t("Favorites", "Favorit"), false) {
        favorites = !favorites
    }
    if (items.isEmpty()) Text(s.t("No entries yet.", "Belum ada catatan."), color = Muted)
    val groups = if (journal) listOf(items) else listOf(items.filter { it.status != "Completed" }, items.filter { it.status == "Completed" })
    groups.forEachIndexed { index, group ->
        if (!journal) Text(if (index == 0) s.t("Active Tasks", "Tugas Aktif") else s.t("Completed", "Selesai"),
            fontWeight = FontWeight.Bold, fontSize = 19.sp)
        group.forEach { r ->
            Box(Modifier.clickable { edit(r) }) {
                Panel {
                    Text(r.name.ifBlank { r.date } + if (r.favorite) " ★" else "", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(r.date + " · " + if (journal) r.mood else r.priority + " · " + r.status, color = Muted)
                    if (r.text.isNotBlank()) Text(r.text.take(100), color = Muted, fontSize = 14.sp)
                    if (!journal) TextButton(onClick = {
                        s.upsert(r.copy(status = if (r.status == "Completed") "To Do" else "Completed"))
                    }) { Text(if (r.status == "Completed") s.t("Reopen", "Buka kembali") else s.t("Complete", "Selesaikan"), color = Ink) }
                }
            }
        }
    }
}

@Composable
fun Editor(s: Store, initial: Record, save: (Record) -> Unit, delete: () -> Unit, cancel: () -> Unit) {
    var r by remember(initial.id) { mutableStateOf(initial) }
    var confirmDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var structured by remember { mutableStateOf(false) }
    val existing = s.records.any { it.id == initial.id }
    val journal = r.kind == "journal"
    val study = r.kind == "study"
    Text(if (existing) s.t("Edit entry", "Ubah catatan") else s.t("New entry", "Catatan baru"),
        fontSize = 20.sp, fontWeight = FontWeight.Bold)
    if (journal) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) { Action(s.t("Simple", "Sederhana"), !structured) { structured = false } }
        Box(Modifier.weight(1f)) { Action(s.t("Structured", "Terstruktur"), structured) { structured = true } }
    }
    OutlinedTextField(r.name, { r = r.copy(name = it) }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(if (journal) s.t("Title (optional)", "Judul (opsional)") else if (study) s.t("Study material", "Materi belajar") else s.t("Task name", "Nama tugas")) })
    DateChoice(s, s.t("Date", "Tanggal"), r.date, study || journal) { r = r.copy(date = it) }
    if (study) {
        val teachers = s.records.filter { it.kind == "study" }.map { it.teacher }.filter { it.isNotBlank() }.distinct()
        if (teachers.isNotEmpty()) Choice(s, s.t("Teacher", "Pengajar"), r.teacher, listOf("") + teachers) { r = r.copy(teacher = it) }
        OutlinedTextField(r.teacher, { r = r.copy(teacher = it) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(s.t("Teacher", "Pengajar")) })
        Choice(s, s.t("Duration", "Durasi"), "${r.minutes.coerceAtLeast(1)} min",
            listOf("15 min", "30 min", "45 min", "60 min", "90 min", "120 min")) { r = r.copy(minutes = it.substringBefore(" ").toInt()) }
        OutlinedTextField(if (r.minutes == 0) "" else r.minutes.toString(), {
            r = r.copy(minutes = it.toIntOrNull()?.coerceIn(0, 1440) ?: 0)
        }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.t("Minutes", "Menit")) })
    }
    if (!journal) {
        val cats = s.records.filter { it.kind == r.kind }.map { it.category }.filter { it.isNotBlank() }.distinct()
        Choice(s, s.t("Category", "Kategori"), r.category.ifBlank { s.t("Select", "Pilih") },
            listOf(s.t("Uncategorized", "Tanpa kategori")) + cats) {
            r = r.copy(category = if (it == s.t("Uncategorized", "Tanpa kategori")) "" else it)
        }
        OutlinedTextField(r.category, { r = r.copy(category = it) }, Modifier.fillMaxWidth(),
            singleLine = true, label = { Text(s.t("Add or edit category", "Tambah atau ubah kategori")) })
    }
    if (journal) {
        Text(s.t("Mood", "Suasana hati"), fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("😄", "🙂", "😐", "😔", "😡").forEach { mood ->
                Box(Modifier.weight(1f).background(if (r.mood == mood) Line else Color.White, RoundedCornerShape(12.dp))
                    .clickable { r = r.copy(mood = mood) }.padding(8.dp), contentAlignment = Alignment.Center) {
                    Text(mood, fontSize = 25.sp)
                }
            }
        }
        if (structured) {
            Text(s.t("Writing prompts", "Panduan menulis"), fontWeight = FontWeight.Bold)
            Text(s.t("What happened today? What did I learn? What am I grateful for?",
                "Apa yang terjadi hari ini? Apa yang kupelajari? Apa yang kusyukuri?"), color = Muted)
        }
        Action(if (r.favorite) "★ " + s.t("Favorite", "Favorit") else "☆ " + s.t("Favorite", "Favorit"), false) {
            r = r.copy(favorite = !r.favorite)
        }
    }
    if (!study && !journal) {
        Choice(s, s.t("Priority", "Prioritas"), r.priority, listOf("Low", "Medium", "High")) { r = r.copy(priority = it) }
        Choice(s, s.t("Status", "Status"), r.status, listOf("To Do", "In Progress", "Completed")) { r = r.copy(status = it) }
    }
    OutlinedTextField(r.text, { r = r.copy(text = it) }, Modifier.fillMaxWidth(), minLines = 4,
        label = { Text(if (study) s.t("What I Learned", "Yang Kupelajari") else if (journal) s.t("Journal", "Jurnal") else s.t("Description", "Deskripsi")) })
    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
    Action(s.t("Save", "Simpan")) {
        if ((!journal && r.name.isBlank()) || (journal && r.mood.isBlank()) || (study && r.minutes <= 0)) {
            error = s.t("Complete the required fields first.", "Lengkapi kolom wajib terlebih dahulu.")
        } else save(r.copy(name = r.name.ifBlank { r.date }))
    }
    Action(s.t("Cancel", "Batal"), false) { cancel() }
    if (existing) Action(s.t("Delete", "Hapus"), false) { confirmDelete = true }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text(s.t("Delete entry?", "Hapus catatan?")) },
        confirmButton = { TextButton(onClick = { confirmDelete = false; delete() }) { Text(s.t("Delete", "Hapus")) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(s.t("Cancel", "Batal")) } })
}

@Composable
fun SettingsScreen(s: Store) {
    Choice(s, "Language / Bahasa", if (s.indonesian) "Bahasa Indonesia" else "English",
        listOf("English", "Bahasa Indonesia")) { s.indonesian = it == "Bahasa Indonesia"; s.save() }
    Choice(s, s.t("Week starts", "Awal minggu"), if (s.sunday) s.t("Sunday", "Minggu") else s.t("Monday", "Senin"),
        listOf(s.t("Sunday", "Minggu"), s.t("Monday", "Senin"))) {
        s.sunday = it == s.t("Sunday", "Minggu"); s.save()
    }
    Choice(s, s.t("Daily goal", "Target harian"), "${s.goal} min", listOf("15 min", "30 min", "45 min", "60 min", "90 min", "120 min")) {
        s.goal = it.substringBefore(" ").toInt(); s.save()
    }
    Panel {
        Text("BelajarKu 0.1.0", fontWeight = FontWeight.Bold)
        Text(s.t("Data is stored on this device.", "Data disimpan di perangkat ini."), color = Muted)
    }
}
