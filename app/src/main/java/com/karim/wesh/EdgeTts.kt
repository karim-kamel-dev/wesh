package com.karim.wesh

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** أصوات Edge العصبية المصرية. */
data class EdgeVoice(val id: String, val label: String) {
    companion object {
        val SHAKIR = EdgeVoice("ar-EG-ShakirNeural", "شاكر")
        val SALMA = EdgeVoice("ar-EG-SalmaNeural", "سلمى")
        val ALL = listOf(SHAKIR, SALMA)
        fun byId(id: String?): EdgeVoice = ALL.firstOrNull { it.id == id } ?: SHAKIR
    }
}

/**
 * عميل لصوت Edge العصبي (edge-tts) على WebSocket مباشرة من غير أي مكتبة بايثون.
 * بيبعت SSML، بيلمّ شرايح mp3 من الرد، ويرجّعها بايتس.
 */
class EdgeTts(private val client: OkHttpClient = defaultClient()) {

    companion object {
        private const val BASE = "speech.platform.bing.com/consumer/speech/synthesize/readaloud"
        private const val ORIGIN = "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold"
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    suspend fun synthesize(text: String, voice: EdgeVoice, ratePercent: Int): ByteArray {
        var lastError: Exception? = null
        for (attempt in 0 until 2) {
            try {
                return synthesizeOnce(text, voice, ratePercent)
            } catch (e: Exception) {
                lastError = e
                if (attempt == 0) kotlinx.coroutines.delay(700)
            }
        }
        throw lastError ?: RuntimeException("فشل الاتصال بإيدج")
    }

    private suspend fun synthesizeOnce(text: String, voice: EdgeVoice, ratePercent: Int): ByteArray =
        withTimeout(30_000) {
            suspendCancellableCoroutine { cont ->
                val connectionId = UUID.randomUUID().toString().replace("-", "")
                val url = "wss://$BASE/edge/v1" +
                    "?TrustedClientToken=${SecMsGec.TRUSTED_CLIENT_TOKEN}" +
                    "&Sec-MS-GEC=${SecMsGec.generate()}" +
                    "&Sec-MS-GEC-Version=${SecMsGec.SEC_MS_GEC_VERSION}" +
                    "&ConnectionId=$connectionId"

                val request = Request.Builder()
                    .url(url)
                    .header("Origin", ORIGIN)
                    .header("User-Agent", USER_AGENT)
                    .header("Pragma", "no-cache")
                    .header("Cache-Control", "no-cache")
                    .header("Accept-Encoding", "gzip, deflate, br")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()

                val audio = ByteArrayOutputStream()
                var finished = false

                fun finish(error: Throwable? = null) {
                    if (finished) return
                    finished = true
                    if (error != null) cont.resumeWithException(error)
                    else cont.resume(audio.toByteArray())
                }

                val socket = client.newWebSocket(request, object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val date = rfc1123()
                        val config = "X-Timestamp:$date\r\n" +
                            "Content-Type:application/json; charset=utf-8\r\n" +
                            "Path:speech.config\r\n\r\n" +
                            "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":" +
                            "{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"}," +
                            "\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}"
                        val requestId = UUID.randomUUID().toString().replace("-", "")
                        val rate = if (ratePercent >= 0) "+$ratePercent%" else "$ratePercent%"
                        val ssml = "X-RequestId:$requestId\r\n" +
                            "Content-Type:application/ssml+xml\r\n" +
                            "X-Timestamp:${date}Z\r\n" +
                            "Path:ssml\r\n\r\n" +
                            "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='en-US'>" +
                            "<voice name='${voice.id}'><prosody pitch='+0Hz' rate='$rate' volume='+0%'>" +
                            escape(text) +
                            "</prosody></voice></speak>"
                        webSocket.send(config)
                        webSocket.send(ssml)
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        if (text.contains("Path:turn.end")) {
                            webSocket.close(1000, null)
                            if (audio.size() == 0) finish(RuntimeException("مفيش صوت من إيدج"))
                            else finish()
                        }
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: okio.ByteString) {
                        val data = bytes.toByteArray()
                        if (data.size < 2) return
                        val headerLength = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
                        val headerEnd = 2 + headerLength
                        if (headerEnd > data.size) return
                        val headers = String(data, 2, headerLength, Charsets.UTF_8)
                        if (!headers.contains("Path:audio")) return
                        audio.write(data, headerEnd, data.size - headerEnd)
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        // بعض المرات السيرفر بيقفل الاتصال بشكل غير نظيف بعد ما يبعت الصوت
                        if (audio.size() > 0) finish()
                        else finish(RuntimeException(t.message ?: "فشل الاتصال بإيدج"))
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        if (audio.size() > 0) finish() else finish(RuntimeException("اتصل قفل من غير صوت"))
                    }
                })

                cont.invokeOnCancellation {
                    runCatching { socket.cancel() }
                }
            }
        }

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun rfc1123(): String =
        java.text.SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'", Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .format(java.util.Date())
}

/** بيشغّل الـ mp3 اللي رجع من إيدج. */
class EdgeTtsPlayer(private val context: Context) {

    private var player: MediaPlayer? = null

    fun play(bytes: ByteArray, onStart: () -> Unit, onDone: () -> Unit, onError: (String) -> Unit) {
        stop()
        try {
            val file = File(context.cacheDir, "wesh-reply.mp3")
            file.writeBytes(bytes)
            val mp = MediaPlayer()
            player = mp
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener {
                onStart()
                it.start()
            }
            mp.setOnCompletionListener {
                onDone()
                stop()
            }
            mp.setOnErrorListener { _, _, _ ->
                onError("مش قادر أشغل الصوت")
                stop()
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            onError(e.message ?: "مش قادر أشغل الصوت")
        }
    }

    fun stop() {
        val mp = player
        player = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }
}
