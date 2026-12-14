package com.mejme.yemektarifi.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mejme.yemektarifi.domain.model.AppSettings
import com.mejme.yemektarifi.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Telefonda kalıcı küçük bir veri deposu (uygulama kapansa da veriler kalır)
private val Context.dataStore by preferencesDataStore(name = "kullanici_verisi")

/**
 * Kullanıcı verilerini DataStore'da saklar:
 * tiklenen adımlar, favoriler, ayarlar ve tariflere eklenen kendi fotoğrafları.
 */
class DataStoreUserDataRepository(context: Context) : UserDataRepository {

    private val store = context.dataStore

    // ---------- Anahtarlar ----------
    private fun stepsKey(recipeId: String) = stringSetPreferencesKey("adimlar_$recipeId")
    private fun photoKey(recipeId: String) = stringPreferencesKey("foto_$recipeId")
    private val favKey = stringSetPreferencesKey("favoriler")
    private val apiKey = stringPreferencesKey("gemini_anahtar")
    private val modelKey = stringPreferencesKey("gemini_model")
    private val scaleKey = floatPreferencesKey("yazi_olcegi")
    private val screenKey = booleanPreferencesKey("ekran_acik")
    private val basicsKey = booleanPreferencesKey("temel_malzemeler_evde")

    // ---------- Tiklenen adımlar ----------
    override fun checkedSteps(recipeId: String): Flow<Set<String>> =
        store.data.map { it[stepsKey(recipeId)] ?: emptySet() }

    override suspend fun setStepChecked(recipeId: String, stepId: String, checked: Boolean) {
        store.edit { p ->
            val current = p[stepsKey(recipeId)] ?: emptySet()
            p[stepsKey(recipeId)] = if (checked) current + stepId else current - stepId
        }
    }

    override suspend fun resetSteps(recipeId: String) {
        store.edit { it.remove(stepsKey(recipeId)) }
    }

    // ---------- Favoriler ----------
    override val favorites: Flow<Set<String>> = store.data.map { it[favKey] ?: emptySet() }

    override suspend fun toggleFavorite(recipeId: String) {
        store.edit { p ->
            val current = p[favKey] ?: emptySet()
            p[favKey] = if (recipeId in current) current - recipeId else current + recipeId
        }
    }

    // ---------- Ayarlar ----------
    private fun Preferences.toSettings() = AppSettings(
        apiKey = this[apiKey] ?: "",
        model = this[modelKey] ?: AppSettings.DEFAULT_MODEL,
        textScale = this[scaleKey] ?: 1f,
        keepScreenOn = this[screenKey] ?: true,
        basicsAtHome = this[basicsKey] ?: true
    )

    override val settings: Flow<AppSettings> = store.data.map { it.toSettings() }

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        store.edit { p ->
            val n = transform(p.toSettings())
            p[apiKey] = n.apiKey
            p[modelKey] = n.model
            p[scaleKey] = n.textScale
            p[screenKey] = n.keepScreenOn
            p[basicsKey] = n.basicsAtHome
        }
    }

    // ---------- Benim notum ----------
    private fun noteKey(recipeId: String) = stringPreferencesKey("not_$recipeId")

    override fun note(recipeId: String): Flow<String> = store.data.map { it[noteKey(recipeId)] ?: "" }

    override suspend fun setNote(recipeId: String, text: String) {
        store.edit { it[noteKey(recipeId)] = text }
    }

    // ---------- Kendi fotoğrafın ----------
    override fun customPhoto(recipeId: String): Flow<String?> = store.data.map { it[photoKey(recipeId)] }

    override suspend fun setCustomPhoto(recipeId: String, path: String?) {
        store.edit { p ->
            if (path == null) {
                p.remove(photoKey(recipeId))
            } else {
                p[photoKey(recipeId)] = path
            }
        }
    }
}
