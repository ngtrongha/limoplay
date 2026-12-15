package com.personal.limoplay.diagnostics

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import net.prototux.aare.BuildConfig
import net.prototux.aare.DiagLog
import net.prototux.aare.devlog.DevLog
import net.prototux.aare.devlog.DevLogRedactor
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Packages crash reports, runtime errors, DiagLog, DevLog, redacted logcat tail,
 * and HyperOS/Android 17 environment summary into a single shareable `.zip` bundle.
 */
object DiagnosticBundleExporter {

    fun writeZipBundle(out: OutputStream, entries: Map<String, ByteArray>) {
        ZipOutputStream(out).use { zos ->
            entries.toSortedMap().forEach { (name, bytes) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
    }

    fun collectBundleEntries(context: Context): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        entries["summary.txt"] = EnvironmentInspector.formatEnvironmentSummary(context).toByteArray(Charsets.UTF_8)

        val diagLines = DiagLog.lines.value
        if (diagLines.isNotEmpty()) {
            entries["connection.log"] = diagLines.joinToString("\n") { DevLogRedactor.redact(it) }.toByteArray(Charsets.UTF_8)
        } else {
            val connFile = File(context.filesDir, "connection.log")
            if (connFile.exists()) {
                val redacted = connFile.readLines(Charsets.UTF_8).joinToString("\n") { DevLogRedactor.redact(it) }
                entries["connection.log"] = redacted.toByteArray(Charsets.UTF_8)
            }
        }

        CrashLogger.listCrashFiles(context).forEach { crashFile ->
            runCatching {
                entries["crashes/${crashFile.name}"] = crashFile.readBytes()
            }
        }
        val recentErrors = CrashLogger.readRecentErrors(context)
        if (recentErrors.isNotBlank()) {
            entries["crashes/errors.log"] = recentErrors.toByteArray(Charsets.UTF_8)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val baos = ByteArrayOutputStream()
                if (DevLog.export(context, baos) && baos.size() > 0) {
                    entries["devlog.txt"] = baos.toByteArray()
                }
            }
        }

        val logcatTail = captureRedactedLogcatTail()
        if (logcatTail.isNotBlank()) {
            entries["logcat-tail.txt"] = logcatTail.toByteArray(Charsets.UTF_8)
        }
        return entries
    }

    fun exportToStream(context: Context, out: OutputStream) {
        val entries = collectBundleEntries(context)
        writeZipBundle(out, entries)
    }

    fun createShareableZip(context: Context): File {
        val dir = File(context.cacheDir, "logs").apply { mkdirs() }
        pruneOldZips(dir, keep = 2)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "limoplay-logs-$stamp.zip")
        outFile.outputStream().use { exportToStream(context, it) }
        return outFile
    }

    fun shareZip(context: Context, zipFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            zipFile
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "LimoPlay Diagnostic Logs (${zipFile.name})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Chia sẻ file log LimoPlay").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun pruneOldZips(dir: File, keep: Int) {
        val zips = dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        if (zips.size > keep) {
            zips.drop(keep).forEach { it.delete() }
        }
    }

    private fun captureRedactedLogcatTail(): String {
        return runCatching {
            val proc = ProcessBuilder(
                "logcat", "-d", "-t", "800", "-v", "threadtime", "-b", "main", "-b", "system", "-b", "crash"
            ).redirectErrorStream(true).start()
            val finished = proc.waitFor(3, TimeUnit.SECONDS)
            val raw = proc.inputStream.bufferedReader(Charsets.UTF_8).readText()
            if (!finished) proc.destroyForcibly()
            raw.lineSequence().joinToString("\n") { DevLogRedactor.redact(it) }
        }.getOrElse { ex ->
            "logcat unavailable: ${ex.javaClass.simpleName}: ${ex.message}"
        }
    }
}
