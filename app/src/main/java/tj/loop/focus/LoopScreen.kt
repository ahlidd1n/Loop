package tj.loop.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction

private val Indigo = Color(0xFF6366F1)
private val IndigoDeep = Color(0xFF4F46E5)
private val Emerald = Color(0xFF10B981)
private val Amber = Color(0xFFD97706)
private val Rose = Color(0xFFF43F5E)

private val DarkScheme = darkColorScheme(
    primary = Indigo,
    background = Color(0xFF020617),
    surface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFF1E293B),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)
private val LightScheme = lightColorScheme(
    primary = IndigoDeep,
    background = Color(0xFFF8FAFC),
    surface = Color.White,
    surfaceVariant = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFE2E8F0)
)

@Composable
fun LoopApp(vm: LoopViewModel) {
    val s by vm.state.collectAsState()
    MaterialTheme(colorScheme = if (s.dark) DarkScheme else LightScheme) {
        LoopScreen(vm, s)
    }
}

@Composable
private fun LoopScreen(vm: LoopViewModel, s: LoopState) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { _ ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Header(vm, s) }
            item { TimerCard(vm, s) }
            item { SoundCard(vm, s) }
            item { StatsCard(s) }
            item { TasksCard(vm, s) }
            item { ScratchpadCard(vm, s) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AppCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
    }
}

// ---------------- Header ----------------

@Composable
private fun Header(vm: LoopViewModel, s: LoopState) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Loop", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "Deep work & focus",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("🔥 ${s.streak}d", Amber)
            Pill("↻ ${s.loops}", Emerald)
            TextButton(onClick = vm::toggleTheme) { Text(if (s.dark) "☀️" else "🌙", fontSize = 18.sp) }
        }
    }
}

// ---------------- Timer ----------------

private fun phaseColor(p: Phase) = when (p) {
    Phase.FOCUS -> Indigo
    Phase.SHORT_BREAK -> Emerald
    Phase.LONG_BREAK -> Amber
}

private fun fmt(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)

@Composable
private fun TimerCard(vm: LoopViewModel, s: LoopState) {
    var showCustom by rememberSaveable { mutableStateOf(false) }
    val color = phaseColor(s.phase)

    AppCard {
        // Phase tabs
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Phase.FOCUS to "Focus",
                Phase.SHORT_BREAK to "Short Break",
                Phase.LONG_BREAK to "Long Break"
            ).forEach { (p, label) ->
                val active = s.phase == p
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) phaseColor(p) else Color.Transparent)
                        .clickable { vm.selectPhase(p) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Presets
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val d = s.durations
            PresetChip("25/5", d == Durations(25, 5, 15)) { vm.applyPreset(25, 5, 15) }
            PresetChip("50/10", d == Durations(50, 10, 20)) { vm.applyPreset(50, 10, 20) }
            PresetChip("Custom", showCustom) { showCustom = !showCustom }
        }

        if (showCustom) {
            Spacer(Modifier.height(12.dp))
            CustomDurations(vm, s) { showCustom = false }
        }

        Spacer(Modifier.height(16.dp))

        // Active task
        val active = s.tasks.firstOrNull { it.id == s.activeTaskId }
        Text(
            "CURRENT FOCUS TARGET",
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Text(
            active?.title ?: "No active task — pick one below or focus freely",
            fontSize = 14.sp,
            fontWeight = if (active != null) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active != null) Indigo else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))

        // Ring
        val total = s.durations.secondsFor(s.phase).coerceAtLeast(1)
        val fraction = (s.remaining.toFloat() / total).coerceIn(0f, 1f)
        val track = MaterialTheme.colorScheme.outline
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(250.dp)) {
                val stroke = 20f
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(stroke)
                )
                drawArc(
                    color = color, startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Pill(
                    when (s.phase) {
                        Phase.FOCUS -> "DEEP FOCUS"
                        Phase.SHORT_BREAK -> "SHORT BREAK"
                        Phase.LONG_BREAK -> "LONG BREAK"
                    },
                    color
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    fmt(s.remaining),
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    "Loop #${s.loops + 1} • ${4 - s.loops % 4} to long break",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Controls
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = vm::toggleStartPause,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (s.isRunning) Amber else Indigo),
                modifier = Modifier.height(50.dp)
            ) {
                Text(if (s.isRunning) "❚❚  Pause" else "▶  Start", fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            OutlinedButton(
                onClick = vm::reset,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(50.dp)
                ) {
                Icon(
                    painter = painterResource(R.drawable.again),
                    contentDescription = "Notification",
                    tint = Indigo,
                    modifier = Modifier.size(22.dp)
                )
            }
            OutlinedButton(
                onClick = vm::skip,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(50.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.skip),
                    contentDescription = "Notification",
                    tint = Indigo,
                    modifier = Modifier.size(22.dp)
                )
            }
            OutlinedButton(
                onClick = vm::testChime,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(50.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.notification),
                    contentDescription = "Notification",
                    tint = Indigo,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun PresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) Indigo.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, if (selected) Indigo else MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = if (selected) Indigo else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CustomDurations(vm: LoopViewModel, s: LoopState, onDone: () -> Unit) {
    var focus by remember(s.durations) { mutableStateOf(s.durations.focus.toString()) }
    var short by remember(s.durations) { mutableStateOf(s.durations.shortBreak.toString()) }
    var long by remember(s.durations) { mutableStateOf(s.durations.longBreak.toString()) }
    var auto by remember(s.autoStart) { mutableStateOf(s.autoStart) }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField("Focus", focus, Modifier.weight(1f)) { focus = it }
            NumberField("Short", short, Modifier.weight(1f)) { short = it }
            NumberField("Long", long, Modifier.weight(1f)) { long = it }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = auto, onCheckedChange = { auto = it })
            Spacer(Modifier.size(8.dp))
            Text("Auto-start next", fontSize = 13.sp, modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    vm.applyDurations(
                        focus.toIntOrNull() ?: 25,
                        short.toIntOrNull() ?: 5,
                        long.toIntOrNull() ?: 15,
                        auto
                    )
                    onDone()
                },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Apply") }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.length <= 3 && v.all { it.isDigit() }) onChange(v) },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

// ---------------- Sound ----------------

@Composable
private fun SoundCard(vm: LoopViewModel, s: LoopState) {
    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("🎧  Focus Soundscape", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    "Synthesized live — no audio files",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = vm::toggleSound, shape = RoundedCornerShape(12.dp)) {
                Text(if (s.soundPlaying) "❚❚ Pause" else "▶ Play", fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        val modes = listOf(
            Triple(SoundMode.BROWN, "🌊 Brown Noise", "Deep & warm rumble"),
            Triple(SoundMode.RAIN, "🌧️ Rain / White", "Soft filtered mist"),
            Triple(SoundMode.TONE, "🪷 Soft Tone", "Calm harmonic drone"),
            Triple(SoundMode.ALPHA, "🧠 Alpha Pulse", "Gentle 10Hz beat")
        )
        modes.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (mode, title, sub) ->
                    val selected = s.soundMode == mode
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) Indigo.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { vm.selectSoundMode(mode) }
                            .padding(12.dp)
                    ) {
                        Text(
                            title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Indigo else MaterialTheme.colorScheme.onSurface
                        )
                        Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = vm::toggleMute) {
                Text(
                    when {
                        s.muted || s.volume == 0 -> "🔇"
                        s.volume < 45 -> "🔉"
                        else -> "🔊"
                    },
                    fontSize = 18.sp
                )
            }
            Slider(
                value = s.volume.toFloat(),
                onValueChange = { vm.setVolume(it.toInt()) },
                valueRange = 0f..100f,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${s.volume}%",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

// ---------------- Stats ----------------

@Composable
private fun StatsCard(s: LoopState) {
    AppCard {
        Text("📊  Today's Focus Stats", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Focus Time", "${s.focusMinutes}m", Indigo, Modifier.weight(1f))
            StatTile("Loops Done", "${s.loops}", Emerald, Modifier.weight(1f))
            StatTile("Day Streak", "${s.streak}d", Amber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
    ) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = color)
    }
}

// ---------------- Tasks ----------------

@Composable
private fun TasksCard(vm: LoopViewModel, s: LoopState) {
    var input by rememberSaveable { mutableStateOf("") }
    val submit = {
        vm.addTask(input)
        input = ""
    }

    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("🎯  Session Goals", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    "Tap a task to make it your focus target",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Pill("${s.tasks.count { it.completed }}/${s.tasks.size} done", Emerald)
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(120) },
                placeholder = { Text("What are you working on?", fontSize = 13.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { submit() }, shape = RoundedCornerShape(14.dp)) { Text("Add") }
        }

        Spacer(Modifier.height(10.dp))

        if (s.tasks.isEmpty()) {
            Text(
                "No goals yet. Add a clear target for your next loop.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                textAlign = TextAlign.Center
            )
        }

        s.tasks.forEach { task ->
            val isActive = task.id == s.activeTaskId
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isActive) Indigo.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { vm.selectTask(task.id) }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = task.completed, onCheckedChange = { vm.toggleTask(task.id) })
                Text(
                    task.title,
                    modifier = Modifier.weight(1f),
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isActive && !task.completed) FontWeight.SemiBold else FontWeight.Normal,
                    textDecoration = if (task.completed)
                        androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                    color = when {
                        task.completed -> MaterialTheme.colorScheme.onSurfaceVariant
                        isActive -> Indigo
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                if (isActive && !task.completed) {
                    Pill("ACTIVE", Indigo)
                }
                TextButton(onClick = { vm.deleteTask(task.id) }) {
                    Text("✕", color = Rose, fontSize = 14.sp)
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = vm::clearCompleted) { Text("Clear completed", fontSize = 12.sp) }
        }
    }
}

// ---------------- Scratchpad ----------------

@Composable
private fun ScratchpadCard(vm: LoopViewModel, s: LoopState) {
    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("📝  Distraction Scratchpad", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    "Park stray thoughts so you don't lose flow",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { vm.setScratchpad("") }) { Text("Clear", fontSize = 12.sp) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = s.scratchpad,
            onValueChange = vm::setScratchpad,
            placeholder = { Text("Jot down ideas, reminders, or URLs…", fontSize = 13.sp) },
            minLines = 4,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Auto-saved • ${s.scratchpad.length} chars",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}
