package moe.shizuku.manager.install

import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.coroutines.resumeWithException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import moe.shizuku.manager.files.PrivilegedFiles
import moe.shizuku.manager.utils.ShizukuStateMachine
import moe.shizuku.manager.utils.ExternalApkInstaller

/**
 * Reading a package somebody picked or another app handed over, shared by the App installer and
 * the "Install with Shizuku" dialog. Upstream 14cd6649's reader, moved out of the screen so both
 * use the same cancellable path.
 */
internal object DocumentRead {

    /** A provider may also return a pipe; poll in short steps so leaving can cancel a silent read. */
    suspend fun read(context: Context, uri: Uri, read: suspend (InputStream) -> Unit) {
        val job = currentCoroutineContext()
        val descriptor = withTimeoutOrNull(15_000L) {
            Dispatchers.IO.providerCall { signal ->
                // Hold this slot until the provider returns, even if the caller has timed out.
                val authority = uri.authority.orEmpty()
                if (!opening.add(authority)) throw IOException("Document provider is busy")
                try {
                    context.contentResolver.openAssetFileDescriptor(uri, "r", signal)
                } finally {
                    opening.remove(authority)
                }
            }
        } ?: throw IOException("Could not open document")
        descriptor.use {
            val poll = arrayOf(StructPollfd().apply {
                fd = descriptor.fileDescriptor
                events = (OsConstants.POLLIN or OsConstants.POLLHUP or OsConstants.POLLERR).toShort()
            })
            val input = object : FilterInputStream(descriptor.createInputStream()) {
                private var remaining = descriptor.declaredLength

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    // A pipe writer can stay open after the last byte of a fixed-length asset.
                    if (length == 0) return 0
                    if (remaining == 0L) return -1
                    while (Os.poll(poll, 100) == 0) job.ensureActive()
                    val count = super.read(buffer, offset, length)
                    if (remaining > 0 && count > 0) remaining -= count
                    return count
                }
            }
            input.use { read(it) }
        }
    }

    /** The document's display name and size, or nulls when the provider will not say in time. */
    suspend fun meta(context: Context, uri: Uri): Pair<String?, Long?> = withTimeoutOrNull(1500L) {
        nameQueries.providerCall { signal ->
            runCatching {
                val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
                context.contentResolver.query(uri, columns, null, null, null, signal)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null to null
                    val n = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val s = cursor.getColumnIndex(OpenableColumns.SIZE)
                    (if (n >= 0) cursor.getString(n) else null) to
                        (if (s >= 0 && !cursor.isNull(s)) cursor.getLong(s) else null)
                }
            }.getOrNull() ?: (null to null)
        }
    } ?: (null to null)

    /** The app that holds the document ("Files", "Downloads"), from the provider's own label. */
    fun from(context: Context, uri: Uri): String? = runCatching {
        val pm = context.packageManager
        val info = pm.resolveContentProvider(uri.authority ?: return null, 0) ?: return null
        info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
            ?: info.applicationInfo.loadLabel(pm).toString()
    }.getOrNull()

    /**
     * Opens [uri] as an installer [ExternalApkInstaller.Source], copied where the installer can
     * read it. Returns the source, its size and the app it came from; throws when unreadable.
     */
    suspend fun open(context: Context, uri: Uri): Picked {
        var source: ExternalApkInstaller.Source? = null
        try {
            return withContext(Dispatchers.IO) {
                val (name, size) = meta(context, uri)
                val selection = ExternalApkInstaller.Source(name?.takeIf { it.isNotBlank() } ?: "package")
                source = selection
                if (ShizukuStateMachine.isRunning()) {
                    selection.prepare(context) { consume -> read(context, uri, consume) }
                } else {
                    // Staging needs the shell; with Shizuku stopped keep a private copy so the
                    // dialog can still show details and hand the file to Android's installer.
                    read(context, uri) { selection.cache(context, it) }
                }
                Picked(selection, size ?: sizeOf(selection), from(context, uri))
            }
        } catch (e: Exception) {
            source?.release()
            throw e
        }
    }

    data class Picked(val source: ExternalApkInstaller.Source, val size: Long?, val from: String?)

    /** Bytes of the copy the installer will use: the cached snapshot, else the staged shell file. */
    fun sizeOf(source: ExternalApkInstaller.Source): Long? = runCatching {
        source.cached?.length() ?: PrivilegedFiles.openRead(source.target).use { it.statSize }
    }.getOrNull()?.takeIf { it > 0 }

    /** One `.apk` inside a split archive: its entry name and uncompressed size. */
    data class Part(val file: String, val size: Long)

    /** The apks inside a split archive, base first; empty for a single apk or an unreadable file. */
    suspend fun parts(source: ExternalApkInstaller.Source): List<Part> = withContext(Dispatchers.IO) {
        runCatching {
            val found = ArrayList<Part>()
            val cached = source.cached
            if (cached != null) {
                if (cached.extension.equals("apk", true)) return@runCatching emptyList()
                ZipFile(cached).use { zip ->
                    for (e in zip.entries()) {
                        if (!e.isDirectory && e.name.endsWith(".apk", true)) found += Part(e.name.substringAfterLast('/'), e.size.coerceAtLeast(0))
                    }
                }
            } else {
                if (source.target.endsWith(".apk", true)) return@runCatching emptyList()
                PrivilegedFiles.openRead(source.target).use { pfd ->
                    ZipInputStream(ParcelFileDescriptor.AutoCloseInputStream(pfd)).use { zip ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val e = zip.nextEntry ?: break
                            if (e.isDirectory || !e.name.endsWith(".apk", true)) continue
                            var size = e.size
                            if (size < 0) {
                                size = 0
                                while (true) { val n = zip.read(buffer); if (n < 0) break; size += n }
                            }
                            found += Part(e.name.substringAfterLast('/'), size)
                        }
                    }
                }
            }
            found.sortedBy { if (it.file.startsWith("base", true)) 0 else 1 }
        }.getOrDefault(emptyList())
    }

    /** A file's name for display; a cached snapshot has a temp name, so the source's own wins. */
    fun displayName(source: ExternalApkInstaller.Source): String = source.name.substringAfterLast('/')

    // A provider can ignore CancellationSignal after a name lookup times out. Those calls must not
    // occupy the workers that open documents from other providers.
    private val nameQueries = Dispatchers.IO.limitedParallelism(2)
    private val opening = ConcurrentHashMap.newKeySet<String>()

    private suspend fun <T> CoroutineDispatcher.providerCall(call: (CancellationSignal) -> T): T =
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            dispatch(continuation.context) {
                if (!continuation.isActive) return@dispatch
                val value = try {
                    call(signal)
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                    return@dispatch
                }
                continuation.resume(value) { _, late, _ -> runCatching { (late as? AutoCloseable)?.close() } }
            }
        }
}

/**
 * A package the "Install with Shizuku" dialog hands to the App installer ("More options",
 * "Details"). The installer takes it once and then owns the source.
 */
internal object InstallerHandoff {
    private var pending: DocumentRead.Picked? = null
    private var outcome: AppInstall.Outcome? = null

    /** Bumped on every hand-over, so an App installer already on screen takes the new one too. */
    var version by mutableIntStateOf(0)
        private set

    @Synchronized
    fun give(picked: DocumentRead.Picked, result: AppInstall.Outcome?) {
        pending?.source?.release()
        pending = picked
        outcome = result
        version++
    }

    @Synchronized
    fun take(): Pair<DocumentRead.Picked, AppInstall.Outcome?>? {
        val picked = pending ?: return null
        val result = outcome
        pending = null
        outcome = null
        return picked to result
    }
}
