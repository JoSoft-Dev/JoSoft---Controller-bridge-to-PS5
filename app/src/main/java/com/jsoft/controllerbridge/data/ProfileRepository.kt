package com.jsoft.controllerbridge.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jsoft.controllerbridge.model.InputProfile
import com.jsoft.controllerbridge.model.Macro
import com.jsoft.controllerbridge.model.PsButton
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.profileStore: DataStore<Preferences> by preferencesDataStore(name = "input_profile")

class ProfileRepository(private val context: Context) {

    suspend fun load(): InputProfile = try {
        decode(context.profileStore.data.first())
    } catch (e: IOException) {
        InputProfile.default()
    }

    suspend fun save(profile: InputProfile) {
        context.profileStore.edit { encode(profile, it) }
    }

    private fun encode(p: InputProfile, prefs: androidx.datastore.preferences.core.MutablePreferences) {
        prefs[K_MAP] = p.buttonMap.entries.joinToString(",") { "${it.key}:${it.value.name}" }
        prefs[K_LEFT_DZ] = p.leftDeadzone
        prefs[K_RIGHT_DZ] = p.rightDeadzone
        val arr = JSONArray()
        p.macros.forEach { arr.put(JSONObject().put("l", it.label).put("t", it.text)) }
        prefs[K_MACROS] = arr.toString()
    }

    private fun decode(prefs: Preferences): InputProfile {
        val d = InputProfile.default()
        val map = prefs[K_MAP]?.let(::decodeMap) ?: d.buttonMap
        val macros = prefs[K_MACROS]?.let(::decodeMacros) ?: d.macros
        return InputProfile(
            buttonMap = map,
            leftDeadzone = (prefs[K_LEFT_DZ] ?: d.leftDeadzone).coerceIn(0f, 0.6f),
            rightDeadzone = (prefs[K_RIGHT_DZ] ?: d.rightDeadzone).coerceIn(0f, 0.6f),
            macros = macros,
        )
    }

    private fun decodeMap(s: String): Map<Int, PsButton> =
        s.split(',').mapNotNull { entry ->
            val parts = entry.split(':')
            if (parts.size != 2) return@mapNotNull null
            val code = parts[0].toIntOrNull() ?: return@mapNotNull null
            val button = PsButton.entries.firstOrNull { it.name == parts[1] } ?: return@mapNotNull null
            code to button
        }.toMap()

    private fun decodeMacros(s: String): List<Macro> = try {
        val arr = JSONArray(s)
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Macro(o.getString("l"), o.getString("t"))
        }
    } catch (e: Exception) {
        InputProfile.DefaultMacros
    }

    private companion object {
        val K_MAP = stringPreferencesKey("button_map")
        val K_LEFT_DZ = floatPreferencesKey("left_deadzone")
        val K_RIGHT_DZ = floatPreferencesKey("right_deadzone")
        val K_MACROS = stringPreferencesKey("macros")
    }
}
