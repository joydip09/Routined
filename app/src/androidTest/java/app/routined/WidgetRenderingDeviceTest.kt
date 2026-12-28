package app.routined

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

private class FixtureWidget(private val design: WidgetDesign) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val p = palette(context, AppearanceSettings("Dark", "Ocean"))
            WidgetLayout(WidgetSummary("NEXT CLASS", "Digital Signal Processing", "", "", "EE 301", "AR", "Dr. Alex Rivera", "Studio 04", "Tue, 9 Mar · 09:00–10:00"),
                design, androidx.compose.ui.graphics.lerp(p.surfaceContainer,p.primary,.065f), p.onSurface, p.primary)
        }
    }
}

@RunWith(AndroidJUnit4::class)
class WidgetRenderingDeviceTest {
    @Test fun fourWidgetSizesRenderTheirExpectedInformation() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assertTrue("Use -PisolatedDeviceTest=true", context.packageName.endsWith(".integration"))
        val cases = listOf(
            Triple(WidgetDesign.STRIP, DpSize(350.dp, 70.dp), listOf("NEXT CLASS", "EE 301", "AR", "Studio 04")),
            Triple(WidgetDesign.STANDARD, DpSize(350.dp, 174.dp), listOf("NEXT CLASS", "Digital Signal Processing", "Dr. Alex Rivera", "Studio 04")),
            Triple(WidgetDesign.FUNKY, DpSize(258.dp, 174.dp), listOf("NEXT CLASS", "EE 301", "AR")),
            Triple(WidgetDesign.COMPACT, DpSize(167.dp, 174.dp), listOf("NEXT CLASS", "EE 301", "AR", "Studio 04"))
        )
        for ((design, size, expected) in cases) {
            val remote = FixtureWidget(design).compose(context, size = size)
            val strings = mutableListOf<String>()
            instrumentation.runOnMainSync {
                fun visit(view: View) {
                    if (view is TextView) strings.add(view.text.toString())
                    if (view is ViewGroup) for (i in 0 until view.childCount) visit(view.getChildAt(i))
                }
                val view=remote.apply(context, FrameLayout(context))
                val density=context.resources.displayMetrics.density
                val w=(size.width.value*density).toInt(); val h=(size.height.value*density).toInt()
                fun spec(px:Int)=View.MeasureSpec.makeMeasureSpec(px,View.MeasureSpec.EXACTLY)
                view.measure(spec(w),spec(h)); view.layout(0,0,w,h)
                val bitmap=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888)
                val canvas=android.graphics.Canvas(bitmap)
                canvas.clipPath(android.graphics.Path().apply { addRoundRect(0f,0f,w.toFloat(),h.toFloat(),24*density,24*density,android.graphics.Path.Direction.CW) })
                view.draw(canvas)
                context.openFileOutput("${design.name.lowercase()}.png",0).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                visit(view)
            }
            expected.forEach { expectedText ->
                assertTrue("$design did not render $expectedText: $strings", strings.any { expectedText in it })
            }
        }
    }
}
