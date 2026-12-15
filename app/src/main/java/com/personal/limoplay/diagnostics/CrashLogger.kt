package com.personal.limoplay.diagnostics

import android.content.Context
import android.os.Build
import net.prototux.aare.DiagLog
import net.prototux.aare.devlog.DevLogRedactor
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure-JVM crash & runtime error log store under `filesDir/crashes`.
 */
class CrashLogStore(
    private val crashDir: File,
    private val maxCrashFiles: Int = 10,
    private val maxErrorLines: Int = 500
) {
    private val errorFile: File get() = File(crashDir, "errors.log")

    @Synchronized
    fun writeCrash(
        threadName: String,
        throwable: Throwable,
        deviceHeader: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): File {
        crashDir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date(nowMs))
        val target = File(crashDir, "crash-$stamp.log")
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val content = buildString {
            appendLine("=== LimoPlay Crash Report ===")
            appendLine("Time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date(nowMs))}")
            appendLine("Thread: $threadName")
            if (deviceHeader.isNotBlank()) appendLine(deviceHeader.trim())
            appendLine("--- Stacktrace ---")
            append(sw.toString())
        }
        target.writeText(redactMultiline(content), Charsets.UTF_8)
        pruneOldCrashes()
        return target
    }

    @Synchronized
    fun recordError(tag: String, message: String, throwable: Throwable? = null, nowMs: Long = System.currentTimeMillis()) {
        crashDir.mkdirs()
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(nowMs))
        val line = buildString {
            append("$ts [$tag] $message")
            if (throwable != null) {
                append(" | ${throwable.javaClass.simpleName}: ${throwable.message.orEmpty()}")
            }
        }
        val safeLine = DevLogRedactor.redact(line)
        val existing = if (errorFile.exists()) errorFile.readLines(Charsets.UTF_8) else emptyList()
        val merged = (existing + safeLine).takeLast(maxErrorLines)
        errorFile.writeText(merged.joinToString("\n") + "\n", Charsets.UTF_8)
    }

    @Synchronized
    fun listCrashFiles(): List<File> =
        crashDir.listFiles { f -> f.isFile && f.name.startsWith("crash-") && f.name.endsWith(".log") }
            ?.sortedByDescending { it.name }
            .orEmpty()

    @Synchronized
    fun latestCrashFile(): File? = listCrashFiles().firstOrNull()

    @Synchronized
    fun hasUnviewedCrash(lastViewedFileName: String?): Boolean {
        val latest = latestCrashFile() ?: return false
        return latest.name != lastViewedFileName
    }

    @Synchronized
    fun readRecentErrors(): String =
        if (errorFile.exists()) errorFile.readText(Charsets.UTF_8) else ""

    @Synchronized
    fun clearAll() {
        crashDir.listFiles()?.forEach { it.delete() }
    }

    private fun pruneOldCrashes() {
        val files = listCrashFiles()
        if (files.size > maxCrashFiles) {
            files.drop(maxCrashFiles).forEach { it.delete() }
        }
    }

    private fun redactMultiline(text: String): String =
        text.lineSequence().joinToString("\n") { DevLogRedactor.redact(it) }
}

/**
 * Global uncaught exception + non-fatal error recorder for LimoPlay.
 */
object CrashLogger {
    @Volatile
    private var store: CrashLogStore? = null

    @Volatile
    private var installed = false

    @Synchronized
    fun install(context: Context) {
        val appCtx = context.applicationContext
        val s = CrashLogStore(File(appCtx.filesDir, "crashes"))
        store = s
        if (installed) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val header = "Device: ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                s.writeCrash(thread.name, throwable, header)
                DiagLog.add(DevLogRedactor.redact("FATAL [${thread.name}]: ${throwable.javaClass.simpleName}: ${throwable.message}"))
            }
            previous?.uncaughtException(thread, throwable)
        }
        installed = true
    }

    fun recordError(tag: String, message: String, throwable: Throwable? = null) {
        runCatching {
            store?.recordError(tag, message, throwable)
            DiagLog.add(DevLogRedactor.redact("ERR [$tag] $message${throwable?.message?.let { ": $it" }.orEmpty()}"))
        }
    }

    fun listCrashFiles(context: Context): List<File> = ensureStore(context).listCrashFiles()

    fun latestCrashFile(context: Context): File? = ensureStore(context).latestCrashFile()

    fun hasUnviewedCrash(context: Context, lastViewedName: String?): Boolean =
        ensureStore(context).hasUnviewedCrash(lastViewedName)

    fun readRecentErrors(context: Context): String = ensureStore(context).readRecentErrors()

    fun clearAll(context: Context) = ensureStore(context).clearAll()

    private fun ensureStore(context: Context): CrashLogStore =
        store ?: CrashLogStore(File(context.applicationContext.filesDir, "crashes")).also { store = it }
}
