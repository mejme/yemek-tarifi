package com.mejme.yemektarifi.data.json

import android.content.Context
import android.util.Log
import com.mejme.yemektarifi.domain.model.Cuisine
import com.mejme.yemektarifi.domain.model.CuisineCatalog
import com.mejme.yemektarifi.domain.model.IngredientCatalog
import com.mejme.yemektarifi.domain.model.IngredientDef
import com.mejme.yemektarifi.domain.model.Recipe
import com.mejme.yemektarifi.domain.model.RecipePack
import com.mejme.yemektarifi.domain.model.Technique
import com.mejme.yemektarifi.domain.model.TechniqueCatalog
import com.mejme.yemektarifi.domain.repository.RecipeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Tarifleri uygulamanın içindeki assets/recipes klasöründen okur.
 *
 * Yeni tarif eklemek için: assets/recipes/packs/ içine yeni bir .json paketi koymak yeterli.
 * Bu sınıf klasördeki TÜM paketleri otomatik bulur ve birleştirir (kod değişikliği gerekmez).
 */
class AssetRecipeRepository(
    private val context: Context,
    private val json: Json
) : RecipeRepository {

    // Veriler bir kez okunup bellekte tutulur
    private class Loaded(
        val recipes: List<Recipe>,
        val cuisines: Map<String, Cuisine>,
        val ingredients: Map<String, IngredientDef>,
        val techniques: Map<String, Technique>
    )

    private val mutex = Mutex()           // Aynı anda iki kez yüklemeyi engeller
    private var cache: Loaded? = null

    private suspend fun load(): Loaded = mutex.withLock {
        cache ?: withContext(Dispatchers.IO) {
            val assets = context.assets
            fun read(path: String) = assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

            val cuisines = json.decodeFromString<CuisineCatalog>(read("recipes/cuisines.json"))
                .cuisines.associateBy { it.id }
            val ingredients = json.decodeFromString<IngredientCatalog>(read("recipes/ingredients.json"))
                .ingredients.associateBy { it.id }
            val techniques = json.decodeFromString<TechniqueCatalog>(read("recipes/techniques.json"))
                .techniques.associateBy { it.id }

            // packs klasöründeki tüm .json dosyalarını sırayla oku
            val packFiles = assets.list("recipes/packs").orEmpty().filter { it.endsWith(".json") }.sorted()
            val recipes = packFiles.flatMap { file ->
                runCatching { json.decodeFromString<RecipePack>(read("recipes/packs/$file")).recipes }
                    .onFailure { Log.e("TarifYukle", "$file okunamadı", it) }
                    .getOrDefault(emptyList())
            }.distinctBy { it.id }

            Loaded(recipes, cuisines, ingredients, techniques)
        }.also { cache = it }
    }

    override suspend fun recipes() = load().recipes
    override suspend fun recipe(id: String) = load().recipes.firstOrNull { it.id == id }
    override suspend fun cuisines() = load().cuisines
    override suspend fun ingredients() = load().ingredients
    override suspend fun techniques() = load().techniques
}
