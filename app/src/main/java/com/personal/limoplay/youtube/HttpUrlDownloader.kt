package com.personal.limoplay.youtube

import com.personal.limoplay.diagnostics.CrashLogger
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight [Downloader] for NewPipeExtractor using [HttpURLConnection].
 */
class HttpUrlDownloader : Downloader() {

    @Throws(IOException::class)
    override fun execute(request: Request): Response {
        val url = URL(request.url())
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = request.httpMethod()
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            request.headers().forEach { (k, values) ->
                values.forEach { v -> addRequestProperty(k, v) }
            }
            val body = request.dataToSend()
            if (body != null && body.isNotEmpty()) {
                doOutput = true
                outputStream.use { it.write(body) }
            }
        }

        return try {
            val code = conn.responseCode
            val msg = conn.responseMessage.orEmpty()
            val stream = if (code in 200..399) conn.inputStream else conn.errorStream
            val bodyText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            Response(code, msg, conn.headerFields, bodyText, conn.url.toString())
        } catch (ex: IOException) {
            CrashLogger.recordError("YouTubeHTTP", "Request failed: ${request.url()}", ex)
            throw ex
        } finally {
            conn.disconnect()
        }
    }
}
