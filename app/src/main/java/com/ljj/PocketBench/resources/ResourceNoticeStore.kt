package com.ljj.PocketBench.resources

import android.content.Context

/** 记录资源专区使用须知是否已被用户明确同意，避免每次进入都重复拦截。 */
object ResourceNoticeStore {
    private const val PREFERENCES = "pocketbench_preferences"
    private const val KEY_ACCEPTED = "root_resources_notice_accepted"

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
