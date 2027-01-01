package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AngleUnit
import com.example.core.AtmosphereTheme
import com.example.core.HistoryEntry
import com.example.core.PrecisionMode
import com.example.core.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

private val Context.vitroDataStore: DataStore<Preferences> by preferencesDataStore(name = "vitro_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val THOUSANDS_GROUPING = booleanPreferencesKey("thousands_grouping")
        val PRECISION = stringPreferencesKey("precision")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val HISTORY_JSON = stringPreferencesKey("history_json")
        val MEMORY_VALUE = stringPreferencesKey("memory_value")
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val SCIENTIFIC_EXPANDED = booleanPreferencesKey("scientific_expanded")
    }

    val preferencesFlow: Flow<UserPreferences> = context.vitroDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            UserPreferences(
                theme = AtmosphereTheme.fromId(prefs[Keys.THEME]),
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                thousandsGrouping = prefs[Keys.THOUSANDS_GROUPING] ?: true,
                precision = prefs[Keys.PRECISION]?.let { name ->
                    PrecisionMode.entries.firstOrNull { it.name == name }
                } ?: PrecisionMode.AUTO,
                customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { path ->
                    path.isNotBlank() && File(path).exists()
                }
            )
        }

    val historyFlow: Flow<List<HistoryEntry>> = context.vitroDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> decodeHistory(prefs[Keys.HISTORY_JSON]) }

    val memoryFlow: Flow<Double?> = context.vitroDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.MEMORY_VALUE]?.toDoubleOrNull() }

    val angleUnitFlow: Flow<AngleUnit> = context.vitroDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            if (prefs[Keys.ANGLE_UNIT] == AngleUnit.RAD.name) AngleUnit.RAD else AngleUnit.DEG
        }

    val scientificExpandedFlow: Flow<Boolean> = context.vitroDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs -> prefs[Keys.SCIENTIFIC_EXPANDED] ?: false }

    suspend fun setTheme(theme: AtmosphereTheme) {
        context.vitroDataStore.edit { it[Keys.THEME] = theme.id }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.vitroDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.vitroDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setThousandsGrouping(enabled: Boolean) {
        context.vitroDataStore.edit { it[Keys.THOUSANDS_GROUPING] = enabled }
    }

    suspend fun setPrecision(mode: PrecisionMode) {
        context.vitroDataStore.edit { it[Keys.PRECISION] = mode.name }
    }

    suspend fun setHistory(entries: List<HistoryEntry>) {
        val capped = entries.take(MAX_HISTORY_ENTRIES)
        val json = encodeHistory(capped)
        context.vitroDataStore.edit { it[Keys.HISTORY_JSON] = json }
    }

    suspend fun setMemory(value: Double?) {
        context.vitroDataStore.edit { prefs ->
            if (value == null) prefs.remove(Keys.MEMORY_VALUE)
            else prefs[Keys.MEMORY_VALUE] = value.toString()
        }
    }

    suspend fun setAngleUnit(unit: AngleUnit) {
        context.vitroDataStore.edit { it[Keys.ANGLE_UNIT] = unit.name }
    }

    suspend fun setScientificExpanded(expanded: Boolean) {
        context.vitroDataStore.edit { it[Keys.SCIENTIFIC_EXPANDED] = expanded }
    }

    /**
     * Copies a user-picked Photo Picker URI into app internal storage so it persists cleanly
     * across reboots without requesting broad storage permissions.
     */
    suspend fun saveCustomWallpaper(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val destFile = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            // Clean up older custom wallpaper files
            context.filesDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("custom_wallpaper_") && f != destFile) {
                    f.delete()
                }
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            context.vitroDataStore.edit { it[Keys.CUSTOM_WALLPAPER_PATH] = destFile.absolutePath }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resetWallpaper() {
        withContext(Dispatchers.IO) {
            context.filesDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("custom_wallpaper_")) f.delete()
            }
        }
        context.vitroDataStore.edit { it.remove(Keys.CUSTOM_WALLPAPER_PATH) }
    }

    companion object {
        const val MAX_HISTORY_ENTRIES = 100

        internal fun encodeHistory(entries: List<HistoryEntry>): String {
            val arr = JSONArray()
            for (e in entries) {
                val obj = JSONObject().apply {
                    put("id", e.id)
                    put("expression", e.expression)
                    put("result", e.result)
                    put("numericValue", e.numericValue)
                    put("angleUnit", e.angleUnit.name)
                    put("timestampMillis", e.timestampMillis)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        internal fun decodeHistory(raw: String?): List<HistoryEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                val out = ArrayList<HistoryEntry>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    out.add(
                        HistoryEntry(
                            id = obj.optString("id", "$i"),
                            expression = obj.optString("expression", ""),
                            result = obj.optString("result", ""),
                            numericValue = obj.optDouble("numericValue", 0.0),
                            angleUnit = if (obj.optString("angleUnit") == AngleUnit.RAD.name) {
                                AngleUnit.RAD
                            } else AngleUnit.DEG,
                            timestampMillis = obj.optLong("timestampMillis", 0L)
                        )
                    )
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
