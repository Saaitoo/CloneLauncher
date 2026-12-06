package com.silenteyes.clonelauncher

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList

/**
 * Ngôn ngữ riêng của app (per-app language, Android 13+). Hệ thống tự lưu lựa chọn và tự dựng lại
 * Activity khi đổi, nên không cần SharedPreferences. Danh sách ngôn ngữ khai báo ở res/xml/locales_config.xml.
 */
object AppLanguage {
    const val VI = "vi"
    const val EN = "en"

    private fun manager(ctx: Context) = ctx.getSystemService(LocaleManager::class.java)

    /** Ngôn ngữ người dùng đã chọn trong app (hoặc trong Cài đặt của máy), null nếu chưa chọn lần nào. */
    fun chosen(ctx: Context): String? =
        manager(ctx).applicationLocales.takeUnless { it.isEmpty }?.get(0)?.language

    /** Ngôn ngữ đang hiển thị (đã chọn, hoặc theo máy nếu chưa chọn). */
    fun current(ctx: Context): String =
        chosen(ctx) ?: ctx.resources.configuration.locales[0].language

    fun set(ctx: Context, tag: String) {
        manager(ctx).applicationLocales = LocaleList.forLanguageTags(tag)
    }
}
