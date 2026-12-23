package com.aynthor.simulator.prefs

import android.content.SharedPreferences
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulatorPrefsTest {

    private class FakeSharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = HashMap(data)

        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues

        override fun getInt(key: String?, defValue: Int): Int =
            (data[key] as? Int) ?: defValue

        override fun getLong(key: String?, defValue: Long): Long =
            (data[key] as? Long) ?: defValue

        override fun getFloat(key: String?, defValue: Float): Float =
            (data[key] as? Float) ?: defValue

        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defValue

        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = FakeEditor()

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private inner class FakeEditor : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String, value: String?): SharedPreferences.Editor = apply {
                if (value == null) removals.add(key) else pending[key] = value
            }

            override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (values == null) removals.add(key) else pending[key] = values.toSet()
            }

            override fun putInt(key: String, value: Int): SharedPreferences.Editor = apply {
                pending[key] = value
            }

            override fun putLong(key: String, value: Long): SharedPreferences.Editor = apply {
                pending[key] = value
            }

            override fun putFloat(key: String, value: Float): SharedPreferences.Editor = apply {
                pending[key] = value
            }

            override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = apply {
                pending[key] = value
            }

            override fun remove(key: String): SharedPreferences.Editor = apply {
                removals.add(key)
                pending.remove(key)
            }

            override fun clear(): SharedPreferences.Editor = apply {
                clearAll = true
                pending.clear()
                removals.clear()
            }

            override fun commit(): Boolean {
                if (clearAll) data.clear()
                for (k in removals) data.remove(k)
                data.putAll(pending)
                return true
            }

            override fun apply() {
                commit()
            }
        }
    }

    @Test
    fun exportImportRoundTrip_preservesState() {
        val src = SimulatorPrefs(FakeSharedPreferences())
        src.setFaceButtonLayout(SimulatorPrefs.FACE_LAYOUT_NINTENDO)
        src.setThemeMode(SimulatorPrefs.THEME_LIGHT)
        src.setSplitPercent(0.60f)
        src.setTopAspectRatio("4:3")
        src.setBottomAspectRatio("Fill")
        src.setUseKernelGamepad(false)
        src.addFolder("Emulators")
        src.setAppInFolder("Emulators", "com.dsemu.drastic", true)
        src.setAppProfile(
            "com.dsemu.drastic",
            SimulatorPrefs.AppProfile(
                splitPercent = 0.50f,
                orientationMode = SimulatorPrefs.ORIENTATION_PORTRAIT,
                touchOverride = SimulatorPrefs.PROFILE_TOUCH_FORCE_HIDE,
                pairedBottomPackage = "com.android.chrome"
            )
        )

        val json = src.exportToJson()
        val parsed = JSONObject(json)
        assertEquals("DroiDS-Backup-v1", parsed.getString("format"))
        assertFalse(parsed.has("landscapeShoulderLayout"))
        assertFalse(parsed.has("portraitStackedOrder"))

        val dst = SimulatorPrefs(FakeSharedPreferences())
        assertTrue(dst.importFromJson(json))
        assertEquals(SimulatorPrefs.FACE_LAYOUT_NINTENDO, dst.getFaceButtonLayout())
        assertEquals(SimulatorPrefs.THEME_LIGHT, dst.getThemeMode())
        assertEquals(0.60f, dst.getSplitPercent(), 0.001f)
        assertEquals("4:3", dst.getTopAspectRatio())
        assertEquals("Fill", dst.getBottomAspectRatio())
        assertFalse(dst.isUseKernelGamepad())
        assertEquals(listOf("Emulators"), dst.getFolders())
        assertEquals(setOf("com.dsemu.drastic"), dst.getAppsInFolder("Emulators"))

        val prof = dst.getAppProfile("com.dsemu.drastic")
        assertNotNull(prof)
        assertEquals(0.50f, prof!!.splitPercent!!, 0.001f)
        assertEquals(SimulatorPrefs.ORIENTATION_PORTRAIT, prof.orientationMode)
        assertEquals(SimulatorPrefs.PROFILE_TOUCH_FORCE_HIDE, prof.touchOverride)
        assertEquals("com.android.chrome", prof.pairedBottomPackage)
    }

    @Test
    fun importFromJson_removesOrphanedFoldersAndProfiles() {
        val prefs = SimulatorPrefs(FakeSharedPreferences())
        prefs.addFolder("OldFolder")
        prefs.setAppInFolder("OldFolder", "com.example.old", true)
        prefs.setAppProfile(
            "com.example.old",
            SimulatorPrefs.AppProfile(splitPercent = 0.45f)
        )

        val backup = JSONObject()
            .put("format", "DroiDS-Backup-v1")
            .put("folders", JSONObject().put("NewFolder", org.json.JSONArray(listOf("com.example.new"))))
            .put("appProfiles", JSONObject().put("com.example.new", JSONObject().put("split", 0.55)))
            .toString()

        assertTrue(prefs.importFromJson(backup))
        assertEquals(listOf("NewFolder"), prefs.getFolders())
        assertTrue(prefs.getAppsInFolder("OldFolder").isEmpty())
        assertNull(prefs.getAppProfile("com.example.old"))
        assertNotNull(prefs.getAppProfile("com.example.new"))
    }

    @Test
    fun importFromJson_rejectsEmptyAndUnrelatedJson() {
        val prefs = SimulatorPrefs(FakeSharedPreferences())
        assertFalse(prefs.importFromJson("{}"))
        assertFalse(prefs.importFromJson("""{"hello":"world"}"""))
        assertFalse(prefs.importFromJson("not-json"))
    }

    @Test
    fun importFromJson_clampsOutOfRangeValuesAndIgnoresLegacyShoulderKeys() {
        val prefs = SimulatorPrefs(FakeSharedPreferences())
        val backup = JSONObject()
            .put("format", "DroiDS-Backup-v1")
            .put("splitPercent", 0.99)
            .put("gamepadOpacity", 0.01)
            .put("gamepadScale", 5.0)
            .put("themeMode", 42)
            .put("faceLayout", -5)
            .put("orientationMode", 99)
            .put("leftControlMode", 10)
            .put("rightControlMode", -2)
            .put("topSortMode", 9)
            .put("bottomSortMode", -1)
            .put("landscapeLayoutMode", 7)
            .put("portraitLayoutMode", -3)
            .put("landscapeShoulderLayout", 1)
            .put("portraitStackedOrder", 1)
            .toString()

        assertTrue(prefs.importFromJson(backup))
        assertEquals(SimulatorPrefs.MAX_SPLIT_PERCENT, prefs.getSplitPercent(), 0.001f)
        assertEquals(0.25f, prefs.getGamepadOpacity(), 0.001f)
        assertEquals(1.25f, prefs.getGamepadScale(), 0.001f)
        assertEquals(SimulatorPrefs.THEME_LIGHT, prefs.getThemeMode())
        assertEquals(SimulatorPrefs.FACE_LAYOUT_XBOX, prefs.getFaceButtonLayout())
        assertEquals(SimulatorPrefs.ORIENTATION_SYSTEM, prefs.getOrientationMode())
        assertEquals(SimulatorPrefs.MODE_BOTH, prefs.getLeftControlMode())
        assertEquals(SimulatorPrefs.MODE_PRIMARY, prefs.getRightControlMode())
        assertEquals(SimulatorPrefs.SORT_RECENT, prefs.getTopSortMode())
        assertEquals(SimulatorPrefs.SORT_AZ, prefs.getBottomSortMode())
        assertEquals(SimulatorPrefs.LAYOUT_3_LAYER, prefs.getLandscapeLayoutMode())
        assertEquals(SimulatorPrefs.LAYOUT_2_LAYER, prefs.getPortraitLayoutMode())
    }
}
