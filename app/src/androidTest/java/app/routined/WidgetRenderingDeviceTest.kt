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

private class FixtureWidget(private val design: WidgetDesign, private val long: Boolean,private val twelve:Boolean) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val p = palette(context, AppearanceSettings("Dark", "Ocean"))
            val data = if (long) WidgetSummary("IN PROGRESS", "Laboratory for Electromechanical Systems and Instrumentation", "", "", "Math 2101", "AB / XYZ", "Dr. Alex Rivera / Dr. Morgan Clarke", "Engineering Laboratory Building, LE-101", "Thu, 29 Dec · 10:40–11:30")
                else WidgetSummary("NEXT CLASS", "Digital Signal Processing", "", "", "EE 301", "AR", "Dr. Alex Rivera", "Studio 04", "Tue, 9 Mar · 09:00–10:00")
            val sample=if(twelve) data.copy(time=data.time.substringBefore(" · ")+" · 11:40 AM–12:30 PM") else data
            WidgetLayout(if (long) sample.copy(nextLine="Next · 11:30 · EE 302 · Lab 5",nextTarget=ClassTarget(1800000000L,"EE 302")) else sample,
                design, androidx.compose.ui.graphics.lerp(p.surfaceContainer,p.primary,.065f), p.onSurface, p.primary, context.resources.configuration.fontScale)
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
            Triple(WidgetDesign.STRIP, DpSize(350.dp, 116.dp), listOf("NEXT CLASS", "EE 301", "AR", "Studio 04")),
            Triple(WidgetDesign.STANDARD, DpSize(350.dp, 247.dp), listOf("NEXT CLASS", "Digital Signal Processing", "Dr. Alex Rivera", "Studio 04")),
            Triple(WidgetDesign.FUNKY, DpSize(258.dp, 247.dp), listOf("NEXT CLASS", "EE 301", "AR")),
            Triple(WidgetDesign.COMPACT, DpSize(167.dp, 247.dp), listOf("NEXT CLASS", "EE 301", "AR", "Studio 04"))
        )
        for(twelve in listOf(false,true)) for (long in listOf(false,true)) for ((design, size, expected) in cases) {
            val remote = FixtureWidget(design,long,twelve).compose(context, size = size)
            val strings = mutableListOf<String>()
            val bounds = android.graphics.Rect()
            val clipped = mutableListOf<String>()
            instrumentation.runOnMainSync {
                fun visit(view: View) {
                    if (view is TextView) {
                        strings.add(view.text.toString())
                        var y=0; var node:View?=view
                        while(node!=null) { y+=node.top; node=node.parent as? View }
                        bounds.union(0,y,view.width,y+view.height)
                        if (view.height==0 || (0 until view.lineCount).any { view.layout.getEllipsisCount(it)>0 }) clipped.add(view.text.toString())
                    }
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
                val prefix=if(long) "long-" else ""
                context.openFileOutput("$prefix${design.name.lowercase()}.png",0).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                visit(view)
            }
            val height=size.height.value*context.resources.displayMetrics.density
            assertTrue("$design text fills only ${bounds.height()/height}",bounds.height()>=height*.72f)
            assertTrue("$design truncated $clipped",clipped.isEmpty() && bounds.bottom<=height)
            val required=if(long) listOf("IN PROGRESS", "Math 2101", "29 Dec", "10:40–11:30") +
                if(design==WidgetDesign.STANDARD) listOf("Instrumentation","Morgan Clarke","Engineering Laboratory Building, LE-101","Next · 11:30 · EE 302 · Lab 5") else listOf("AB / XYZ")
                else expected + listOf("9 Mar","09:00–10:00")
            assertEquals(long && design==WidgetDesign.STANDARD,strings.any { it.startsWith("Next ·") })
            val checks=if(twelve) required.filterNot { "–" in it }+listOf("11:40 AM","12:30 PM") else required
            checks.forEach { expectedText ->
                assertTrue("$design did not render $expectedText: $strings", strings.any { expectedText in it })
            }
        }
    }
}
