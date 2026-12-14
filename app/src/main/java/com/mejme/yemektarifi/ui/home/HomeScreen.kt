package com.mejme.yemektarifi.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mejme.yemektarifi.domain.model.Cuisine
import com.mejme.yemektarifi.domain.model.Difficulty
import com.mejme.yemektarifi.domain.model.Recipe
import com.mejme.yemektarifi.domain.repository.RecipeRepository
import com.mejme.yemektarifi.domain.repository.UserDataRepository
import com.mejme.yemektarifi.domain.text.TextNormalizer
import com.mejme.yemektarifi.ui.common.CuisineTag
import com.mejme.yemektarifi.ui.common.DifficultyBadge
import com.mejme.yemektarifi.ui.common.WikiImage
import com.mejme.yemektarifi.ui.common.appViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// =====================================================================
// ANA SAYFA: tarif kartları + arama + zorluk filtresi + favoriler
// =====================================================================

data class RecipeCardUi(val recipe: Recipe, val cuisine: Cuisine?, val favorite: Boolean)

data class HomeUiState(
    val loading: Boolean = true,
    val query: String = "",
    val difficulty: Difficulty? = null,
    val onlyFavorites: Boolean = false,
    val items: List<RecipeCardUi> = emptyList(),
    val total: Int = 0
)

class HomeViewModel(
    private val repo: RecipeRepository,
    private val userData: UserDataRepository
) : ViewModel() {

    private data class Data(val recipes: List<Recipe>, val cuisines: Map<String, Cuisine>)

    private val data = MutableStateFlow<Data?>(null)
    private val query = MutableStateFlow("")
    private val difficulty = MutableStateFlow<Difficulty?>(null)
    private val onlyFav = MutableStateFlow(false)

    init {
        viewModelScope.launch { data.value = Data(repo.recipes(), repo.cuisines()) }
    }

    val state: StateFlow<HomeUiState> =
        combine(data, userData.favorites, query, difficulty, onlyFav) { d, favs, q, diff, of ->
            if (d == null) return@combine HomeUiState(loading = true)
            val nq = TextNormalizer.normalize(q)
            val items = d.recipes
                .asSequence()
                .filter { diff == null || it.difficulty == diff }
                .filter { !of || it.id in favs }
                .filter { r ->
                    // İsimde veya etiketlerde arama (Türkçe karakter duyarsız)
                    nq.isEmpty() || TextNormalizer.normalize(r.name).contains(nq) ||
                        r.tags.any { TextNormalizer.normalize(it).contains(nq) }
                }
                .sortedWith(compareBy<Recipe> { it.difficulty.order }.thenBy { it.name })
                .map { RecipeCardUi(it, d.cuisines[it.cuisine], it.id in favs) }
                .toList()
            HomeUiState(false, q, diff, of, items, d.recipes.size)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun setQuery(q: String) { query.value = q }
    fun setDifficulty(d: Difficulty?) { difficulty.value = if (difficulty.value == d) null else d }
    fun toggleOnlyFavorites() { onlyFav.value = !onlyFav.value }
    fun toggleFavorite(id: String) = viewModelScope.launch { userData.toggleFavorite(id) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onOpenRecipe: (String) -> Unit) {
    val vm = appViewModel { HomeViewModel(it.recipeRepository, it.userDataRepository) }
    val s by vm.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // Başlık
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text("Bugün ne pişiriyoruz? 👩‍🍳", style = MaterialTheme.typography.headlineSmall)
            Text(
                "${s.total} tarif • adım adım, hiç bilmeyenler için",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Arama kutusu
        OutlinedTextField(
            value = s.query,
            onValueChange = vm::setQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("Yemek ara (örn. çorba, köfte)") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (s.query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Clear, "Temizle") }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )

        // Filtre çipleri: favoriler + zorluk seviyeleri
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = s.onlyFavorites,
                    onClick = vm::toggleOnlyFavorites,
                    label = { Text("❤️ Favoriler") }
                )
            }
            items(Difficulty.entries) { d ->
                FilterChip(
                    selected = s.difficulty == d,
                    onClick = { vm.setDifficulty(d) },
                    label = { Text(d.label) }
                )
            }
        }

        when {
            s.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            s.items.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Bu filtreye uyan tarif yok 🤷", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(s.items, key = { it.recipe.id }) { item ->
                    RecipeCard(
                        item = item,
                        onClick = { onOpenRecipe(item.recipe.id) },
                        onFavorite = { vm.toggleFavorite(item.recipe.id) }
                    )
                }
            }
        }
    }
}

/** Tek bir tarif kartı: görsel + ad + kısa açıklama + mutfak/zorluk/süre */
@Composable
fun RecipeCard(item: RecipeCardUi, onClick: () -> Unit, onFavorite: () -> Unit) {
    val r = item.recipe
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box {
            WikiImage(
                wiki = r.wiki,
                emoji = r.emoji,
                modifier = Modifier.fillMaxWidth().height(170.dp),
                customPath = null,
                contentDescription = r.name
            )
            // Sağ üstte favori kalbi
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.35f),
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
            ) {
                IconButton(onClick = onFavorite) {
                    Icon(
                        if (item.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favori",
                        tint = if (item.favorite) Color(0xFFFF6B6B) else Color.White
                    )
                }
            }
        }
        Column(Modifier.padding(14.dp)) {
            Text("${r.emoji} ${r.name}", style = MaterialTheme.typography.titleLarge)
            if (r.summary.isNotBlank()) {
                Text(
                    r.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CuisineTag(item.cuisine)
                DifficultyBadge(r.difficulty)
                Text("⏱️ ${r.totalMinutes} dk", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
