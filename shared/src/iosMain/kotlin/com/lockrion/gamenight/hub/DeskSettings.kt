package com.lockrion.gamenight.hub

import platform.Foundation.NSUserDefaults
actual fun readDeskSetting(key: String): String? = NSUserDefaults.standardUserDefaults.stringForKey("gamenight_desk_$key")
actual fun writeDeskSetting(key: String, value: String) { NSUserDefaults.standardUserDefaults.setObject(value, forKey = "gamenight_desk_$key") }
