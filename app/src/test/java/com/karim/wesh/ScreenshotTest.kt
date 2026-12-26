package com.karim.wesh

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * بترسم شاشات التطبيق الحقيقية لصور PNG عشان نتأكد بعيننا من الوش والتعبيرات.
 * الملفات بتطلع في app/build/screenshots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val shotWidth = 1233
    private val shotHeight = 2673

    private val chat = listOf(
        ChatLine(Speaker.USER, "إزيك يا وش"),
        ChatLine(Speaker.WESH, "أهلاً يا كريم، أنا تمام. إنت عامل إيه النهاردة؟")
    )

    private fun capture(name: String, state: WeshState) {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeshTheme {
                    WeshScreen(state = state, onMicClick = {}, onSettingsClick = {})
                }
            }
        }
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()

        val decor: View = rule.activity.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(shotWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(shotHeight, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, shotWidth, shotHeight)
        shadowOf(Looper.getMainLooper()).idle()

        val bitmap = Bitmap.createBitmap(shotWidth, shotHeight, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))

        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun neutral() = capture(
        "01-neutral",
        WeshState(expression = Expression.NEUTRAL, status = Status.IDLE, lines = chat, engine = "Groq")
    )

    @Test
    fun speaking() = capture(
        "02-speaking",
        WeshState(
            expression = Expression.SPEAKING,
            status = Status.SPEAKING,
            lines = chat + ChatLine(Speaker.WESH, "النهاردة الجو حلو، تحب نخرج شوية؟"),
            engine = "Groq"
        )
    )

    @Test
    fun happy() = capture(
        "03-happy",
        WeshState(
            expression = Expression.HAPPY,
            status = Status.SPEAKING,
            lines = listOf(
                ChatLine(Speaker.USER, "خدت الشغل اللي كنت مستنيه"),
                ChatLine(Speaker.WESH, "مبروك يا كريم! ده خبر جامد بجد.")
            ),
            engine = "Groq"
        )
    )

    @Test
    fun angry() = capture(
        "04-angry",
        WeshState(
            expression = Expression.ANGRY,
            status = Status.SPEAKING,
            lines = listOf(
                ChatLine(Speaker.USER, "الإنترنت قطع تاني وأنا بخلص"),
                ChatLine(Speaker.WESH, "ده يغيظ بجد. خد نفسك وجرب تاني بعد شوية.")
            ),
            engine = "Groq"
        )
    )

    @Test
    fun worried() = capture(
        "05-worried",
        WeshState(
            expression = Expression.WORRIED,
            status = Status.SPEAKING,
            lines = listOf(
                ChatLine(Speaker.USER, "حاسس إني تعبان ومش عارف أنام"),
                ChatLine(Speaker.WESH, "خير يا كريم؟ نام بدري النهاردة وأنا معاك الصبح.")
            ),
            engine = "Groq"
        )
    )

    @Test
    fun nervous() = capture(
        "06-nervous",
        WeshState(
            expression = Expression.NERVOUS,
            status = Status.SPEAKING,
            lines = listOf(
                ChatLine(Speaker.USER, "بكرة المقابلة ومفيش وقت"),
                ChatLine(Speaker.WESH, "متقلقش، لسه قدامنا الليلة. نبدأ بالحاجات المهمة؟")
            ),
            engine = "Groq"
        )
    )

    @Test
    fun needsKey() = capture(
        "07-needs-key",
        WeshState(needsKey = true)
    )

    @Test
    fun listening() = capture(
        "08-listening",
        WeshState(expression = Expression.NEUTRAL, status = Status.LISTENING, lines = chat, engine = "Groq")
    )
}
