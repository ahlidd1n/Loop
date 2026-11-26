package tj.loop.focus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

enum class Phase { FOCUS, SHORT_BREAK, LONG_BREAK }

enum class SoundMode { BROWN, RAIN, TONE, ALPHA }

data class Durations(val focus: Int = 25, val shortBreak: Int = 5, val longBreak: Int = 15) {
    fun secondsFor(phase: Phase): Int = when (phase) {
        Phase.FOCUS -> focus
        Phase.SHORT_BREAK -> shortBreak
        Phase.LONG_BREAK -> longBreak
    } * 60
}

data class Task(val id: String, val title: String, val completed: Boolean = false)

data class LoopState(
    val dark: Boolean = true,
    val durations: Durations = Durations(),
    val autoStart: Boolean = false,
    val phase: Phase = Phase.FOCUS,
    val remaining: Int = 25 * 60,
    val isRunning: Boolean = false,
    val loops: Int = 0,
    val focusMinutes: Int = 0,
    val streak: Int = 0,
    val lastActiveDate: String = LocalDate.now().toString(),
    val lastStreakDate: String? = null,
    val soundMode: SoundMode = SoundMode.BROWN,
    val soundPlaying: Boolean = false,
    val muted: Boolean = false,
    val volume: Int = 35,
    val tasks: List<Task> = listOf(
        Task("t-1", "Draft core architecture outline"),
        Task("t-2", "Clear inbox & close distracting tabs", true)
    ),
    val activeTaskId: String? = "t-1",
    val scratchpad: String = ""
)

/** Persists the whole state as one JSON blob in SharedPreferences. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("loop_state", Context.MODE_PRIVATE)

    fun save(s: LoopState) {
        val o = JSONObject().apply {
            put("dark", s.dark)
            put("focus", s.durations.focus)
            put("short", s.durations.shortBreak)
            put("long", s.durations.longBreak)
            put("autoStart", s.autoStart)
            put("phase", s.phase.name)
            put("remaining", s.remaining)
            put("loops", s.loops)
            put("focusMinutes", s.focusMinutes)
            put("streak", s.streak)
            put("lastActive", s.lastActiveDate)
            put("lastStreak", s.lastStreakDate ?: JSONObject.NULL)
            put("soundMode", s.soundMode.name)
            put("muted", s.muted)
            put("volume", s.volume)
            put("activeTaskId", s.activeTaskId ?: JSONObject.NULL)
            put("scratchpad", s.scratchpad)
            put("tasks", JSONArray().apply {
                s.tasks.forEach {
                    put(JSONObject().put("id", it.id).put("title", it.title).put("done", it.completed))
                }
            })
        }
        prefs.edit().putString("state", o.toString()).apply()
    }

    fun load(): LoopState {
        val raw = prefs.getString("state", null) ?: return LoopState()
        return try {
            val o = JSONObject(raw)
            val durations = Durations(o.optInt("focus", 25), o.optInt("short", 5), o.optInt("long", 15))
            val phase = runCatching { Phase.valueOf(o.optString("phase")) }.getOrDefault(Phase.FOCUS)
            val max = durations.secondsFor(phase)
            val rem = o.optInt("remaining", max).let { if (it <= 0 || it > max) max else it }

            val tasksJson = o.optJSONArray("tasks") ?: JSONArray()
            val tasks = (0 until tasksJson.length()).map {
                val t = tasksJson.getJSONObject(it)
                Task(t.getString("id"), t.getString("title"), t.optBoolean("done"))
            }

            var loops = o.optInt("loops")
            var minutes = o.optInt("focusMinutes")
            var streak = o.optInt("streak")
            val lastStreak = if (o.isNull("lastStreak")) null else o.optString("lastStreak")
            val today = LocalDate.now()
            val lastActive = o.optString("lastActive", today.toString())

            // New day: reset daily counters, break the streak if a day was missed.
            if (lastActive != today.toString()) {
                loops = 0
                minutes = 0
                if (lastStreak != today.minusDays(1).toString()) streak = 0
            }

            LoopState(
                dark = o.optBoolean("dark", true),
                durations = durations,
                autoStart = o.optBoolean("autoStart"),
                phase = phase,
                remaining = rem,
                isRunning = false,
                loops = loops,
                focusMinutes = minutes,
                streak = streak,
                lastActiveDate = today.toString(),
                lastStreakDate = lastStreak,
                soundMode = runCatching { SoundMode.valueOf(o.optString("soundMode")) }
                    .getOrDefault(SoundMode.BROWN),
                soundPlaying = false,
                muted = o.optBoolean("muted"),
                volume = o.optInt("volume", 35),
                tasks = tasks,
                activeTaskId = if (o.isNull("activeTaskId")) null else o.optString("activeTaskId"),
                scratchpad = o.optString("scratchpad")
            )
        } catch (e: Exception) {
            LoopState()
        }
    }
}
