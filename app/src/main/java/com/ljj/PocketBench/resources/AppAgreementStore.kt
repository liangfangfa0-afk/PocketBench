package com.ljj.PocketBench.resources

import android.content.Context

/** 记录首次打开 App 时的统一协议是否已同意；同意后后台与冷启动都不再弹出。 */
object AppAgreementStore {
    private const val PREFERENCES = "pocketbench_preferences"
    private const val KEY_ACCEPTED = "app_startup_agreement_accepted"

    fun isAccepted(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(KEY_ACCEPTED, false)

    fun accept(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACCEPTED, true)
            .apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ACCEPTED)
            .apply()
    }
}
