package com.silenteyes.clonelauncher

import kotlin.system.exitProcess

/**
 * Chạy trong một tiến trình riêng do Shizuku khởi động, với quyền shell (uid 2000) giống như `adb shell`.
 * Không được đụng vào giao diện hay Context của app ở đây.
 */
class ShellService : IShellService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(cmd: Array<String>?): String {
        if (cmd.isNullOrEmpty()) return "-1\nEmpty command"
        return try {
            val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            val code = process.waitFor()
            "$code\n$output"
        } catch (e: Exception) {
            "-1\n${e.javaClass.name}: ${e.message}"
        }
    }
}
