package com.example.pinboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

val NOTE_COLORS = listOf(0xFFFFF59D, 0xFFA5D6A7, 0xFF90CAF9, 0xFFF48FB1, 0xFFCE93D8, 0xFFFFCC80)
    .map { it.toInt() }
val ACCENTS = listOf(0xFF80CBC4, 0xFF90CAF9, 0xFFCE93D8, 0xFFFFAB91, 0xFFFFF59D, 0xFFA5D6A7)
    .map { it.toInt() }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var accent by remember { mutableIntStateOf(Store.accent(ctx)) }
    val notes = remember { mutableStateListOf<Note>().apply { addAll(Store.notes(ctx)) } }
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Note?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val scheme = darkColorScheme(
        primary = Color(accent), onPrimary = Color(0xFF101010),
        surface = Color(0xFF1A1E27), onSurface = Color(0xFFEAEAEA),
        background = Color(0xFF0B0D12)
    )

    MaterialTheme(colorScheme = scheme) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF1A1F29), Color(0xFF07080B)))
            )
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    NavigationBar(containerColor = Color.White.copy(alpha = 0.06f)) {
                        NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                            icon = { Text("📌") }, label = { Text("Доска") })
                        NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                            icon = { Text("⚙") }, label = { Text("Настройки") })
                    }
                },
                floatingActionButton = {
                    if (tab == 0) FloatingActionButton(
                        onClick = { editing = Note(System.currentTimeMillis(), "", NOTE_COLORS[0]) },
                        containerColor = Color(accent), contentColor = Color(0xFF101010)
                    ) { Text("+") }
                }
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    if (tab == 0) Board(notes) { editing = it }
                    else Settings(accent) { accent = it; Store.setAccent(ctx, it) }
                }
            }
        }

        editing?.let { n ->
            EditDialog(n, exists = notes.any { it.id == n.id },
                onSave = { saved ->
                    val i = notes.indexOfFirst { it.id == saved.id }
                    if (i >= 0) notes[i] = saved else notes.add(saved)
                    Store.saveNotes(ctx, notes)
                    editing = null
                },
                onDelete = {
                    notes.removeAll { it.id == n.id }
                    Store.saveNotes(ctx, notes)
                    editing = null
                },
                onDismiss = { editing = null })
        }
    }
}

@Composable
fun Board(notes: List<Note>, onClick: (Note) -> Unit) {
    if (notes.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Нажми +, чтобы приколоть первую заметку", color = Color.White.copy(0.6f))
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(notes, key = { it.id }) { n -> NoteCard(n) { onClick(n) } }
    }
}

@Composable
fun NoteCard(n: Note, onClick: () -> Unit) {
    val tilt = ((n.id % 5).toInt() - 2) * 1.5f
    Box(Modifier.rotate(tilt).fillMaxWidth().height(150.dp), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.padding(top = 8.dp).fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(n.color).copy(alpha = if (n.enabled) 1f else 0.4f))
                .clickable(onClick = onClick)
                .padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 10.dp)
        ) {
            Text(n.text, color = Color(0xFF222222), maxLines = 5)
        }
        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(0xFFE53935)))
    }
}

@Composable
fun EditDialog(
    note: Note, exists: Boolean,
    onSave: (Note) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(note.text) }
    var color by remember { mutableIntStateOf(note.color) }
    var on by remember { mutableStateOf(note.enabled) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1E27),
        title = { Text(if (exists) "Заметка" else "Новая заметка") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(text, { text = it }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NOTE_COLORS.forEach { c ->
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                                .border(if (c == color) 3.dp else 0.dp, Color.White, CircleShape)
                                .clickable { color = c }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Напоминать", Modifier.weight(1f))
                    Switch(on, { on = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onSave(note.copy(text = text.trim(), color = color, enabled = on)) }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            Row {
                if (exists) TextButton(onClick = onDelete) { Text("Удалить") }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        }
    )
}

@Composable
fun Glass(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

private fun fileName(ctx: Context, uri: Uri): String =
    ctx.contentResolver.query(uri, null, null, null, null)?.use {
        if (it.moveToFirst()) {
            val i = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0) it.getString(i) else null
        } else null
    } ?: "файл"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Settings(accent: Int, onAccent: (Int) -> Unit) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(Store.enabled(ctx)) }
    var interval by remember { mutableStateOf(Store.interval(ctx).toString()) }
    var size by remember { mutableFloatStateOf(Store.boardSize(ctx).toFloat()) }
    var sound by remember { mutableStateOf(Store.sound(ctx)) }
    var soundName by remember { mutableStateOf(Store.soundName(ctx)) }
    val presets = remember { Notifier.presets(ctx) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            val name = fileName(ctx, uri)
            Store.setSound(ctx, uri.toString(), name)
            sound = uri.toString(); soundName = name
            Notifier.play(ctx)
        }
    }

    fun setMinutes(m: Int) {
        interval = m.toString()
        Store.setInterval(ctx, m)
        if (on) Scheduler.schedule(ctx)
    }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Glass {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Напоминания", Modifier.weight(1f))
                Switch(on, {
                    on = it
                    Store.setEnabled(ctx, it)
                    if (it) Scheduler.schedule(ctx) else Scheduler.cancel(ctx)
                })
            }
            OutlinedTextField(
                value = interval,
                onValueChange = { v ->
                    val s = v.filter(Char::isDigit).take(4)
                    interval = s
                    val m = s.toIntOrNull()
                    if (m != null && m >= 1) {
                        Store.setInterval(ctx, m)
                        if (on) Scheduler.schedule(ctx)
                    }
                },
                label = { Text("Интервал, минут") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 15, 30, 60).forEach { m ->
                    FilterChip(selected = interval == m.toString(), onClick = { setMinutes(m) },
                        label = { Text("$m") })
                }
            }
            Button(onClick = { Notifier.show(ctx) }) { Text("Тестовое уведомление") }
        }

        Glass {
            Text("Заметок на мини-доске: ${size.toInt()}")
            Slider(value = size, onValueChange = { size = it; Store.setBoardSize(ctx, it.toInt()) },
                valueRange = 1f..6f, steps = 4)
        }

        Glass {
            Text("Цвет акцента")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ACCENTS.forEach { c ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                            .border(if (c == accent) 3.dp else 0.dp, Color.White, CircleShape)
                            .clickable { onAccent(c) }
                    )
                }
            }
        }

        Glass {
            Text("Звук уведомления")
            presets.forEach { (name, uri) ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        Store.setSound(ctx, uri, name); sound = uri; soundName = name
                        Notifier.play(ctx)
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = sound == uri, onClick = null)
                    Spacer(Modifier.width(10.dp))
                    Text(name)
                }
            }
            if (sound.isNotEmpty() && presets.none { it.second == sound }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = true, onClick = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Свой: $soundName")
                }
            }
            OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                Text("Выбрать свой файл…")
            }
        }
    }
}
