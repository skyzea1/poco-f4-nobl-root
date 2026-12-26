package com.rootmypoco.munch

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface RootSessionEvent {
    data class Stdout(val line: String) : RootSessionEvent
    data class Trace(val snapshot: String) : RootSessionEvent
    data class Finished(val rawLog: String, val exitCode: Int?, val transportError: String?) : RootSessionEvent
}

/**
 * Runs the bundled native orchestrator through Shizuku and exposes output while it is running.
 * Durable markers are polled at a deliberately low frequency (1200 ms) so the app observes the
 * kernel trigger without a busy loop. Whether polling changes native reliability must still be
 * measured on the exact phone; this code makes no such claim.
 */
object RootSessionRunner {
    const val LOG_PATH = "/data/local/tmp/gl12.log"
    const val ROOT_OUTPUT_PATH = "/data/local/tmp/gl12.out"
    private const val POLL_MS = 1200L

    suspend fun run(extraCommands: List<String> = emptyList(), pollingEnabled: Boolean = true, onEvent: suspend (RootSessionEvent) -> Unit) = coroutineScope {
        val script = RootActions.buildScript(extraCommands)
        val process = try {
            ShizukuController.exec(arrayOf("sh", "-c", script))
        } catch (t: Throwable) {
            onEvent(RootSessionEvent.Finished("ERROR: ${t.message ?: t.javaClass.simpleName}", null, t.message ?: t.javaClass.simpleName))
            return@coroutineScope
        }
        val stdout = StringBuilder()
        val stderr = StringBuilder()
        val outJob = launch(Dispatchers.IO) {
            try {
                process.inputStream.bufferedReader().use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        synchronized(stdout) { stdout.appendLine(line) }
                        onEvent(RootSessionEvent.Stdout(line))
                    }
                }
            } catch (t: Throwable) {
                synchronized(stderr) { stderr.appendLine("stdout transport ended: ${t.message ?: t.javaClass.simpleName}") }
            }
        }
        val errJob = launch(Dispatchers.IO) {
            try {
                process.errorStream.bufferedReader().use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        synchronized(stderr) { stderr.appendLine(line) }
                        onEvent(RootSessionEvent.Stdout(line))
                    }
                }
            } catch (_: Throwable) { /* transport ended with the remote process */ }
        }
        val pollJob = if (pollingEnabled) launch(Dispatchers.IO) {
            while (isActive) {
                val trace = runCatching { ShizukuController.capture(arrayOf("tail", "-n", "140", LOG_PATH)).trim() }.getOrNull()
                if (!trace.isNullOrBlank()) onEvent(RootSessionEvent.Trace(trace))
                delay(POLL_MS)
            }
        } else null
        var exitCode: Int? = null
        var transportError: String? = null
        try {
            exitCode = process.waitFor()
        } catch (t: Throwable) {
            transportError = t.message ?: t.javaClass.simpleName
        }
        outJob.join()
        errJob.join()
        pollJob?.cancelAndJoin()
        val finalTrace = runCatching { ShizukuController.capture(arrayOf("tail", "-n", "160", LOG_PATH)).trim() }.getOrDefault("")
        val rootOutput = runCatching { ShizukuController.capture(arrayOf("tail", "-n", "80", ROOT_OUTPUT_PATH)).trim() }.getOrDefault("")
        val raw = buildString {
            synchronized(stdout) { append(stdout) }
            synchronized(stderr) { if (stderr.isNotBlank()) append(stderr) }
            append("\n---TRACE---\n"); append(finalTrace)
            append("\n---ROOT_OUTPUT---\n"); append(rootOutput)
            if (exitCode != null) append("\nREMOTE_EXIT=$exitCode")
            if (transportError != null) append("\nTRANSPORT_ERROR=$transportError")
        }.trim()
        onEvent(RootSessionEvent.Trace(finalTrace))
        onEvent(RootSessionEvent.Finished(raw, exitCode, transportError))
    }
}
