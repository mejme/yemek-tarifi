package com.mejme.yemektarifi.ui.pantry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mejme.yemektarifi.domain.model.IngredientDef
import com.mejme.yemektarifi.domain.model.Recipe
import com.mejme.yemektarifi.domain.repository.RecipeRepository
import com.mejme.yemektarifi.domain.repository.UserDataRepository
import com.mejme.yemektarifi.domain.text.TextNormalizer
import com.mejme.yemektarifi.domain.usecase.MatchPantryUseCase
import com.mejme.yemektarifi.domain.usecase.PantryMatch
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
// "ELİMDEKİ MALZEMELERLE NE YAPABİLİRİM?" EKRANI
// Yazdıkça filtrelenen arama + kategorilere göre çoklu seçim + eşleşen tarifler
// =====================================================================

data class PantryUiState(
    val query: String = "",
    val suggestions: List<IngredientDef> = emptyList(),
    val selected: List<IngredientDef> = emptyList(),
    val categories: Map<String, List<IngredientDef>> = emptyMap(),
    val results: List<PantryMatch> = emptyList(),
    val basicsAtHome: Boolean = true
)

class PantryViewModel(
    private val repo: RecipeRepository,
    userData: UserDataRepository,
    private val match: MatchPantryUseCase
) : ViewModel() {

    private data class Data(val recipes: List<Recipe>, val defs: Map<String, IngredientDef>)

    private val data = MutableStateFlow<Data?>(null)
    private val query = MutableStateFlow("")
    private val selected = MutableStateFlow<List<String>>(emptyList())   // Seçim sırası korunur

    init {
        viewModelScope.launch { data.value = Data(repo.recipes(), repo.ingredients()) }
    }

    val state: StateFlow<PantryUiState> =
        combine(data, query, selected, userData.settings) { d, q, sel, settings ->
            if (d == null) return@combine PantryUiState(query = q)
            val nq = TextNormalizer.normalize(q)
            // Yazılan harflerle başlayan veya içeren malzemeler (eş anlamlılar dahil)
            val suggestions = if (nq.isEmpty()) emptyList() else d.defs.values
                .filter { it.id !in sel }
                .filter { def ->
                    (listOf(def.name) + def.aliases).any { TextNormalizer.normalize(it).contains(nq) }
                }
                .sortedWith(compareBy<IngredientDef> { !TextNormalizer.normalize(it.name).startsWith(nq) }.thenBy { it.name })
                .take(8)
            PantryUiState(
                query = q,
                suggestions = suggestions,
                selected = sel.mapNotNull { d.defs[it] },
                categories = d.defs.values
                    .filter { !(settings.basicsAtHome && it.basic) }
                    .sortedBy { it.name }
                    .groupBy { it.category }
                    .toSortedMap(),
                results = match(d.recipes, d.defs, sel.toSet(), settings.basicsAtHome),
                basicsAtHome = settings.basicsAtHome
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PantryUiState())

    fun setQuery(q: String) { query.value = q }

    fun toggle(id: String) {
        selected.value = if (id in selected.value) selected.value - id else selected.value + id
        query.value = ""
    }

    fun clear() { selected.value = emptyList() }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PantryScreen(onOpenRecipe: (String) -> Unit) {
    val vm = appViewModel { PantryViewModel(it.recipeRepository, it.userDataRepository, it.matchPantry) }
    val s by vm.state.collectAsStateWithLifecycle()
    val selectedIds = s.selected.map { it.id }.toSet()

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Elimde ne var? 🥕", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Malzemeleri seç, yapabileceğin yemekleri göstereyim." +
                    if (s.basicsAtHome) " (Tuz, su, karabiber, sıvı yağ evde var sayılır.)" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Arama kutusu
        item {
            OutlinedTextField(
                value = s.query,
                onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Malzeme yaz (örn. dom...)") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (s.query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Clear, "Temizle") }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }

        // Otomatik tamamlama önerileri
        items(s.suggestions, key = { "oneri_" + it.id }) { def ->
            ListItem(
                headlineContent = { Text(def.name) },
                supportingContent = { Text(def.category) },
                leadingContent = { Text("➕") },
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { vm.toggle(def.id) }
            )
        }
        if (s.query.isNotEmpty() && s.suggestions.isEmpty()) {
            item { Text("Bu isimde malzeme bulunamadı", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        // Seçilen malzemeler
        if (s.selected.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Seçtiklerin (${s.selected.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = vm::clear) { Text("Temizle") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.selected.forEach { def ->
                        InputChip(
                            selected = true,
                            onClick = { vm.toggle(def.id) },
                            label = { Text(def.name) },
                            trailingIcon = { Icon(Icons.Filled.Close, "Kaldır", Modifier.size(18.dp)) }
                        )
                    }
                }
            }
        }

        // Sonuçlar
        if (s.selected.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Yapabileceklerin 🍽️", style = MaterialTheme.typography.titleLarge)
                if (s.results.isEmpty()) {
                    Text("Bu malzemelerle eşleşen tarif yok. Birkaç malzeme daha ekle.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(s.results, key = { "sonuc_" + it.recipe.id }) { m -> MatchCard(m) { onOpenRecipe(m.recipe.id) } }
        }

        // Kategorilere göre tüm malzemeler (çoktan seçmeli)
        if (s.query.isEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Ya da listeden seç", style = MaterialTheme.typography.titleLarge)
            }
            s.categories.forEach { (cat, defs) ->
                item(key = "kategori_$cat") {
                    Text(cat, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        defs.forEach { def ->
                            FilterChip(
                                selected = def.id in selectedIds,
                                onClick = { vm.toggle(def.id) },
                                label = { Text(def.name) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Eşleşen tarif kartı: "Tüm malzemeler tam" / "1 malzeme eksik: ..." */
@Composable
private fun MatchCard(m: PantryMatch, onClick: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            WikiImage(
                wiki = m.recipe.wiki,
                emoji = m.recipe.emoji,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
            )
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(m.recipe.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DifficultyBadge(m.recipe.difficulty)
                val status = when (m.missing.size) {
                    0 -> "✅ Tüm malzemeler tam!"
                    1 -> "⚠️ 1 malzeme eksik: ${m.missing.first()}"
                    else -> "🛒 ${m.missing.size} malzeme eksik: ${m.missing.take(4).joinToString()}" +
                        if (m.missing.size > 4) "…" else ""
                }
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (m.missing.isEmpty()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
