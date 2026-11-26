package tj.loop.focus

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

class LoopViewModel(app: Application) : AndroidViewModel(app) {

    private val store = Store(app)
    private val sound = SoundEngine()

    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<LoopState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var timerJob: Job? = null
    private var focusSecAcc = 0

    private fun update(f: (LoopState) -> LoopState) {
        _state.update(f)
        store.save(_state.value)
    }

    // ---------- Timer ----------

    fun toggleStartPause() {
        if (_state.value.isRunning) {
            timerJob?.cancel()
            update { it.copy(isRunning = false) }
        } else {
            update { s ->
                s.copy(
                    isRunning = true,
                    remaining = if (s.remaining <= 0) s.durations.secondsFor(s.phase) else s.remaining
                )
            }
            startTimer()
        }
    }

    fun reset() {
        timerJob?.cancel()
        focusSecAcc = 0
        update { it.copy(isRunning = false, remaining = it.durations.secondsFor(it.phase)) }
    }

    fun skip() = completePhase(skipped = true)

    fun selectPhase(phase: Phase) = setPhase(phase, autoStart = false)

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var last = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(250)
                val now = SystemClock.elapsedRealtime()
                val d = ((now - last) / 1000).toInt()
                if (d <= 0) continue
                last += d * 1000L
                onTick(d)
            }
        }
    }

    private fun onTick(seconds: Int) {
        val s = _state.value
        val remaining = (s.remaining - seconds).coerceAtLeast(0)
        var next = s.copy(remaining = remaining)

        if (s.phase == Phase.FOCUS) {
            focusSecAcc += seconds
            val minutes = focusSecAcc / 60
            if (minutes >= 1) {
                focusSecAcc -= minutes * 60
                next = withStreak(next.copy(focusMinutes = next.focusMinutes + minutes))
            }
        }
        _state.value = next
        if (remaining <= 0) completePhase(skipped = false) else store.save(next)
    }

    private fun setPhase(phase: Phase, autoStart: Boolean) {
        timerJob?.cancel()
        focusSecAcc = 0
        update {
            it.copy(
                phase = phase,
                remaining = it.durations.secondsFor(phase),
                isRunning = autoStart
            )
        }
        if (autoStart) startTimer()
    }

    private fun completePhase(skipped: Boolean) {
        timerJob?.cancel()
        val s = _state.value
        if (s.phase == Phase.FOCUS) {
            if (skipped) {
                setPhase(Phase.SHORT_BREAK, false)
                return
            }
            val loops = s.loops + 1
            update { withStreak(it.copy(loops = loops)) }
            val long = loops % 4 == 0
            sound.chime(uplifting = false)
            _messages.tryEmit("Loop #$loops complete! Time for a ${if (long) "long" else "short"} break.")
            setPhase(if (long) Phase.LONG_BREAK else Phase.SHORT_BREAK, s.autoStart)
        } else {
            if (!skipped) {
                sound.chime(uplifting = true)
                _messages.tryEmit("Break finished — ready for your next focus loop!")
            }
            setPhase(Phase.FOCUS, !skipped && s.autoStart)
        }
    }

    private fun withStreak(s: LoopState): LoopState {
        val today = LocalDate.now()
        if (s.lastStreakDate == today.toString()) return s
        val streak = if (s.lastStreakDate == today.minusDays(1).toString()) s.streak + 1 else 1
        return s.copy(streak = streak, lastStreakDate = today.toString(), lastActiveDate = today.toString())
    }

    // ---------- Settings ----------

    fun applyPreset(focus: Int, short: Int, long: Int) = applyDurations(focus, short, long, _state.value.autoStart)

    fun applyDurations(focus: Int, short: Int, long: Int, autoStart: Boolean) {
        val d = Durations(focus.coerceIn(1, 180), short.coerceIn(1, 60), long.coerceIn(1, 90))
        timerJob?.cancel()
        focusSecAcc = 0
        update {
            it.copy(
                durations = d,
                autoStart = autoStart,
                isRunning = false,
                remaining = d.secondsFor(it.phase)
            )
        }
        _messages.tryEmit("Intervals saved (${d.focus}m / ${d.shortBreak}m / ${d.longBreak}m)")
    }

    fun setAutoStart(value: Boolean) = update { it.copy(autoStart = value) }

    fun toggleTheme() = update { it.copy(dark = !it.dark) }

    fun testChime() {
        sound.chime(uplifting = true)
        _messages.tryEmit("Notification chime preview played")
    }

    // ---------- Sound ----------

    private fun effectiveGain(s: LoopState): Float =
        if (s.muted || !s.soundPlaying) 0f else s.volume / 100f * 0.6f

    fun toggleSound() {
        update { it.copy(soundPlaying = !it.soundPlaying) }
        val s = _state.value
        if (s.soundPlaying) sound.start(s.soundMode, effectiveGain(s)) else sound.stop()
    }

    fun selectSoundMode(mode: SoundMode) {
        update { it.copy(soundMode = mode) }
        val s = _state.value
        if (s.soundPlaying) sound.start(mode, effectiveGain(s))
    }

    fun toggleMute() {
        update { it.copy(muted = !it.muted) }
        sound.setGain(effectiveGain(_state.value))
    }

    fun setVolume(v: Int) {
        update { it.copy(volume = v.coerceIn(0, 100), muted = if (v > 0) false else it.muted) }
        sound.setGain(effectiveGain(_state.value))
    }

    // ---------- Tasks ----------

    fun addTask(title: String) {
        val t = title.trim().take(120)
        if (t.isEmpty()) return
        val task = Task(UUID.randomUUID().toString(), t)
        update {
            it.copy(tasks = listOf(task) + it.tasks, activeTaskId = it.activeTaskId ?: task.id)
        }
    }

    fun toggleTask(id: String) = update { s ->
        s.copy(tasks = s.tasks.map { if (it.id == id) it.copy(completed = !it.completed) else it })
    }

    fun selectTask(id: String) = update { it.copy(activeTaskId = if (it.activeTaskId == id) null else id) }

    fun deleteTask(id: String) = update { s ->
        val rest = s.tasks.filterNot { it.id == id }
        s.copy(
            tasks = rest,
            activeTaskId = if (s.activeTaskId == id) rest.firstOrNull { !it.completed }?.id else s.activeTaskId
        )
    }

    fun clearCompleted() = update { s ->
        val rest = s.tasks.filterNot { it.completed }
        s.copy(
            tasks = rest,
            activeTaskId = if (rest.any { it.id == s.activeTaskId }) s.activeTaskId else rest.firstOrNull()?.id
        )
    }

    // ---------- Scratchpad ----------

    fun setScratchpad(text: String) = update { it.copy(scratchpad = text) }

    override fun onCleared() {
        timerJob?.cancel()
        sound.stop()
    }
}
