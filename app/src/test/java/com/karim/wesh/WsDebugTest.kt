package com.karim.wesh

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.Test
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class WsDebugTest {
    @Test
    fun rawHandshake() {
        val client = OkHttpClient.Builder().protocols(listOf(okhttp3.Protocol.HTTP_1_1))
            .connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
        val gec = SecMsGec.generate()
        println("GEC=$gec")
        val cid = UUID.randomUUID().toString().replace("-", "")
        val url = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1" +
            "?TrustedClientToken=${SecMsGec.TRUSTED_CLIENT_TOKEN}&Sec-MS-GEC=$gec" +
            "&Sec-MS-GEC-Version=${SecMsGec.SEC_MS_GEC_VERSION}&ConnectionId=$cid"
        val req = Request.Builder().url(url)
            .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0")
            .header("Pragma", "no-cache")
            .header("Cache-Control", "no-cache")
            .build()
        val latch = CountDownLatch(1)
        client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                println("OPEN code=${response.code} proto=${response.protocol} headers=${response.headers}")
                ws.send("X-Timestamp:Mon Dec 27 2026 02:00:00 GMT+0000 (Coordinated Universal Time)\r\nContent-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"},\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}")
                ws.send("X-RequestId:" + UUID.randomUUID().toString().replace("-", "") + "\r\nContent-Type:application/ssml+xml\r\nX-Timestamp:Mon Dec 27 2026 02:00:00 GMT+0000 (Coordinated Universal Time)Z\r\nPath:ssml\r\n\r\n<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='en-US'><voice name='ar-EG-ShakirNeural'><prosody pitch='+0Hz' rate='+0%' volume='+0%'>السلام عليكم</prosody></voice></speak>")
            }
            override fun onMessage(ws: WebSocket, text: String) { println("TEXTFULL " + text); if (text.contains("turn.end")) { latch.countDown(); ws.close(1000, null) } }
            override fun onMessage(ws: WebSocket, bytes: okio.ByteString) { println("BIN ${bytes.size}") }
            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) { println("FAIL ${t.javaClass.name}: ${t.message} resp=${response?.code} ${response?.message}"); latch.countDown() }
            override fun onClosed(ws: WebSocket, code: Int, reason: String) { println("CLOSED $code $reason"); latch.countDown() }
        })
        latch.await(25, TimeUnit.SECONDS)
        println("done")
    }
}
