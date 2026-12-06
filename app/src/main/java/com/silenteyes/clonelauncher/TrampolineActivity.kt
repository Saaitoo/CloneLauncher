package com.silenteyes.clonelauncher

import android.app.Activity
import android.content.ComponentName
import android.os.Bundle
import android.widget.Toast

/**
 * Activity không giao diện mà shortcut trên màn hình chính gọi tới.
 * Nó mở app tương ứng trong clone profile rồi đóng ngay.
 */
class TrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pkg = intent.getStringExtra(CloneRepo.EXTRA_PACKAGE)
        val saved = intent.getStringExtra(CloneRepo.EXTRA_COMPONENT)
            ?.let(ComponentName::unflattenFromString)
        val savedUser = CloneRepo.userForSerial(this, intent.getLongExtra(CloneRepo.EXTRA_SERIAL, -1))

        val error: String? = when {
            pkg == null -> getString(R.string.tramp_broken)
            else -> {
                // Profile cũ bị xoá hoặc app đã gỡ khỏi đó: thử tìm clone profile khác đang có app này.
                val user = savedUser?.takeIf { CloneRepo.isInstalledIn(this, pkg, it) }
                    ?: CloneRepo.findCloneWith(this, pkg)?.user
                if (user == null) {
                    getString(R.string.tramp_gone)
                } else {
                    // Ưu tiên activity hiện tại (app cập nhật có thể đổi tên). Chỉ dùng tên đã lưu nếu vẫn cùng user.
                    val component = CloneRepo.resolveLaunchComponent(this, pkg, user)
                        ?: saved?.takeIf { user == savedUser }
                    if (component == null) {
                        getString(R.string.tramp_no_activity)
                    } else {
                        CloneRepo.launch(this, component, user).exceptionOrNull()?.let {
                            getString(R.string.tramp_launch_failed, it.javaClass.simpleName)
                        }
                    }
                }
            }
        }

        error?.let { Toast.makeText(applicationContext, it, Toast.LENGTH_LONG).show() }
        finish()
    }
}
