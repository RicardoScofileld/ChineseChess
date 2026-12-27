package com.chinesechess.app.data

import android.content.Context
import android.content.SharedPreferences
import com.chinesechess.app.engine.Difficulty
import com.chinesechess.app.engine.GameMode
import com.chinesechess.app.engine.Side
import com.chinesechess.app.engine.TimerMode
import com.chinesechess.app.ui.theme.BoardTheme
import org.json.JSONArray
import org.json.JSONObject

data class GameSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val showCoordinates: Boolean = true,
    val showEvalBar: Boolean = true,
    val boardTheme: BoardTheme = BoardTheme.CLASSIC_WOOD,
    val defaultTimerMode: TimerMode = TimerMode.NONE
)

data class DifficultyStats(
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0
) {
    val total: Int get() = wins + losses + draws
}

data class EndgameProgress(
    val stars: Int,
    val bestMoves: Int
)

data class SavedGame(
    val mode: GameMode,
    val difficulty: Difficulty,
    val playerSide: Side,
    val initialFen: String,
    val moves: List<String>,
    val timerMode: TimerMode,
    val redTimeMs: Long,
    val blackTimeMs: Long,
    val endgameId: String?,
    val isFlipped: Boolean
)

class GameStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("chinese_chess_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_VOICE = "voice_enabled"
        private const val KEY_SHOW_COORDS = "show_coords"
        private const val KEY_SHOW_EVAL = "show_eval_bar"
        private const val KEY_BOARD_THEME = "board_theme"
        private const val KEY_DEFAULT_TIMER = "default_timer"
        private const val KEY_CLEARED_ENDGAMES = "cleared_endgames"
        private const val KEY_ENDGAME_PROGRESS = "endgame_progress_json"
        private const val KEY_SAVED_GAME = "saved_game_json"
        private const val KEY_STATS_PREFIX = "stats_"
    }

    fun loadSettings(): GameSettings {
        val timerName = prefs.getString(KEY_DEFAULT_TIMER, TimerMode.NONE.name) ?: TimerMode.NONE.name
        val timer = runCatching { TimerMode.valueOf(timerName) }.getOrDefault(TimerMode.NONE)
        val themeName = prefs.getString(KEY_BOARD_THEME, BoardTheme.CLASSIC_WOOD.name) ?: BoardTheme.CLASSIC_WOOD.name
        val theme = runCatching { BoardTheme.valueOf(themeName) }.getOrDefault(BoardTheme.CLASSIC_WOOD)
        return GameSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            voiceEnabled = prefs.getBoolean(KEY_VOICE, true),
            showCoordinates = prefs.getBoolean(KEY_SHOW_COORDS, true),
            showEvalBar = prefs.getBoolean(KEY_SHOW_EVAL, true),
            boardTheme = theme,
            defaultTimerMode = timer
        )
    }

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putBoolean(KEY_VOICE, settings.voiceEnabled)
            .putBoolean(KEY_SHOW_COORDS, settings.showCoordinates)
            .putBoolean(KEY_SHOW_EVAL, settings.showEvalBar)
            .putString(KEY_BOARD_THEME, settings.boardTheme.name)
            .putString(KEY_DEFAULT_TIMER, settings.defaultTimerMode.name)
            .apply()
    }

    fun loadAllStats(): Map<Difficulty, DifficultyStats> {
        return Difficulty.entries.associateWith { diff ->
            val raw = prefs.getString(KEY_STATS_PREFIX + diff.name, null)
            if (raw.isNullOrBlank()) {
                DifficultyStats()
            } else {
                runCatching {
                    val obj = JSONObject(raw)
                    DifficultyStats(
                        wins = obj.optInt("w", 0),
                        losses = obj.optInt("l", 0),
                        draws = obj.optInt("d", 0)
                    )
                }.getOrDefault(DifficultyStats())
            }
        }
    }

    fun recordResult(difficulty: Difficulty, result: String) {
        val current = loadAllStats()[difficulty] ?: DifficultyStats()
        val updated = when (result) {
            "win" -> current.copy(wins = current.wins + 1)
            "loss" -> current.copy(losses = current.losses + 1)
            else -> current.copy(draws = current.draws + 1)
        }
        val obj = JSONObject().apply {
            put("w", updated.wins)
            put("l", updated.losses)
            put("d", updated.draws)
        }
        prefs.edit().putString(KEY_STATS_PREFIX + difficulty.name, obj.toString()).apply()
    }

    fun clearStats() {
        val editor = prefs.edit()
        for (diff in Difficulty.entries) {
            editor.remove(KEY_STATS_PREFIX + diff.name)
        }
        editor.apply()
    }

    fun loadEndgameProgress(): Map<String, EndgameProgress> {
        val map = mutableMapOf<String, EndgameProgress>()
        // Migrate legacy cleared IDs with default 1 star if not present in progress JSON
        val legacy = prefs.getStringSet(KEY_CLEARED_ENDGAMES, emptySet()) ?: emptySet()
        for (id in legacy) {
            map[id] = EndgameProgress(stars = 1, bestMoves = 99)
        }
        val raw = prefs.getString(KEY_ENDGAME_PROGRESS, null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(raw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val obj = root.getJSONObject(id)
                    map[id] = EndgameProgress(
                        stars = obj.optInt("s", 1).coerceIn(1, 3),
                        bestMoves = obj.optInt("m", 99).coerceAtLeast(1)
                    )
                }
            }
        }
        return map
    }

    fun loadClearedEndgames(): Set<String> = loadEndgameProgress().keys

    fun recordEndgameClear(id: String, stars: Int, moves: Int) {
        val currentMap = loadEndgameProgress().toMutableMap()
        val prev = currentMap[id]
        val merged = if (prev == null) {
            EndgameProgress(stars.coerceIn(1, 3), moves.coerceAtLeast(1))
        } else {
            EndgameProgress(
                stars = maxOf(prev.stars, stars.coerceIn(1, 3)),
                bestMoves = minOf(prev.bestMoves, moves.coerceAtLeast(1))
            )
        }
        currentMap[id] = merged

        val root = JSONObject()
        for ((k, v) in currentMap) {
            root.put(k, JSONObject().apply {
                put("s", v.stars)
                put("m", v.bestMoves)
            })
        }
        prefs.edit()
            .putString(KEY_ENDGAME_PROGRESS, root.toString())
            .putStringSet(KEY_CLEARED_ENDGAMES, currentMap.keys.toSet())
            .apply()
    }

    fun saveGame(game: SavedGame) {
        val obj = JSONObject().apply {
            put("mode", game.mode.name)
            put("difficulty", game.difficulty.name)
            put("playerSide", game.playerSide.name)
            put("initialFen", game.initialFen)
            put("moves", JSONArray(game.moves))
            put("timerMode", game.timerMode.name)
            put("redTimeMs", game.redTimeMs)
            put("blackTimeMs", game.blackTimeMs)
            put("endgameId", game.endgameId ?: "")
            put("isFlipped", game.isFlipped)
        }
        prefs.edit().putString(KEY_SAVED_GAME, obj.toString()).apply()
    }

    fun loadSavedGame(): SavedGame? {
        val raw = prefs.getString(KEY_SAVED_GAME, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val movesArr = obj.optJSONArray("moves") ?: JSONArray()
            val moves = List(movesArr.length()) { i -> movesArr.getString(i) }
            val endgameIdRaw = obj.optString("endgameId", "")
            SavedGame(
                mode = GameMode.valueOf(obj.getString("mode")),
                difficulty = Difficulty.valueOf(obj.getString("difficulty")),
                playerSide = Side.valueOf(obj.getString("playerSide")),
                initialFen = obj.getString("initialFen"),
                moves = moves,
                timerMode = TimerMode.valueOf(obj.optString("timerMode", TimerMode.NONE.name)),
                redTimeMs = obj.optLong("redTimeMs", 0L),
                blackTimeMs = obj.optLong("blackTimeMs", 0L),
                endgameId = endgameIdRaw.ifBlank { null },
                isFlipped = obj.optBoolean("isFlipped", false)
            )
        }.getOrNull()
    }

    fun clearSavedGame() {
        prefs.edit().remove(KEY_SAVED_GAME).apply()
    }

    fun hasSavedGame(): Boolean = !prefs.getString(KEY_SAVED_GAME, null).isNullOrBlank()
}
