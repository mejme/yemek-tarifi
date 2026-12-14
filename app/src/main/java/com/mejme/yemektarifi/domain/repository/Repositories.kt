package com.mejme.yemektarifi.domain.repository

import com.mejme.yemektarifi.domain.model.AppSettings
import com.mejme.yemektarifi.domain.model.ChatMessage
import com.mejme.yemektarifi.domain.model.Cuisine
import com.mejme.yemektarifi.domain.model.IngredientDef
import com.mejme.yemektarifi.domain.model.Recipe
import com.mejme.yemektarifi.domain.model.Technique
import kotlinx.coroutines.flow.Flow

// =====================================================================
// DEPO ARAYÜZLERİ (sözleşmeler)
// Arayüz katmanı sadece bu arayüzleri bilir; verinin JSON'dan mı,
// internetten mi geldiğini bilmez. Böylece kaynağı değiştirmek kolaydır.
// =====================================================================

/** Tarif, mutfak, malzeme ve teknik verileri */
interface RecipeRepository {
    suspend fun recipes(): List<Recipe>
    suspend fun recipe(id: String): Recipe?
    suspend fun cuisines(): Map<String, Cuisine>
    suspend fun ingredients(): Map<String, IngredientDef>
    suspend fun techniques(): Map<String, Technique>
}

/** Kullanıcıya ait kalıcı veriler: tiklenen adımlar, favoriler, ayarlar, kendi fotoğrafları */
interface UserDataRepository {
    fun checkedSteps(recipeId: String): Flow<Set<String>>
    suspend fun setStepChecked(recipeId: String, stepId: String, checked: Boolean)
    suspend fun resetSteps(recipeId: String)

    val favorites: Flow<Set<String>>
    suspend fun toggleFavorite(recipeId: String)

    val settings: Flow<AppSettings>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)

    fun note(recipeId: String): Flow<String>
    suspend fun setNote(recipeId: String, text: String)

    fun customPhoto(recipeId: String): Flow<String?>
    suspend fun setCustomPhoto(recipeId: String, path: String?)
}

/** Yapay zeka asistanı */
interface AssistantRepository {
    suspend fun ask(systemPrompt: String, history: List<ChatMessage>): Result<String>
}

/** Vikipedi'den yemek/teknik görseli bulma */
interface ImageRepository {
    suspend fun resolveWikiImage(candidates: List<String>): String?
}
