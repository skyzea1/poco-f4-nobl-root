package com.rootmypoco.munch

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val EXPECTED_KERNEL = "4.19.157-perf-g1f9b135a6fcc"
private const val EXPECTED_SHA256 = "6337bc7300c5ce760236fd60da7d06398362b4320c582c9479c4153067b37377"
private const val REMOTE_PATH = "/data/local/tmp/rootmypoco-munch-0.1"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF5FE3B3),
                    onPrimary = Color(0xFF052E22),
                    primaryContainer = Color(0xFF123D32),
                    onPrimaryContainer = Color(0xFFA5F3D8),
                    secondary = Color(0xFF65C7FF),
                    onSecondary = Color(0xFF00344D),
                    secondaryContainer = Color(0xFF12384A),
                    onSecondaryContainer = Color(0xFFBCE7FF),
                    tertiary = Color(0xFFFFB86B),
                    onTertiary = Color(0xFF442B00),
                    background = Color(0xFF0B1116),
                    onBackground = Color(0xFFE6F1F5),
                    surface = Color(0xFF121C24),
                    onSurface = Color(0xFFE6F1F5),
                    surfaceVariant = Color(0xFF1A2833),
                    onSurfaceVariant = Color(0xFFB8CBD6),
                    outline = Color(0xFF2D4350),
                    error = Color(0xFFFF6B6B),
                    onError = Color(0xFF3A0000),
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ControllerScreen()
                }
            }
        }
    }
}

private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

private fun runAutoSession(): String {
    val script = listOf(
        "printf 'id\\ngetenforce\\ncat /proc/self/status | grep -E \"Uid|Gid|CapEff\"\\necho ROOT_APP_OK\\nexit\\n' | $REMOTE_PATH auto",
        "echo NATIVE_RC=\$?",
        "echo ---TRACE---",
        "cat /data/local/tmp/gl12.log 2>/dev/null",
        "echo ---ROOT_OUTPUT---",
        "tail -n 24 /data/local/tmp/gl12.out 2>/dev/null",
    ).joinToString("\n")
    val process = ShizukuController.exec(arrayOf("sh", "-c", script))
    return try {
        val stdout = process.inputStream.bufferedReader().use { it.readText() }
        val stderr = process.errorStream.bufferedReader().use { it.readText() }
        val rc = process.waitFor()
        "remote_exit=$rc\n$stdout$stderr"
    } finally {
        if (process.isAlive) process.destroy()
    }
}

@Composable
private fun ControllerScreen() {
    val context = LocalContext.current
    val kernel = remember { System.getProperty("os.version") ?: "unknown" }
    val compatible = remember { Build.DEVICE == "munch" && kernel == EXPECTED_KERNEL }
    var shizukuStatus by remember { mutableStateOf("Checking…") }
    var status by remember { mutableStateOf("Idle — requires a clean boot") }
    var log by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refreshShizuku() {
        shizukuStatus = when {
            !ShizukuController.isRunning() -> "Not running — start Shizuku first"
            ShizukuController.isGranted() -> "Running — permission granted"
            else -> "Running — permission not granted"
        }
    }

    LaunchedEffect(Unit) { refreshShizuku() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("RootMyPoco", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("POCO F4 munch · temporary in-memory root", fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary)
        Text("v${BuildConfig.VERSION_NAME} · payload 2a934e5", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Device compatibility", fontWeight = FontWeight.Bold)
                Text("Model: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
                Text("Android: ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
                Text("Kernel: $kernel", fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                Text(
                    if (compatible) "Supported exact build" else "UNSUPPORTED — do not run",
                    fontWeight = FontWeight.Bold,
                    color = if (compatible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Privileged bridge", fontWeight = FontWeight.Bold)
                Text(shizukuStatus)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { refreshShizuku() }, enabled = !busy) { Text("Refresh") }
                    OutlinedButton(
                        onClick = { ShizukuController.requestPermission { refreshShizuku() } },
                        enabled = !busy && shizukuStatus.startsWith("Running"),
                    ) { Text("Grant Shizuku") }
                }
            }
        }

        Text(
            "⚠ Experimental kernel research tool. It may panic and reboot the phone. " +
                "Root is temporary; fork children repair the collateral gid/suid before commands run. " +
                "Use only on your own supported device; reboot after testing.",
            color = MaterialTheme.colorScheme.tertiary,
            fontSize = 13.sp,
        )

        Button(
            modifier = Modifier.fillMaxWidth().height(54.dp),
            enabled = compatible && !busy && shizukuStatus == "Running — permission granted",
            onClick = {
                scope.launch {
                    busy = true
                    status = "Verifying bundled payload…"
                    log = ""
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val bundled = context.assets.open("munch-stamp").use { input ->
                                hex(MessageDigest.getInstance("SHA-256").digest(input.readBytes()))
                            }
                            check(bundled == EXPECTED_SHA256) { "Bundled payload hash mismatch: $bundled" }
                            status = "Staging payload through Shizuku…"
                            context.assets.open("munch-stamp").use { input ->
                                ShizukuController.writeFile(REMOTE_PATH, "700", input)
                            }
                            val remoteHash = ShizukuController.capture(arrayOf("sha256sum", REMOTE_PATH))
                                .trim().substringBefore(' ')
                            check(remoteHash.equals(EXPECTED_SHA256, ignoreCase = true)) {
                                "On-device payload hash mismatch: $remoteHash"
                            }
                            status = "Running native orchestrator and root session…"
                            runAutoSession()
                        }.getOrElse { "ERROR: ${it.message ?: it.javaClass.simpleName}" }
                    }
                    log = result
                    status = if (result.contains("NATIVE_RC=0") && result.contains("ROOT_APP_OK") &&
                        result.contains("Uid:\t0\t0\t0\t0")
                    ) {
                        "Root session verified — reboot to clean up"
                    } else {
                        "Not verified — inspect output; reboot before retrying"
                    }
                    busy = false
                }
            },
        ) { Text(if (busy) "Running…" else "Run one-tap root test") }

        Text(status, fontWeight = FontWeight.Bold)
        if (log.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF060B0F))) {
                Text(
                    log,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    color = Color(0xFF9EF7C8),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
