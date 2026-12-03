package com.armydev.notebook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF101510)
private val Panel = Color(0xFF1B241B)
private val Olive = Color(0xFF9BAA62)
private val Muted = Color(0xFF9BA596)
private val Paper = Color(0xFFE7E9DC)

data class Entry(val id: Long, val title: String, val body: String, val type: String, val done: Boolean = false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("field_notebook", MODE_PRIVATE)
        setContent {
            var entries by remember {
                mutableStateOf(loadEntries(prefs.getString("entries", null)))
            }
            fun persist(updated: List<Entry>) {
                entries = updated
                prefs.edit().putString("entries", JSONArray().apply {
                    updated.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id); put("title", e.title); put("body", e.body)
                            put("type", e.type); put("done", e.done)
                        })
                    }
                }.toString()).apply()
            }
            NotebookApp(entries = entries, onSave = ::persist)
        }
    }
}

private fun loadEntries(raw: String?): List<Entry> {
    if (raw.isNullOrBlank()) return listOf(
        Entry(1, "Стартовый чек-лист", "Настроить Git, IDE и резервное копирование.", "Задача"),
        Entry(2, "Git: быстрый старт", "git status\\ngit add .\\ngit commit -m \\"init\\"\\ngit push", "Код"),
        Entry(3, "Рабочие заметки", "Фиксируй идеи, баги и решения в одном месте.", "Запись")
    )
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Entry(o.getLong("id"), o.getString("title"), o.getString("body"),
                o.getString("type"), o.optBoolean("done"))
        }
    } catch (_: Exception) { emptyList() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookApp(entries: List<Entry>, onSave: (List<Entry>) -> Unit) {
    var tab by remember { mutableStateOf("Записи") }
    var query by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var draftType by remember { mutableStateOf("Запись") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    val tabs = listOf("Записи", "Задачи", "Код", "Архив")
    val filtered = entries.filter {
        val sectionMatch = when (tab) {
            "Задачи" -> it.type == "Задача"
            "Код" -> it.type == "Код"
            "Архив" -> it.type == "Архив"
            else -> it.type != "Архив"
        }
        sectionMatch && (query.isBlank() || it.title.contains(query, true) || it.body.contains(query, true))
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Olive, background = Bg, surface = Panel,
        onBackground = Paper, onSurface = Paper
    )) {
        Scaffold(
            containerColor = Bg,
            topBar = {
                Column(Modifier.fillMaxWidth().background(Bg).padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, null, tint = Olive, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("АРМЕЙСКИЙ БЛОКНОТ", color = Paper, fontSize = 17.sp, fontWeight = FontWeight.Black)
                            Text("DEV FIELD MANUAL  /  OFFLINE", color = Olive, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("Поиск по журналу…", color = Muted) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Olive, unfocusedBorderColor = Panel,
                            focusedTextColor = Paper, unfocusedTextColor = Paper
                        )
                    )
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editId = null; title = ""; body = ""
                        draftType = when (tab) { "Задачи" -> "Задача"; "Код" -> "Код"; "Архив" -> "Запись"; else -> "Запись" }
                        showEditor = true
                    },
                    containerColor = Olive, contentColor = Bg
                ) { Icon(Icons.Default.Add, "Добавить") }
            },
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    val icons = listOf(Icons.Default.Description, Icons.Default.CheckCircle, Icons.Default.Terminal, Icons.Default.Inventory2)
                    tabs.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = tab == item, onClick = { tab = item },
                            icon = { Icon(icons[index], contentDescription = item) },
                            label = { Text(item, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Olive, selectedTextColor = Olive,
                                indicatorColor = Color(0xFF303B2A), unselectedIconColor = Muted, unselectedTextColor = Muted)
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(when(tab) {
                        "Задачи" -> "ОПЕРАЦИОННЫЕ ЗАДАЧИ"
                        "Код" -> "АРСЕНАЛ РАЗРАБОТЧИКА"
                        "Архив" -> "АРХИВ МАТЕРИАЛОВ"
                        else -> "ПОЛЕВОЙ ЖУРНАЛ"
                    }, color = Olive, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("${filtered.size} ЗАП.", color = Muted, fontSize = 10.sp)
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Здесь пока пусто.\nНажми +, чтобы добавить запись.", color = Muted, lineHeight = 24.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
                        items(filtered, key = { it.id }) { entry ->
                            EntryCard(entry,
                                onClick = {
                                    editId = entry.id; title = entry.title; body = entry.body
                                    draftType = if (entry.type == "Архив") "Запись" else entry.type
                                    showEditor = true
                                },
                                onDone = {
                                    onSave(entries.map { if (it.id == entry.id) it.copy(done = !it.done) else it })
                                },
                                onArchive = {
                                    onSave(entries.map { if (it.id == entry.id) it.copy(type = "Архив") else it })
                                })
                        }
                    }
                }
            }
        }
        if (showEditor) {
            AlertDialog(
                onDismissRequest = { showEditor = false },
                containerColor = Panel,
                title = { Text(if (editId == null) "НОВАЯ ЗАПИСЬ" else "РЕДАКТИРОВАТЬ", color = Olive, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (editId == null) {
                            Text("ТИП МАТЕРИАЛА", color = Muted, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Запись", "Задача", "Код").forEach { kind ->
                                    FilterChip(selected = draftType == kind, onClick = { draftType = kind },
                                        label = { Text(kind) }, colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Olive, selectedLabelColor = Bg))
                                }
                            }
                        }
                        OutlinedTextField(title, { title = it }, label = { Text("Заголовок") }, singleLine = true)
                        OutlinedTextField(body, { body = it }, label = { Text("Содержание") }, minLines = 4)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (title.isNotBlank()) {
                            val updated = if (editId == null) entries + Entry(System.currentTimeMillis(), title.trim(), body, draftType)
                            else entries.map { if (it.id == editId) it.copy(title = title.trim(), body = body, type = draftType) else it }
                            onSave(updated)
                        }
                        showEditor = false
                    }) { Text("СОХРАНИТЬ", color = Olive) }
                },
                dismissButton = { TextButton(onClick = { showEditor = false }) { Text("ОТМЕНА", color = Muted) } }
            )
        }
    }
}

@Composable
fun EntryCard(entry: Entry, onClick: () -> Unit, onDone: () -> Unit, onArchive: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.type.uppercase(), color = Olive, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                if (entry.type == "Задача") {
                    IconButton(onClick = onDone, modifier = Modifier.size(28.dp)) {
                        Icon(if (entry.done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            "Отметить", tint = if (entry.done) Olive else Muted, modifier = Modifier.size(18.dp))
                    }
                }
                if (entry.type != "Архив") {
                    IconButton(onClick = onArchive, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Archive, "В архив", tint = Muted, modifier = Modifier.size(17.dp))
                    }
                }
            }
            Text(entry.title, color = if (entry.done) Muted else Paper, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            if (entry.body.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(entry.body, color = Muted, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 5)
            }
        }
    }
}
