package app.routined

import android.content.Intent
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class GuidanceDeviceTest {
    @Test fun largeTextRowIsOneAccessibleAction() {
        val inst=InstrumentationRegistry.getInstrumentation()
        val c=inst.targetContext
        require(c.packageName.endsWith(".integration"))
        val activity=inst.startActivitySync(Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
        val calls=AtomicInteger()
        val title="Semester & weekly days off"
        val ui=inst.uiAutomation
        try {
            inst.runOnMainSync {
                activity.setContent {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density,2f)) {
                        MaterialTheme {
                            Surface(Modifier.widthIn(max=280.dp).fillMaxHeight()) {
                                Column(Modifier.safeDrawingPadding().widthIn(max=280.dp)) {
                                    var expanded by remember { mutableStateOf(false) }
                                    NavRow(title,"Spring semester",if(expanded) Cue.COLLAPSE else Cue.EXPAND) {
                                        calls.incrementAndGet();expanded=!expanded
                                    }
                                    if(expanded) Text("Details visible")
                                }
                            }
                        }
                    }
                }
            }
            fun find(text:String):AccessibilityNodeInfo {
                fun visit(node:AccessibilityNodeInfo):AccessibilityNodeInfo? {
                    if(node.text?.toString()==text && node.packageName==c.packageName) return node
                    for(i in 0 until node.childCount) node.getChild(i)?.let(::visit)?.let { return it }
                    return null
                }
                repeat(40) {
                    ui.rootInActiveWindow?.let(::visit)?.let { return it }
                    Thread.sleep(100)
                }
                error("Not found: $text")
            }
            var row=find(title)
            while(!row.isClickable) row=requireNotNull(row.parent)
            val bounds=Rect().also { row.getBoundsInScreen(it) }
            assertTrue(bounds.height()>=48*c.resources.displayMetrics.density)
            assertTrue(row.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            find("Details visible")
            assertEquals(1,calls.get())
        } finally { inst.runOnMainSync { activity.finish() } }
    }
}
