package com.example

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.VectorDrawable
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherIconTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `adaptive launcher icons declare foreground background and monochrome layers`() {
        val appInfo = context.applicationInfo
        assertEquals(R.mipmap.ic_launcher, appInfo.icon)

        listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round).forEach { resId ->
            val drawable = ContextCompat.getDrawable(context, resId)
            assertTrue("Expected AdaptiveIconDrawable for $resId", drawable is AdaptiveIconDrawable)
            val adaptive = drawable as AdaptiveIconDrawable
            assertTrue(
                "Background must be VectorDrawable",
                adaptive.background is VectorDrawable
            )
            assertTrue(
                "Foreground must be VectorDrawable instead of nested padded LayerDrawable",
                adaptive.foreground is VectorDrawable
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                assertNotNull("Monochrome layer must be present on API 33+", adaptive.monochrome)
                assertTrue(
                    "Monochrome must be VectorDrawable",
                    adaptive.monochrome is VectorDrawable
                )
            }
        }
    }

    @Test
    fun `adaptive layers match 108dp square intrinsic dimensions`() {
        val bg = ContextCompat.getDrawable(context, R.drawable.ic_launcher_background) as VectorDrawable
        val fg = ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground) as VectorDrawable
        val mono = ContextCompat.getDrawable(context, R.drawable.ic_launcher_monochrome) as VectorDrawable

        assertTrue(fg.intrinsicWidth > 0)
        assertEquals(fg.intrinsicWidth, fg.intrinsicHeight)
        assertEquals(fg.intrinsicWidth, bg.intrinsicWidth)
        assertEquals(fg.intrinsicHeight, bg.intrinsicHeight)
        assertEquals(fg.intrinsicWidth, mono.intrinsicWidth)
        assertEquals(fg.intrinsicHeight, mono.intrinsicHeight)
    }

    @Test
    fun `foreground and monochrome artwork fill 66dp safe zone centered at 54dp without clipping`() {
        listOf(R.drawable.ic_launcher_foreground, R.drawable.ic_launcher_monochrome).forEach { resId ->
            val parser = context.resources.getXml(resId)
            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            var pathCount = 0

            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "path") {
                    val pathData = parser.getAttributeValue(
                        "http://schemas.android.com/apk/res/android",
                        "pathData"
                    ) ?: continue
                    pathCount++
                    val coords = extractPathPoints(pathData)
                    coords.forEach { (x, y) ->
                        minX = minOf(minX, x)
                        maxX = maxOf(maxX, x)
                        minY = minOf(minY, y)
                        maxY = maxOf(maxY, y)
                    }
                }
            }

            assertTrue("Expected 3 vector paths in $resId", pathCount == 3)
            // Safe zone is [21, 87] (66dp diameter centered at 54dp) inside 108dp canvas.
            assertTrue("minX=$minX should stay inside safe zone >= 20.5", minX >= 20.5f)
            assertTrue("maxX=$maxX should stay inside safe zone <= 87.5", maxX <= 87.5f)
            assertTrue("minY=$minY should stay inside safe zone >= 24.0", minY >= 24.0f)
            assertTrue("maxY=$maxY should stay inside safe zone <= 84.0", maxY <= 84.0f)

            val spanX = maxX - minX
            assertTrue("Artwork horizontal span ($spanX dp) should fill safe zone (~64-66dp)", spanX >= 63.5f)
            val centerX = (minX + maxX) / 2f
            val centerY = (minY + maxY) / 2f
            assertEquals("Center X should match 54dp", 54f, centerX, 0.5f)
            assertEquals("Center Y should match 54dp", 54f, centerY, 0.5f)
        }
    }

    @Test
    fun `about screen brand mark remains available and renders non-empty`() {
        val brandMark = ContextCompat.getDrawable(context, R.drawable.ic_deviceinfo_mark_1796660230747)
        assertNotNull(brandMark)
        assertTrue(brandMark!!.intrinsicWidth > 0 && brandMark.intrinsicHeight > 0)
    }

    @Test
    fun `legacy density mipmaps inflate cleanly across all densities`() {
        val densities = listOf(160, 240, 320, 480, 640)
        densities.forEach { dpi ->
            val config = Configuration(context.resources.configuration).apply {
                densityDpi = dpi
            }
            val densityContext = context.createConfigurationContext(config)
            val square = ContextCompat.getDrawable(densityContext, R.mipmap.ic_launcher)
            val round = ContextCompat.getDrawable(densityContext, R.mipmap.ic_launcher_round)
            assertNotNull(square)
            assertNotNull(round)

            val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            square!!.setBounds(0, 0, 192, 192)
            square.draw(canvas)
            assertEquals(192, bitmap.width)
            bitmap.recycle()
        }
    }

    private fun extractPathPoints(pathData: String): List<Pair<Float, Float>> {
        val points = mutableListOf<Pair<Float, Float>>()
        val regex = Regex("""([MLA])\s+([^MLA Z]+)""")
        regex.findAll(pathData).forEach { match ->
            val cmd = match.groupValues[1]
            val nums = Regex("""-?\d+(?:\.\d+)?""")
                .findAll(match.groupValues[2])
                .map { it.value.toFloat() }
                .toList()
            when (cmd) {
                "M", "L" -> if (nums.size >= 2) points += nums[0] to nums[1]
                "A" -> if (nums.size >= 7) points += nums[5] to nums[6]
            }
        }
        return points
    }
}
