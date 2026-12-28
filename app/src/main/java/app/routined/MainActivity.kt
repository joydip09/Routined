package app.routined

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.AtomicFile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val worker = Executors.newSingleThreadExecutor()
    private var schedule by mutableStateOf<Schedule?>(null)
    private var status by mutableStateOf("Choose a version 1 Markdown routine to get started.")
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                getPreferences(MODE_PRIVATE).edit().putString("source", uri.toString()).apply()
                refresh(uri)
            } catch (e: SecurityException) { status = "Unable to keep access to this file. Choose another document." }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        worker.execute {
            val file = AtomicFile(File(filesDir, "last-valid.md"))
            try {
                val cached = file.openRead().bufferedReader().use { it.readText() }
                val parsed = RoutineParser.parse(cached)
                runOnUiThread { schedule = parsed; status = "Showing last valid routine." }
            } catch (_: Exception) { /* no cached routine yet */ }
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)) {
                        Text("Routined", style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(status, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { picker.launch(arrayOf("text/markdown", "text/plain", "*/*")) }) { Text("Choose file") }
                            OutlinedButton(onClick = { sourceUri()?.let(::refresh) ?: run { status = "Choose a file first." } }) { Text("Refresh") }
                        }
                        Spacer(Modifier.height(16.dp))
                        val current = schedule
                        if (current == null) {
                            Text("No routine loaded. See the format guide for a sample.")
                        } else {
                            Text("Weekly routine · ${current.timezone.id}", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            if (current.classes.isEmpty()) Text("No classes in this routine.")
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(current.classes) { lesson ->
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text("${lesson.day.name.lowercase().replaceFirstChar { it.uppercase() }} · ${lesson.start}–${lesson.end}", style = MaterialTheme.typography.labelLarge)
                                            Text("${lesson.course} · ${lesson.courseName}", style = MaterialTheme.typography.titleMedium)
                                            Text(lesson.lecturers)
                                            Text(lesson.location)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    override fun onResume() { super.onResume(); sourceUri()?.let(::refresh) }
    override fun onDestroy() { worker.shutdown(); super.onDestroy() }
    private fun sourceUri(): Uri? = getPreferences(MODE_PRIVATE).getString("source", null)?.let(Uri::parse)
    private fun refresh(uri: Uri) {
        status = "Checking source…"
        worker.execute {
            try {
                val input = contentResolver.openInputStream(uri) ?: error("File unavailable")
                val bytes = input.use { stream ->
                    val buffer = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        require(out.size() + count <= 1_000_000) { "File exceeds 1 MB" }
                        out.write(buffer, 0, count)
                    }
                    out.toByteArray()
                }
                val markdown = bytes.toString(Charsets.UTF_8)
                val parsed = RoutineParser.parse(markdown)
                val file = AtomicFile(File(filesDir, "last-valid.md"))
                val output = file.startWrite()
                try { output.write(bytes); file.finishWrite(output) } catch (e: Exception) { file.failWrite(output); throw e }
                runOnUiThread { if (!isFinishing && !isDestroyed) { schedule = parsed; status = "Source synced." } }
            } catch (e: Exception) {
                runOnUiThread { if (!isFinishing && !isDestroyed) status = "Sync failed: ${e.message ?: "cannot read document"}. Showing last valid routine, if available." }
            }
        }
    }
}
