package com.mejme.yemektarifi.ui.detail

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mejme.yemektarifi.domain.model.Cuisine
import com.mejme.yemektarifi.domain.model.IngredientDef
import com.mejme.yemektarifi.domain.model.Recipe
import com.mejme.yemektarifi.domain.model.Technique
import com.mejme.yemektarifi.domain.repository.RecipeRepository
import com.mejme.yemektarifi.domain.repository.UserDataRepository
import com.mejme.yemektarifi.domain.usecase.BuildShareTextUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/** Tarif detay ekranının tüm durumu */
data class DetailUiState(
    val loading: Boolean = true,
    val recipe: Recipe? = null,
    val cuisine: Cuisine? = null,
    val ingredients: Map<String, IngredientDef> = emptyMap(),
    val techniques: Map<String, Technique> = emptyMap(),
    val checked: Set<String> = emptySet(),
    val favorite: Boolean = false,
    val servings: Int = 1,
    val customPhoto: String? = null,
    val note: String? = null          // null = henüz yüklenmedi
) {
    val totalSteps: Int get() = recipe?.allSteps?.size ?: 0
    val doneSteps: Int get() = recipe?.allSteps?.count { it.id in checked } ?: 0
}

class DetailViewModel(
    private val recipeId: String,
    private val repo: RecipeRepository,
    private val userData: UserDataRepository,
    private val buildShare: BuildShareTextUseCase,
    private val appContext: Context
) : ViewModel() {

    private val base = MutableStateFlow(DetailUiState())
    private val servingsOverride = MutableStateFlow<Int?>(null)   // Kullanıcı porsiyonu değiştirirse

    val state: StateFlow<DetailUiState> = combine(
        base,
        userData.checkedSteps(recipeId),
        userData.favorites,
        servingsOverride,
        combine(userData.customPhoto(recipeId), userData.note(recipeId)) { p, n -> p to n }
    ) { b, checked, favs, srv, (photo, note) ->
        b.copy(
            checked = checked,
            favorite = recipeId in favs,
            servings = srv ?: (b.recipe?.servings ?: 1),
            customPhoto = photo,
            note = note
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailUiState())

    init {
        viewModelScope.launch {
            val r = repo.recipe(recipeId)
            base.value = DetailUiState(
                loading = false,
                recipe = r,
                cuisine = r?.let { repo.cuisines()[it.cuisine] },
                ingredients = repo.ingredients(),
                techniques = repo.techniques()
            )
        }
    }

    fun toggleStep(stepId: String, checked: Boolean) = viewModelScope.launch {
        userData.setStepChecked(recipeId, stepId, checked)
    }

    /** "Benim notum" kutusundaki yazıyı kaydeder */
    fun saveNote(text: String) = viewModelScope.launch { userData.setNote(recipeId, text) }

    fun resetSteps() = viewModelScope.launch { userData.resetSteps(recipeId) }

    fun toggleFavorite() = viewModelScope.launch { userData.toggleFavorite(recipeId) }

    /** Porsiyonu 1 ile 20 arasında artırıp azaltır; malzeme miktarları otomatik ölçeklenir */
    fun changeServings(delta: Int) {
        servingsOverride.value = (state.value.servings + delta).coerceIn(1, 20)
    }

    /** WhatsApp'a gönderilecek metin (seçili porsiyona göre) */
    fun shareText(): String? {
        val s = state.value
        val r = s.recipe ?: return null
        return buildShare(r, s.cuisine, s.ingredients, s.servings)
    }

    /** Galeriden seçilen fotoğrafı uygulamanın kendi klasörüne kopyalar ve tarifin görseli yapar */
    fun setCustomPhoto(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            val dir = File(appContext.filesDir, "fotograflar").apply { mkdirs() }
            // Eski fotoğrafı sil (yer kaplamasın)
            userData.customPhoto(recipeId).first()?.let { File(it).delete() }
            val file = File(dir, "${recipeId}_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            userData.setCustomPhoto(recipeId, file.absolutePath)
        }
    }

    /** Kendi fotoğrafını kaldırıp Vikipedi görseline geri döner */
    fun clearCustomPhoto() = viewModelScope.launch(Dispatchers.IO) {
        userData.customPhoto(recipeId).first()?.let { File(it).delete() }
        userData.setCustomPhoto(recipeId, null)
    }
}
