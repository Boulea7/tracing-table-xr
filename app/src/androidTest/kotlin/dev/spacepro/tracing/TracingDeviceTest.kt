package dev.spacepro.tracing

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.AndroidJUnitRunner
import dev.spacepro.measure.SurfaceHit
import dev.spacepro.measure.V3
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Replace the application so this test never registers a spatial window or starts tracking. */
class QuietTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader, className: String, context: Context): Application =
        super.newApplication(cl, Application::class.java.name, context)
}

@RunWith(AndroidJUnit4::class)
class TracingDeviceTest {
    @Test
    fun keepsAnUnavailableDocumentUntilTheUserChoosesTheSample() = runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val isolatedName = "document-recovery-test-${UUID.randomUUID()}"
        val preferences = target.getSharedPreferences(isolatedName, Context.MODE_PRIVATE)
        val context = object : ContextWrapper(target) {
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
                if (name == "reference") preferences else super.getSharedPreferences(name, mode)
        }
        val document = "content://dev.spacepro.tracing.test.unmounted/document/drawing.png"
        try {
            preferences.edit().putString("document", document).apply()
            withContext(Dispatchers.Main) {
                val library = ReferenceLibrary(context)
                withTimeout(5000) { while (library.busy) delay(10) }
                assertTrue(library.awaitingDocument)
                assertNotNull(library.detail)
                assertEquals(document, preferences.getString("document", null))
                library.useBundledReference()
                assertFalse(library.awaitingDocument)
                assertFalse(preferences.contains("document"))
                assertEquals(bundledReference(context).name, library.reference.name)
            }
        } finally {
            target.deleteSharedPreferences(isolatedName)
        }
    }

    @Test
    fun keepsThePaperCornerVisibleOnLightAndDarkBackgrounds() {
        val side = 320
        val painter = TraceReticlePainter()
        for (background in listOf(Color.rgb(248, 246, 240), Color.rgb(24, 26, 27))) {
            val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(background)
            painter.draw(canvas, side.toFloat(), side.toFloat())
            val pixels = IntArray(side * side)
            bitmap.getPixels(pixels, 0, side, 0, 0, side, side)
            val backgroundLuminance = Color.luminance(background)
            var clearPixels = 0
            var contrastingPixels = 0
            for (y in 0 until side) {
                for (x in 0 until side) {
                    val pixel = pixels[y * side + x]
                    val dx = x + .5 - side / 2
                    val dy = y + .5 - side / 2
                    // At 40 pixels/mm, the inner 1.6 mm radius must leave the underlying paper untouched.
                    if (dx * dx + dy * dy < 64.0 * 64.0) {
                        assertEquals(background, pixel)
                        clearPixels++
                    }
                    if (pixel != background) {
                        val luminance = Color.luminance(pixel)
                        val ratio = (maxOf(backgroundLuminance, luminance) + .05f) /
                            (minOf(backgroundLuminance, luminance) + .05f)
                        if (ratio >= 4.5f) contrastingPixels++
                    }
                }
            }
            assertTrue(clearPixels > 12000)
            assertTrue(contrastingPixels > 100)
        }
    }

    @Test
    fun checksReferenceAndTenCentimetresWithoutOpeningAWindow() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(Application::class.java, context.applicationContext.javaClass)
        val sample = bundledReference(context).bitmap
        val pixels = IntArray(sample.width * sample.height)
        sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
        assertTrue(pixels.any { Color.alpha(it) > 200 })
        assertTrue(pixels.any { Color.alpha(it) == 0 })

        val input = Bitmap.createBitmap(3072, 128, Bitmap.Config.ARGB_8888)
        input.setPixel(0, 0, Color.GREEN)
        val png = ByteArrayOutputStream().use { stream ->
            assertTrue(input.compress(Bitmap.CompressFormat.PNG, 100, stream))
            stream.toByteArray()
        }
        val decoded = decodeReferenceBitmap(ImageDecoder.createSource(ByteBuffer.wrap(png)))
        assertEquals(2048, decoded.width)
        assertEquals(85, decoded.height)
        assertFalse(decoded.isMutable)
        val open = Intent(Intent.ACTION_VIEW).setPackage(context.packageName)
            .setDataAndType(Uri.parse("content://example.invalid/fixture.png"), "image/png")
        assertNotNull(open.resolveActivity(context.packageManager))
        val shared = Intent(Intent.ACTION_SEND).setType("image/jpeg").setPackage(context.packageName)
        assertNotNull(shared.resolveActivity(context.packageManager))

        fun hit(x: Float, y: Float) = SurfaceHit("fixture", V3(x, y, -1f), 1f)
        val registration = PaperRegistration().add(hit(0f, .1f)).add(hit(.1f, .1f)).add(hit(0f, 0f))
        val frame = requireNotNull(registration.frame)
        assertEquals(.1f, frame.width, .00001f)
        assertEquals(.1f, frame.height, .00001f)
        assertEquals(1f, frame.normal.z, .00001f)
    }
}
