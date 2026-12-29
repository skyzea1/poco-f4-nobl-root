package com.rootmypoco.munch

/** Fixed, read-only actions sent to the verified native root child. No arbitrary user command text is accepted. */
data class RootActionOption(val id: String, val label: String, val description: String, val command: String)

object RootActions {
    val optional = listOf(
        RootActionOption("kernel", "Kernel identity", "uname -a inside the root child", "uname -a"),
        RootActionOption("context", "SELinux context", "Read /proc/self/attr/current as root", "cat /proc/self/attr/current"),
        RootActionOption("caps", "Capability sets", "Show all Cap* fields from /proc/self/status", "grep Cap /proc/self/status"),
        RootActionOption("limits", "Resource limits", "Read ulimit values of the root child", "ulimit -a"),
        RootActionOption("mounts", "Mount view", "First 12 lines of /proc/mounts seen by root", "head -n 12 /proc/mounts"),
        RootActionOption("ksu", "KernelSU late-load", "Load the bundled kernelsu.ko via native mode 52 sukisu, install the production-signed KernelSU manager APK and run the uid-0 setup script (ksud UAPI check)", "/data/local/tmp/rootmypoco-munch-0.1 sukisu /data/local/tmp/kernelsu.ko /data/local/tmp/ksu_setup.sh /data/local/tmp/kernelsu-manager.apk"),
    )
    /** Read-only diagnostics stay ON by default; the KernelSU late-load write action is opt-in. */
    val defaultSelected: Set<String> = setOf("kernel", "context", "caps", "limits", "mounts")
    private val requiredCommands = listOf("id", "getenforce", "cat /proc/self/status | grep -E \"Uid|Gid|CapEff\"", "echo ROOT_APP_OK")

    /** Selection is by allowlisted id only; unknown ids are ignored. */
    fun commandsFor(selectedIds: Set<String>): List<String> = optional.filter { it.id in selectedIds }.map { it.command }

    fun buildScript(extraCommands: List<String>): String {
        val allowed = optional.map { it.command }.toSet()
        val extras = extraCommands.filter { it in allowed }
        val commands = requiredCommands + extras + "exit"
        fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
        val printfArgs = commands.joinToString(" ") { quote(it) }
        return "printf '%s\\n' $printfArgs | $REMOTE_PATH auto 2>&1\n" +
            "echo NATIVE_RC=\$?\n" +
            "echo ---TRACE---\n" +
            "cat ${RootSessionRunner.LOG_PATH} 2>/dev/null\n" +
            "echo ---ROOT_OUTPUT---\n" +
            "tail -n 80 ${RootSessionRunner.ROOT_OUTPUT_PATH} 2>/dev/null"
    }
}