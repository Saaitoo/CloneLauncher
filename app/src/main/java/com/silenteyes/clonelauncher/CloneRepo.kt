package com.silenteyes.clonelauncher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.graphics.drawable.toBitmap

/** Một profile khác user chính (clone, work, private space...). */
data class OtherProfile(
    val user: UserHandle,
    /** Số serial ổn định của user, dùng để lưu trong shortcut. */
    val serial: Long,
    /** ID user như trong `adb shell pm list users`, ví dụ 10. */
    val userId: String,
    /** userType gốc của Android nếu đọc được, ví dụ android.os.usertype.profile.CLONE. */
    val userType: String?,
) {
    val isClone get() = userType == TYPE_CLONE
    fun typeLabel(ctx: Context): String = when (userType) {
        TYPE_CLONE -> ctx.getString(R.string.type_clone)
        "android.os.usertype.profile.MANAGED" -> ctx.getString(R.string.type_work)
        "android.os.usertype.profile.PRIVATE" -> ctx.getString(R.string.type_private)
        null -> ctx.getString(R.string.type_unknown)
        else -> userType
    }

    companion object {
        const val TYPE_CLONE = "android.os.usertype.profile.CLONE"
    }
}

data class CloneApp(
    val label: String,
    val component: ComponentName,
    val profile: OtherProfile,
    val icon: Drawable,
    /** App có ApplicationInfo.FLAG_SYSTEM (Chrome, Play Store, Gboard...). Mặc định ẩn, không cho gỡ. */
    val isSystem: Boolean,
)

/** Shortcut đã ghim nhưng không mở được nữa (profile bị xoá hoặc app đã gỡ khỏi clone). */
data class BrokenShortcut(
    val id: String,
    val label: String,
    val pkg: String,
    /** Clone profile hiện có chứa gói này, để trỏ shortcut sang. Null thì chỉ tắt được shortcut. */
    val fixTo: OtherProfile?,
)

/** App có icon trong user chính, dùng để tìm tên gói và tạo lệnh ADB. */
data class MainApp(
    val label: String,
    val packageName: String,
    val icon: Drawable,
)

object CloneRepo {

    const val EXTRA_PACKAGE = "com.silenteyes.clonelauncher.PACKAGE"
    const val EXTRA_COMPONENT = "com.silenteyes.clonelauncher.COMPONENT"
    const val EXTRA_SERIAL = "com.silenteyes.clonelauncher.SERIAL"

    private fun launcherApps(ctx: Context) = ctx.getSystemService(LauncherApps::class.java)
    private fun userManager(ctx: Context) = ctx.getSystemService(UserManager::class.java)

    /** Các profile khác user hiện tại mà LauncherApps cho thấy. Clone xếp lên đầu. */
    fun profiles(ctx: Context): List<OtherProfile> {
        val la = launcherApps(ctx)
        val um = userManager(ctx)
        val me = Process.myUserHandle()
        return la.profiles
            .filter { it != me }
            .map { u ->
                val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    runCatching { la.getLauncherUserInfo(u)?.userType }.getOrNull()
                } else null
                OtherProfile(
                    user = u,
                    serial = um.getSerialNumberForUser(u),
                    userId = Regex("\\d+").find(u.toString())?.value ?: "?",
                    userType = type,
                )
            }
            .sortedByDescending { it.isClone }
    }

    /** App có icon launcher trong profile. Lỗi (ví dụ SecurityException) được trả về để hiện ra màn hình. */
    fun apps(ctx: Context, profile: OtherProfile): Result<List<CloneApp>> = runCatching {
        launcherApps(ctx).getActivityList(null, profile.user)
            // Bản Clone Launcher lọt vào clone (ví dụ do adb cài cho mọi user) thì bỏ qua, nó không phải app nhân bản.
            .filter { it.componentName.packageName != ctx.packageName }
            .map {
                CloneApp(
                    label = it.label.toString(),
                    component = it.componentName,
                    profile = profile,
                    icon = it.getBadgedIcon(0),
                    // App hệ thống cài sẵn trên máy (kể cả bản đã cập nhật, vẫn mang cờ này). Mặc định ẩn, không cho gỡ.
                    isSystem = it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    /** Mọi app có icon trong user chính (trừ chính app này), mỗi gói một dòng. */
    fun mainApps(ctx: Context): Result<List<MainApp>> = runCatching {
        launcherApps(ctx).getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != ctx.packageName }
            .distinctBy { it.componentName.packageName }
            .map {
                MainApp(
                    label = it.label.toString(),
                    packageName = it.componentName.packageName,
                    icon = it.getIcon(0),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    /** Lệnh ADB đưa một app có sẵn vào profile, không tải lại APK. */
    fun installCommand(profile: OtherProfile, pkg: String) =
        "adb shell pm install-existing --user ${profile.userId} $pkg"

    /** Lệnh ADB gỡ app khỏi profile (app ở user chính không bị ảnh hưởng). */
    fun uninstallCommand(profile: OtherProfile, pkg: String) =
        "adb shell pm uninstall --user ${profile.userId} $pkg"

    /**
     * Mở trang "Cloned apps" trong Cài đặt. Tên trang khác nhau tuỳ hãng, nên thử lần lượt,
     * cuối cùng thì mở trang Ứng dụng (mục Cloned apps thường nằm trong đó).
     * Trả về true nếu mở được đúng trang Cloned apps.
     */
    fun openClonedAppsSettings(ctx: Context): Boolean {
        val candidates = listOf(
            Intent().setComponent(
                ComponentName("com.android.settings", "com.android.settings.Settings\$ClonedAppsListActivity"),
            ),
            Intent("android.settings.MANAGE_CLONED_APPS_SETTINGS"),
        )
        for (intent in candidates) {
            val ok = runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
            if (ok) return true
        }
        runCatching {
            ctx.startActivity(
                Intent(android.provider.Settings.ACTION_APPLICATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        return false
    }

    fun copy(ctx: Context, text: String) {
        val cm = ctx.getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newPlainText("Clone Launcher", text))
    }

    /** Tìm activity mở đầu hiện tại của một gói trong profile (đề phòng app cập nhật đổi tên activity). */
    fun resolveLaunchComponent(ctx: Context, pkg: String, user: UserHandle): ComponentName? =
        runCatching { launcherApps(ctx).getActivityList(pkg, user).firstOrNull()?.componentName }
            .getOrNull()

    /** Mở activity trong profile khác. Đây là lệnh quan trọng nhất cần kiểm chứng trên Android 17. */
    fun launch(ctx: Context, component: ComponentName, user: UserHandle): Result<Unit> = runCatching {
        launcherApps(ctx).startMainActivity(component, user, null, null)
    }

    /**
     * Mở trang Thông tin ứng dụng của app **trong clone** (không phải của Clone Launcher).
     * Icon ghim trên màn hình chính là shortcut của Clone Launcher, nên "App info" của launcher luôn mở trang
     * Clone Launcher và "Gỡ cài đặt" ở đó sẽ gỡ Clone Launcher. Đây là lối vào đúng để xem hoặc gỡ bản nhân bản.
     */
    fun openAppDetails(ctx: Context, app: CloneApp): Result<Unit> = runCatching {
        launcherApps(ctx).startAppDetailsActivity(app.component, app.profile.user, null, null)
    }

    /**
     * Mở theo chuỗi người dùng nhập: "gói/activity" hoặc chỉ "gói".
     * Dùng để thử khi danh sách app bị trống.
     */
    fun launchManual(ctx: Context, input: String, profile: OtherProfile): Result<Unit> {
        val text = input.trim()
        val component = if (text.contains('/')) {
            ComponentName.unflattenFromString(text)
        } else {
            resolveLaunchComponent(ctx, text, profile.user)
        } ?: return Result.failure(IllegalArgumentException(ctx.getString(R.string.err_no_activity, text)))
        return launch(ctx, component, profile.user)
    }

    private fun shortcutManager(ctx: Context) = ctx.getSystemService(ShortcutManager::class.java)

    private fun shortcutId(serial: Long, pkg: String) = "clone_${serial}_$pkg"

    private fun shortcutIntent(ctx: Context, pkg: String, component: ComponentName?, serial: Long) =
        Intent(ctx, TrampolineActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_PACKAGE, pkg)
            component?.let { putExtra(EXTRA_COMPONENT, it.flattenToString()) }
            putExtra(EXTRA_SERIAL, serial)
        }

    /**
     * Gói có đang được cài (và bật) trong user đó không. Không phụ thuộc việc app có icon hay không.
     * Phải xem FLAG_INSTALLED: app hệ thống gỡ bằng `pm uninstall --user` vẫn còn trên máy,
     * isPackageEnabled vẫn trả về true.
     */
    fun isInstalledIn(ctx: Context, pkg: String, user: UserHandle): Boolean = runCatching {
        val info = launcherApps(ctx).getApplicationInfo(pkg, 0, user)
        info != null && info.enabled && (info.flags and ApplicationInfo.FLAG_INSTALLED) != 0
    }.getOrDefault(false)

    /** Clone profile hiện có chứa gói này (dùng khi profile cũ của shortcut đã bị xoá). */
    fun findCloneWith(ctx: Context, pkg: String): OtherProfile? =
        profiles(ctx).firstOrNull { (it.isClone || it.userType == null) && isInstalledIn(ctx, pkg, it.user) }

    /** Số shortcut đang ghim và còn hoạt động. */
    fun pinnedCount(ctx: Context): Int =
        runCatching { shortcutManager(ctx).pinnedShortcuts.count { it.isEnabled } }.getOrDefault(0)

    /** Các shortcut đã ghim mà profile hoặc app không còn. */
    fun brokenShortcuts(ctx: Context): List<BrokenShortcut> = runCatching {
        shortcutManager(ctx).pinnedShortcuts.filter { it.isEnabled }.mapNotNull { s ->
            val intent = s.intent ?: return@mapNotNull null
            val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: return@mapNotNull null
            val user = userForSerial(ctx, intent.getLongExtra(EXTRA_SERIAL, -1))
            if (user != null && isInstalledIn(ctx, pkg, user)) return@mapNotNull null
            BrokenShortcut(s.id, s.shortLabel?.toString() ?: pkg, pkg, findCloneWith(ctx, pkg))
        }
    }.getOrDefault(emptyList())

    /**
     * Sửa một shortcut hỏng: trỏ sang clone profile đang có app đó, nếu không có thì tắt shortcut
     * (launcher sẽ làm mờ icon; app không tự xoá được icon trên màn hình chính).
     * Trả về true nếu đã trỏ lại được.
     */
    fun repair(ctx: Context, b: BrokenShortcut): Boolean {
        val sm = shortcutManager(ctx)
        val target = b.fixTo
        if (target != null) {
            val component = resolveLaunchComponent(ctx, b.pkg, target.user)
            val ok = runCatching {
                val info = ShortcutInfo.Builder(ctx, b.id)
                    .setIntent(shortcutIntent(ctx, b.pkg, component, target.serial))
                    .build()
                sm.updateShortcuts(listOf(info))
            }.getOrDefault(false)
            if (ok) return true
        }
        runCatching { sm.disableShortcuts(listOf(b.id), ctx.getString(R.string.shortcut_disabled)) }
        return false
    }

    /** Tắt shortcut của app vừa gỡ khỏi clone, để icon trên màn hình chính mờ đi thay vì báo lỗi. */
    fun disableShortcut(ctx: Context, serial: Long, pkg: String) {
        runCatching {
            // Icon có thể mang id của profile cũ (đã được trỏ lại), nên tìm theo gói và serial đang trỏ tới.
            val ids = shortcutManager(ctx).pinnedShortcuts
                .filter {
                    it.intent?.getStringExtra(EXTRA_PACKAGE) == pkg &&
                        it.intent?.getLongExtra(EXTRA_SERIAL, -1) == serial
                }
                .map { it.id }
                .ifEmpty { listOf(shortcutId(serial, pkg)) }
            shortcutManager(ctx).disableShortcuts(ids, ctx.getString(R.string.shortcut_disabled))
        }
    }

    /** Shortcut đã ghim (kể cả đang bị làm mờ) của một gói, bất kể nó trỏ tới profile nào. */
    fun pinnedFor(ctx: Context, pkg: String): ShortcutInfo? = runCatching {
        shortcutManager(ctx).pinnedShortcuts.firstOrNull { it.intent?.getStringExtra(EXTRA_PACKAGE) == pkg }
    }.getOrNull()

    /** Gói đã có icon đang hoạt động trên màn hình chính và trỏ đúng vào profile này chưa. */
    fun hasWorkingPin(ctx: Context, app: CloneApp): Boolean {
        val s = pinnedFor(ctx, app.component.packageName) ?: return false
        return s.isEnabled && s.intent?.getLongExtra(EXTRA_SERIAL, -1) == app.profile.serial
    }

    /**
     * Ghim shortcut ra màn hình chính. Shortcut thuộc user chính nên launcher Moto không lọc bỏ.
     * Nếu gói đã có icon trên màn hình chính (kể cả icon bị làm mờ khi gỡ app trước đó) thì bật lại
     * và trỏ icon đó sang app này, không tạo icon trùng. Trả về true nếu đã xin ghim icon mới.
     */
    fun pin(ctx: Context, app: CloneApp, label: String): Result<Boolean> = runCatching {
        val sm = shortcutManager(ctx)
        val pkg = app.component.packageName
        val intent = shortcutIntent(ctx, pkg, app.component, app.profile.serial)
        val name = label.ifBlank { app.label }
        val icon = Icon.createWithBitmap(app.icon.toBitmap(192, 192))

        pinnedFor(ctx, pkg)?.let { existing ->
            sm.enableShortcuts(listOf(existing.id))
            val info = ShortcutInfo.Builder(ctx, existing.id)
                .setShortLabel(name)
                .setLongLabel(name)
                .setIcon(icon)
                .setIntent(intent)
                .build()
            check(sm.updateShortcuts(listOf(info))) { ctx.getString(R.string.err_update_icon) }
            return@runCatching false
        }

        check(sm.isRequestPinShortcutSupported) { ctx.getString(R.string.err_pin_unsupported) }
        val id = shortcutId(app.profile.serial, pkg)
        val info = ShortcutInfo.Builder(ctx, id)
            .setShortLabel(name)
            .setLongLabel(name)
            .setIcon(icon)
            .setIntent(intent)
            .build()
        check(sm.requestPinShortcut(info, null)) { ctx.getString(R.string.err_pin_rejected) }
        true
    }

    fun userForSerial(ctx: Context, serial: Long): UserHandle? =
        if (serial < 0) null else userManager(ctx).getUserForSerialNumber(serial)
}
