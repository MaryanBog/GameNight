package com.lockrion.gamenight.hub

import android.content.Context
private lateinit var context: Context
fun initDeskSettings(value: Context) { context = value.applicationContext }
private fun prefs() = context.getSharedPreferences("gamenight_desk", 0)
actual fun readDeskSetting(key: String): String? = prefs().getString(key, null)
actual fun writeDeskSetting(key: String, value: String) { val edit = prefs().edit().putString(key, value); if (key == "quiz_seen_ids") { check(edit.commit()) } else { edit.apply() } }
