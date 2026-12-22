package moe.shizuku.manager.shell

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.shizuku.manager.service.ShellTileService
import rikka.shizuku.Shizuku

/**
 * The Shell quick settings tile's settings and its one running command.
 *
 * Upstream's tile (Shizuku-Next 7608a953) only opens the Shell; that stays the default. Ours can
 * also run one saved bookmark from the shade. The settings sit in the bookmarks' own preferences
 * file, so Settings › Backup, which copies that file whole, keeps them with the bookmarks.
 *
 * One command at a time, process-wide: the tile, its dialog and the config screen all read
 * [run], so the tile can say Running… while the dialog shows the same command.
 */
object ShellTile {

    enum class Mode { OPEN, RUN }

    /** Fixed, not a setting: a command that is still going after this is stopped. */
    const val TIME_LIMIT_MS = 30_000L

    private const val KEY_MODE = "tile_mode"
    private const val KEY_BOOKMARK = "tile_bookmark"
    private const val KEY_ASK = "tile_ask"
    private const val KEY_OUTPUT = "tile_output"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(ShellBookmarks.PREFS, Context.MODE_PRIVATE)

    fun mode(context: Context): Mode =
        if (prefs(context).getString(KEY_MODE, null) == "run") Mode.RUN else Mode.OPEN

    fun bookmarkId(context: Context): String? = prefs(context).getString(KEY_BOOKMARK, null)

    /** Ask before running: on unless turned off, so a stray tap in the shade runs nothing. */
    fun ask(context: Context): Boolean = prefs(context).getBoolean(KEY_ASK, true)

    fun showOutput(context: Context): Boolean = prefs(context).getBoolean(KEY_OUTPUT, true)

    fun setMode(context: Context, mode: Mode) = edit(context) { putString(KEY_MODE, if (mode == Mode.RUN) "run" else "open") }
    fun setBookmark(context: Context, id: String) = edit(context) { putString(KEY_BOOKMARK, id).putString(KEY_MODE, "run") }
    fun setAsk(context: Context, on: Boolean) = edit(context) { putBoolean(KEY_ASK, on) }
    fun setShowOutput(context: Context, on: Boolean) = edit(context) { putBoolean(KEY_OUTPUT, on) }

    private inline fun edit(context: Context, block: android.content.SharedPreferences.Editor.() -> android.content.SharedPreferences.Editor) {
        prefs(context).edit().block().apply()
        refreshTile(context)
    }

    /**
     * The bookmark a tap runs, or null when the tile opens the Shell: open mode, or run mode
     * whose bookmark was deleted (the tile then falls back to opening the Shell).
     */
    fun target(context: Context): ShellBookmarks.Bookmark? {
        if (mode(context) != Mode.RUN) return null
        val id = bookmarkId(context) ?: return null
        return ShellBookmarks.load(context).firstOrNull { it.id == id }
    }

    /**
     * Whether a tap on [bookmark] needs [moe.shizuku.manager.ui.screen.ShellTileActivity]: a
     * command already running, Shizuku stopped, Ask before running, Show the output, or a failed
     * result still on the tile ("Tap again to see the error"). Otherwise it runs with a toast.
     */
    fun needsDialog(context: Context, bookmark: ShellBookmarks.Bookmark): Boolean {
        val last = run.value
        val failedShown = last is Run.Done && !last.ok && last.bookmark.id == bookmark.id
        return isRunning() || !shizukuUp() || ask(context) || showOutput(context) || failedShown
    }

    /** Run mode is chosen but its bookmark is gone. */
    fun bookmarkGone(context: Context): Boolean =
        mode(context) == Mode.RUN && target(context) == null

    fun shizukuUp(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    /** Asks the system to redraw the tile, which it does by calling onStartListening. */
    fun refreshTile(context: Context) {
        runCatching {
            TileService.requestListeningState(context.applicationContext, ComponentName(context, ShellTileService::class.java))
        }
    }

    /* ---------- the running command ---------- */

    sealed interface Run {
        val bookmark: ShellBookmarks.Bookmark
        data class Running(override val bookmark: ShellBookmarks.Bookmark) : Run
        /** [timedOut]: stopped by the 30 s limit. [stopped]: stopped by the person. */
        data class Done(
            override val bookmark: ShellBookmarks.Bookmark,
            val exitCode: Int,
            val output: List<ShellLine>,
            val millis: Long,
            val timedOut: Boolean = false,
            val stopped: Boolean = false,
        ) : Run {
            val ok: Boolean get() = exitCode == 0 && !timedOut && !stopped
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _run = MutableStateFlow<Run?>(null)
    val run: StateFlow<Run?> = _run

    @Volatile private var session: ShellSession? = null
    private var job: Job? = null
    @Volatile private var stopAsked = false
    @Volatile private var timedOut = false

    /**
     * The face the tile showed the result on. The result stays until the shade closes after it
     * has been seen once (prototype: "Shown until the shade closes").
     */
    @Volatile var resultSeen = false

    fun isRunning(): Boolean = _run.value is Run.Running

    /** Runs [bookmark] unless something is already running. [onDone] runs on the main thread. */
    fun start(context: Context, bookmark: ShellBookmarks.Bookmark, onDone: ((Run.Done) -> Unit)? = null) {
        if (isRunning()) return
        val app = context.applicationContext
        val s = ShellSession().also { session = it }
        stopAsked = false
        timedOut = false
        resultSeen = false
        _run.value = Run.Running(bookmark)
        refreshTile(app)
        job = scope.launch {
            val started = System.currentTimeMillis()
            val lines = mutableListOf<ShellLine>()
            val watchdog = launch {
                kotlinx.coroutines.delay(TIME_LIMIT_MS)
                timedOut = true
                s.stop()
            }
            val code = withContext(Dispatchers.IO) {
                s.run(ShellBackend.SHIZUKU, bookmark.command) { line -> synchronized(lines) { lines += line } }
            }
            watchdog.cancel()
            session = null
            val done = Run.Done(
                bookmark, code, synchronized(lines) { lines.toList() },
                System.currentTimeMillis() - started, timedOut = timedOut, stopped = stopAsked && !timedOut
            )
            _run.value = done
            refreshTile(app)
            onDone?.invoke(done)
        }
    }

    fun stop() {
        stopAsked = true
        session?.stop()
    }

    /** Forgets the last result, so the tile reads "Tap to run" again. */
    fun clearResult(context: Context) {
        if (_run.value is Run.Done) {
            _run.value = null
            refreshTile(context)
        }
    }

    /** "0.4 s" */
    fun seconds(millis: Long): String = String.format(java.util.Locale.ROOT, "%.1f s", millis / 1000.0)

    /** The output as text: `$ command`, then the lines, for Copy. */
    fun transcript(done: Run.Done): String = buildString {
        append("$ ").append(done.bookmark.command)
        done.output.filter { it.kind == ShellLine.Kind.OUTPUT || it.kind == ShellLine.Kind.ERROR }
            .forEach { append('\n').append(it.text) }
    }
}
