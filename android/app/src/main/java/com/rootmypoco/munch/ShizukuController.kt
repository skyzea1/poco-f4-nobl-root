package com.rootmypoco.munch

import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.io.OutputStream

/** Thin Shizuku bridge: execute/stage as the ADB shell uid 2000 process. */
object ShizukuController {
    private const val PERMISSION_REQUEST_CODE = 0x5250

    fun isRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun isGranted(): Boolean = try {
        isRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission(onResult: (Boolean) -> Unit) {
        if (isGranted()) {
            onResult(true)
            return
        }
        if (!isRunning()) {
            onResult(false)
            return
        }
        lateinit var listener: Shizuku.OnRequestPermissionResultListener
        listener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == PERMISSION_REQUEST_CODE) {
                runCatching { Shizuku.removeRequestPermissionResultListener(listener) }
                onResult(grantResult == PackageManager.PERMISSION_GRANTED)
            }
        }
        Shizuku.addRequestPermissionResultListener(listener)
        try {
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
        } catch (_: Throwable) {
            runCatching { Shizuku.removeRequestPermissionResultListener(listener) }
            onResult(false)
        }
    }

    fun exec(cmd: Array<String>, env: Array<String>? = null, dir: String? = null): Process {
        val binder = Shizuku.getBinder() ?: throw IllegalStateException("Shizuku binder unavailable")
        return RemoteProcess(IShizukuService.Stub.asInterface(binder).newProcess(cmd, env, dir))
    }

    /** Stream an asset into a shell-owned path without giving the app direct access. */
    fun writeFile(remotePath: String, mode: String, input: InputStream) {
        val process = exec(arrayOf("sh", "-c", "cat > '$remotePath' && chmod $mode '$remotePath'"))
        val exitCode = try {
            process.outputStream.use { out -> input.use { it.copyTo(out) } }
            process.waitFor()
        } finally {
            if (process.isAlive) process.destroy()
        }
        check(exitCode == 0) { "Failed to stage payload (exit $exitCode)" }
    }

    fun capture(cmd: Array<String>): String {
        val process = exec(cmd)
        return try {
            var stderr = ""
            val errThread = Thread {
                stderr = runCatching { process.errorStream.bufferedReader().use { it.readText() } }.getOrDefault("")
            }.apply { isDaemon = true; start() }
            val stdout = runCatching { process.inputStream.bufferedReader().use { it.readText() } }.getOrDefault("")
            errThread.join(5_000)
            process.waitFor()
            stdout + stderr
        } finally {
            if (process.isAlive) process.destroy()
        }
    }

    private class RemoteProcess(private val remote: IRemoteProcess) : Process() {
        private val input by lazy { ParcelFileDescriptor.AutoCloseInputStream(remote.getInputStream()) }
        private val output by lazy { ParcelFileDescriptor.AutoCloseOutputStream(remote.getOutputStream()) }
        private val error by lazy { ParcelFileDescriptor.AutoCloseInputStream(remote.getErrorStream()) }
        override fun getInputStream(): InputStream = input
        override fun getOutputStream(): OutputStream = output
        override fun getErrorStream(): InputStream = error
        override fun waitFor(): Int = remote.waitFor()
        override fun exitValue(): Int = remote.exitValue()
        override fun destroy() { runCatching { remote.destroy() } }
        override fun destroyForcibly(): Process { destroy(); return this }
        override fun isAlive(): Boolean = remote.alive()
    }
}
