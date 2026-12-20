package com.naga.tidy.data

import android.content.Context

object Prefs {
    private const val FILE = "tidy_prefs"
    private const val KEY_REMINDER = "weekly_reminder"
    private const val KEY_OLD_DAYS = "old_days"

    fun reminderEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMINDER, true)

    fun setReminderEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_REMINDER, enabled).apply()
    }

    fun oldDays(context: Context): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getInt(KEY_OLD_DAYS, 90)

    fun setOldDays(context: Context, days: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putInt(KEY_OLD_DAYS, days).apply()
    }
}
