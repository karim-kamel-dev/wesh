package com.karim.wesh

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * اختبار حقيقي على خدمة إيدج: بيولّد صوت عربي ويكتبه mp3.
 * بيشتغل بس لما EDGE_TTS_LIVE=1 (عشان الـ CI ما يعتمدش على الشبكة).
 */
class EdgeTtsLiveTest {

    @Test
    fun synthesizeEgyptianArabic() {
        if (System.getenv("EDGE_TTS_LIVE") != "1") {
            println("EDGE_TTS_LIVE مش مفعّل — الاختبار الحقيقي اتجاهل")
            return
        }
        val text = "أهلاً يا كريم، أنا وش. الصوت ده من إيدج العصبي، وأنا جاهز أساعدك."
        val bytes = runBlocking { EdgeTts().synthesize(text, EdgeVoice.SHAKIR, 0) }
        println("edge mp3 bytes = " + bytes.size)
        assertTrue("mp3 صغير أوي: " + bytes.size, bytes.size > 4000)
        File("build").mkdirs()
        File("build/edge-live.mp3").writeBytes(bytes)

        val salma = runBlocking {
            delay(1500)
            EdgeTts().synthesize("إزيك يا كريم، أنا سلمى، صوت إيدج.", EdgeVoice.SALMA, -10)
        }
        println("salma mp3 bytes = " + salma.size)
        File("build/edge-live-salma.mp3").writeBytes(salma)
    }
}
