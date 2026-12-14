package com.mejme.yemektarifi.ui.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mejme.yemektarifi.domain.model.ChatMessage
import com.mejme.yemektarifi.domain.model.IngredientDef
import com.mejme.yemektarifi.domain.model.Recipe
import com.mejme.yemektarifi.domain.model.Technique
import com.mejme.yemektarifi.domain.repository.AssistantRepository
import com.mejme.yemektarifi.domain.repository.RecipeRepository
import com.mejme.yemektarifi.domain.repository.UserDataRepository
import com.mejme.yemektarifi.domain.usecase.BuildAssistantPromptUseCase
import com.mejme.yemektarifi.ui.common.appViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// =====================================================================
// YAPAY ZEKA MUTFAK ASİSTANI
// Bir tariften açılırsa: hangi yemekte ve hangi adımda olduğunu bilir.
// =====================================================================

data class AssistantUiState(
    val messages: List<ChatMessage> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val recipeName: String? = null,
    val currentStep: String? = null,
    val hasApiKey: Boolean = true
)

class AssistantViewModel(
    private val recipeId: String?,
    private val repo: RecipeRepository,
    private val userData: UserDataRepository,
    private val assistant: AssistantRepository,
    private val prompt: BuildAssistantPromptUseCase
) : ViewModel() {

    private data class Ctx(
        val recipe: Recipe?,
        val defs: Map<String, IngredientDef>,
        val techniques: Map<String, Technique>
    )

    private val ctx = MutableStateFlow(Ctx(null, emptyMap(), emptyMap()))
    private val messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val loading = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val checkedFlow = if (recipeId != null) userData.checkedSteps(recipeId) else flowOf(emptySet())

    init {
        viewModelScope.launch {
            ctx.value = Ctx(recipeId?.let { repo.recipe(it) }, repo.ingredients(), repo.techniques())
        }
    }

    val state: StateFlow<AssistantUiState> = combine(
        combine(ctx, checkedFlow) { c, checked -> c to checked },
        messages, loading, error, userData.settings
    ) { (c, checked), msgs, load, err, settings ->
        val cur = c.recipe?.let { prompt.currentStep(it, checked, c.defs) }
        AssistantUiState(
            messages = msgs,
            loading = load,
            error = err,
            recipeName = c.recipe?.name,
            currentStep = cur?.let { "Adım ${it.first}: ${it.second}" },
            hasApiKey = settings.apiKey.isNotBlank()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssistantUiState())

    /** Soruyu gönderir; tarifin güncel durumu (tiklenen adımlar) o anda okunup talimata eklenir */
    fun send(text: String) {
        val q = text.trim()
        if (q.isEmpty() || loading.value) return
        val userMsg = ChatMessage(true, q)
        messages.value = messages.value + userMsg
        loading.value = true
        error.value = null
        viewModelScope.launch {
            val c = ctx.value
            val checked = checkedFlow.first()
            val system = prompt(c.recipe, c.defs, c.techniques, checked)
            assistant.ask(system, messages.value).fold(
                onSuccess = { answer -> messages.value = messages.value + ChatMessage(false, answer) },
                onFailure = { e ->
                    // Başarısız soruyu geçmişten çıkar (sohbet sırası bozulmasın)
                    messages.value = messages.value - userMsg
                    error.value = e.message ?: "Bilinmeyen hata"
                }
            )
            loading.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(recipeId: String?, onBack: () -> Unit, onOpenSettings: () -> Unit) {
    val vm = appViewModel(key = "asistan_${recipeId ?: "genel"}") {
        AssistantViewModel(recipeId, it.recipeRepository, it.userDataRepository, it.assistantRepository, it.buildAssistantPrompt)
    }
    val s by vm.state.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Yeni mesaj gelince en alta kaydır
    LaunchedEffect(s.messages.size, s.loading) {
        val count = s.messages.size + (if (s.loading) 1 else 0)
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    // Hızlı sorular: tarifteyken bağlama uygun, değilken genel
    val quick = if (s.recipeName != null) listOf(
        "Altı tutmaya başladı, ne yapmalıyım?",
        "Bu adımı nasıl yapacağım?",
        "Elimde bir malzeme yok, yerine ne kullanabilirim?",
        "Kıvamı nasıl olmalı?",
        "Pişip pişmediğini nasıl anlarım?"
    ) else listOf(
        "Yemek yapmaya nereden başlamalıyım?",
        "Mutfakta mutlaka olması gereken malzemeler neler?",
        "Soğan doğrarken gözüm yanmasın diye ne yapayım?"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🤖 Mutfak Asistanı") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            // Bağlam kartı: hangi yemek, hangi adım
            if (s.recipeName != null) {
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("📍 ${s.recipeName}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.currentStep ?: "Tüm adımlar tamamlandı 🎉",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3
                        )
                    }
                }
            }
            if (!s.hasApiKey) {
                Card(
                    Modifier.fillMaxWidth().padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Asistanın çalışması için Gemini API anahtarı gerekli 🔑", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onOpenSettings) { Text("Ayarlara git") }
                    }
                }
            }

            // Mesajlar
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (s.messages.isEmpty()) {
                    item {
                        Text(
                            "Mutfakta takıldığın her şeyi sorabilirsin. Aşağıdaki hazır sorulardan birine dokun ya da kendin yaz. 👇",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(s.messages) { m -> Bubble(m) }
                if (s.loading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.padding(8.dp))
                            Text("Düşünüyorum…")
                        }
                    }
                }
            }

            s.error?.let {
                Text(
                    "⚠️ $it",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Hazır sorular
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quick) { q -> AssistChip(onClick = { vm.send(q) }, label = { Text(q) }) }
            }

            // Yazma alanı
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Sorunu yaz…") },
                    shape = RoundedCornerShape(20.dp),
                    maxLines = 4
                )
                FilledIconButton(
                    onClick = { vm.send(input); input = "" },
                    enabled = input.isNotBlank() && !s.loading,
                    modifier = Modifier.padding(start = 8.dp)
                ) { Icon(Icons.AutoMirrored.Filled.Send, "Gönder") }
            }
        }
    }
}

/** Sohbet balonu: kullanıcı sağda, asistan solda */
@Composable
private fun Bubble(m: ChatMessage) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (m.fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Text(
            m.text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (m.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (m.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(12.dp)
        )
    }
}
