package me.kavishdevar.librepods.data
/** Root-only vendor settings are unavailable in Lovi Pods. */
class XposedRemotePrefImpl : XposedRemotePref {
    override fun isAvailable() = false
    override fun getBoolean(key: String, def: Boolean) = def
    override fun putBoolean(key: String, value: Boolean) = Unit
}
