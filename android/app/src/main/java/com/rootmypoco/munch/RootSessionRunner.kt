package com.rootmypoco.munch

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicReference

sealed interface RootSessionEvent {
    data class Stdout(val line: String) : RootSessionEvent
    data class Trace(val snapshot: String) : RootSessionEvent
    data class Finished(val rawLog: String, val exitCode: Int?, val transportError: String?) : RootSessionEvent
}

/**
 * Runs the bundled native orchestrator through Shizuku and exposes output while it is running.
 * A safety watchdog always reads the durable markers: weak-sample fail-closed workers intentionally park
 * forever in the native binary, so the controller terminates that stuck attempt and reports failure.
 * Normal runs can still be streamed at 1200 ms; with UI polling OFF the watchdog reads at 2500 ms and
 * only publishes the final trace.
 */
object RootSessionRunner {
    const val LOG_PATH = "/data/local/tmp/gl12.log"
    const val ROOT_OUTPUT_PATH = "/data/local/tmp/gl12.out"
    private const val POLL_ON_MS = 1200L
    private const val POLL_OFF_WATCHDOG_MS = 2500L
    const val RUN_TIMEOUT_MS = 150_000L
    private val terminalWeakMarkers = listOf(
        "w-stack-weak-fail-closed",
        "w-weak-spin-abort",
        "w-anchor-weak-fail-closed",
        "w-anchor-resample-disagree",
    )

    suspend fun run(extraCommands: List<String> = emptyList(), pollingEnabled: Boolean = true, onEvent: suspend (RootSessionEvent) -> Unit) = coroutineScope {
        // Snapshot any pre-existing durable log before launching so stale fail-closed markers from an earlier run never abort a new attempt.
        val initialTrace = runCatching { ShizukuController.capture(arrayOf("tail", "-n", "160", LOG_PATH)).trim() }.getOrDefault("")
        val script = RootActions.buildScript(extraCommands)
        val process = try {
            ShizukuController.exec(arrayOf("sh", "-c", script))
        } catch (t: Throwable) {
            onEvent(RootSessionEvent.Finished("ERROR: ${t.message ?: t.javaClass.simpleName}", null, t.message ?: t.javaClass.simpleName))
            return@coroutineScope
        }
        val stdout = StringBuilder()
        val stderr = StringBuilder()
        val abortReason = AtomicReference<String?>(null)
        val outJob = launch(Dispatchers.IO) {
            try {
                process.inputStream.bufferedReader().use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        synchronized(stdout) { stdout.appendLine(line) }
                        onEvent(RootSessionEvent.Stdout(line))
                    }
                }
            } catch (t: Throwable) { synchronized(stderr) { stderr.appendLine("stdout transport ended: ${t.message ?: t.javaClass.simpleName}") } }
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
        val pollJob = launch(Dispatchers.IO) {
            val interval = if (pollingEnabled) POLL_ON_MS else POLL_OFF_WATCHDOG_MS
            delay(interval)
            while (isActive && abortReason.get() == null) {
                val trace = runCatching { ShizukuController.capture(arrayOf("tail", "-n", "160", LOG_PATH)).trim() }.getOrNull()
                if (!trace.isNullOrBlank() && trace != initialTrace) {
                    if (pollingEnabled) onEvent(RootSessionEvent.Trace(trace))
                    if (terminalWeakMarkers.any { trace.contains(it) }) {
                        abortReason.compareAndSet(null, "Native weak-sample reliability gate parked its worker before any kernel write; the controller terminated the stuck attempt.")
                        break
                    }
                }
                delay(interval)
            }
        }
        val waitJob = async(Dispatchers.IO) { runCatching { process.waitFor() } }
        val outcome = withTimeoutOrNull(RUN_TIMEOUT_MS) {
            while (!waitJob.isCompleted && abortReason.get() == null) delay(100)
            when { abortReason.get() != null -> "abort"; waitJob.isCompleted -> "exit"; else -> "timeout" }
        } ?: "timeout"
        var exitCode: Int? = null
        var transportError: String? = null
        if (outcome == "exit") {
            val waited = waitJob.await()
            exitCode = waited.getOrNull()
            transportError = waited.exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName }
        } else {
            transportError = if (outcome == "abort") abortReason.get() else "Native run exceeded the ${RUN_TIMEOUT_MS / 1000} s watchdog; the controller terminated the stuck remote attempt."
            // The fail-closed native worker intentionally spins in pause(). Kill only our staged binary, then release the remote shell.
            val binName = REMOTE_PATH.substringAfterLast('/')
            runCatching { ShizukuController.capture(arrayOf("sh", "-c", "kill -9 $(pidof $binName) 2>/dev/null || true")) }
            runCatching { process.destroy() }
            waitJob.cancel()
        }
        outJob.join()
        errJob.join()
        pollJob.cancelAndJoin()
        val finalTrace = runCatching { ShizukuController.capture(arrayOf("tail", "-n", "160", LOG_PATH)).trim() }.getOrDefault("")
        val rootOutput = runCatching { ShizukuController.capture(arrayOf("tail", "-n", "80", ROOT_OUTPUT_PATH)).trim() }.getOrDefault("")
        val raw = buildString {
            synchronized(stdout) { append(stdout) }
            synchronized(stderr) { if (stderr.isNotBlank()) append(stderr) }
            append("\n---TRACE---\n"); append(finalTrace)
            append("\n---ROOT_OUTPUT---\n"); append(rootOutput)
            if (exitCode != null) append("\nREMOTE_EXIT=$exitCode")
            if (transportError != null) append("\nCONTROLLER_ABORT=$transportError")
        }.trim()
        onEvent(RootSessionEvent.Trace(finalTrace))
        onEvent(RootSessionEvent.Finished(raw, exitCode, transportError))
    }
}
