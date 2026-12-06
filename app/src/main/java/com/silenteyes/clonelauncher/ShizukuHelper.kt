package com.silenteyes.clonelauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class ShizukuState {
    /** Chưa cài app Shizuku. */
    NotInstalled,

    /** Đã cài nhưng chưa Start (hoặc đã dừng, ví dụ sau khi khởi động lại máy hay tắt gỡ lỗi). */
    NotRunning,

    /** Shizuku đang chạy nhưng chưa cấp quyền cho Clone Launcher. */
    NoPermission,

    /** Sẵn sàng chạy lệnh. */
    Ready,
}

data class ExecResult(val code: Int, val output: String) {
    val ok get() = code == 0 && !output.contains("Failure", ignoreCase = true)
}

/** Trạng thái các tuỳ chọn gỡ lỗi mà app ngân hàng hay kiểm tra. */
data class DebugStatus(val devOptions: Boolean, val usbDebugging: Boolean, val wirelessDebugging: Boolean) {
    val anyOn get() = devOptions || usbDebugging || wirelessDebugging
}

object ShizukuHelper {

    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val PERMISSION_REQUEST_CODE = 1001

    private val _state = MutableStateFlow(ShizukuState.NotRunning)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private var appContext: Context? = null

    /** Chuỗi theo ngôn ngữ của app; dùng cho thông báo lỗi người dùng có thể thấy ở "Chi tiết". */
    private fun str(id: Int): String = appContext?.getString(id) ?: "Shizuku error"
    private var service: IShellService? = null
    private var serviceArgs: Shizuku.UserServiceArgs? = null

    private val binderReceived = Shizuku.OnBinderReceivedListener { refresh() }
    private val binderDead = Shizuku.OnBinderDeadListener {
        service = null
        refresh()
    }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = if (binder != null && binder.pingBinder()) IShellService.Stub.asInterface(binder) else null
            pendingBind?.invoke(service)
            pendingBind = null
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
        }
    }
    private var pendingBind: ((IShellService?) -> Unit)? = null

    /** Gọi trong onCreate của Activity. */
    fun attach(ctx: Context) {
        appContext = ctx.applicationContext
        serviceArgs = Shizuku.UserServiceArgs(ComponentName(ctx.packageName, ShellService::class.java.name))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)
        refresh()
    }

    /** Gọi trong onDestroy của Activity. */
    fun detach() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permissionResult)
    }

    fun refresh() {
        val ctx = appContext ?: return
        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        _state.value = when {
            !running && !isInstalled(ctx) -> ShizukuState.NotInstalled
            !running -> ShizukuState.NotRunning
            runCatching { Shizuku.isPreV11() }.getOrDefault(true) -> ShizukuState.NotRunning
            runCatching { Shizuku.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED) !=
                PackageManager.PERMISSION_GRANTED -> ShizukuState.NoPermission
            else -> ShizukuState.Ready
        }
    }

    fun requestPermission() {
        runCatching { Shizuku.requestPermission(PERMISSION_REQUEST_CODE) }
    }

    /** "adb" nếu Shizuku chạy qua gỡ lỗi, "root" nếu chạy bằng root. */
    fun modeLabel(): String = when (runCatching { Shizuku.getUid() }.getOrDefault(-1)) {
        0 -> "root"
        2000 -> "adb"
        else -> "?"
    }

    fun isInstalled(ctx: Context): Boolean =
        runCatching { ctx.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0) }.isSuccess

    fun openShizuku(ctx: Context): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE) ?: return false
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    fun openShizukuStore(ctx: Context) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU_PACKAGE"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(market) }.onFailure { runCatching { ctx.startActivity(web) } }
    }

    fun openDeveloperSettings(ctx: Context) {
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun debugStatus(ctx: Context): DebugStatus {
        val cr = ctx.contentResolver
        fun global(key: String) = runCatching { Settings.Global.getInt(cr, key, 0) == 1 }.getOrDefault(false)
        return DebugStatus(
            devOptions = global(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
            usbDebugging = global(Settings.Global.ADB_ENABLED),
            wirelessDebugging = global("adb_wifi_enabled"),
        )
    }

    private suspend fun bind(): IShellService {
        service?.let { if (it.asBinder().pingBinder()) return it }
        val args = checkNotNull(serviceArgs) { "ShizukuHelper is not attached" }
        return withTimeout(15_000) {
            suspendCancellableCoroutine { cont ->
                pendingBind = { svc ->
                    if (cont.isActive) {
                        if (svc != null) cont.resume(svc)
                        else cont.resumeWithException(IllegalStateException(str(R.string.err_shizuku_service)))
                    }
                }
                Shizuku.bindUserService(args, connection)
                cont.invokeOnCancellation { pendingBind = null }
            }
        }
    }

    /** Chạy lệnh với quyền shell qua Shizuku. */
    suspend fun exec(vararg cmd: String): ExecResult {
        check(_state.value == ShizukuState.Ready) { str(R.string.err_shizuku_not_ready) }
        val svc = withContext(Dispatchers.Main) { bind() }
        val raw = withContext(Dispatchers.IO) { svc.exec(arrayOf(*cmd)) } ?: "-1\n(no output)"
        val code = raw.substringBefore('\n').trim().toIntOrNull() ?: -1
        return ExecResult(code, raw.substringAfter('\n', "").trim())
    }

    fun installExistingCmd(userId: String, pkg: String) =
        arrayOf("/system/bin/pm", "install-existing", "--user", userId, pkg)

    /** Tạo clone profile gắn với user 0. Output dạng "Success: created user id 10". */
    val createCloneProfileCmd = arrayOf(
        "/system/bin/pm", "create-user",
        "--profileOf", "0",
        "--user-type", OtherProfile.TYPE_CLONE,
        "Clone",
    )

    /** Bản ADB của lệnh trên, để chạy từ PC khi chưa có Shizuku. */
    const val CREATE_CLONE_PROFILE_ADB =
        "adb shell pm create-user --profileOf 0 --user-type android.os.usertype.profile.CLONE Clone"

    fun startUserCmd(userId: String) = arrayOf("/system/bin/am", "start-user", "-w", userId)

    fun uninstallCmd(userId: String, pkg: String) =
        arrayOf("/system/bin/pm", "uninstall", "--user", userId, pkg)

    /**
     * Tắt Tuỳ chọn nhà phát triển, Gỡ lỗi không dây và Gỡ lỗi USB trong một lệnh.
     * Tắt gỡ lỗi sẽ làm Shizuku dừng theo, nên lệnh có thể không kịp trả kết quả: chuyện đó là bình thường.
     */
    val disableDebuggingCmd = arrayOf(
        "/system/bin/sh", "-c",
        "settings put global development_settings_enabled 0; " +
            "settings put global adb_wifi_enabled 0; " +
            "settings put global adb_enabled 0",
    )
}
