package com.mejme.yemektarifi.ui.detail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejme.yemektarifi.domain.model.AppSettings
import com.mejme.yemektarifi.domain.text.AmountFormatter
import com.mejme.yemektarifi.ui.common.CuisineTag
import com.mejme.yemektarifi.ui.common.DifficultyBadge
import com.mejme.yemektarifi.ui.common.ShareUtils
import com.mejme.yemektarifi.ui.common.WikiImage
import com.mejme.yemektarifi.ui.common.appContainer
import com.mejme.yemektarifi.ui.common.appViewModel

// =====================================================================
// TARİF DETAY EKRANI
// Görsel, etiketler, malzemeler (porsiyon ayarlı), başlıklara bölünmüş
// tik'li adımlar, teknik açıklamaları, video, kaynak ve WhatsApp paylaşımı
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    recipeId: String,
    onBack: () -> Unit,
    onAskAssistant: (String) -> Unit
) {
    val vm = appViewModel(key = "detay_$recipeId") {
        DetailViewModel(recipeId, it.recipeRepository, it.userDataRepository, it.buildShareText, it.context)
    }
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val container = appContainer()
    val settings by container.userDataRepository.settings.collectAsStateWithLifecycle(AppSettings())

    // Tarif açıkken ekran kararmasın (ayarlardan kapatılabilir)
    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }           // 0 = Malzemeler, 1 = Yapılışı
    var openTechnique by remember { mutableStateOf<String?>(null) }  // Açık teknik penceresi
    var timerMinutes by remember { mutableStateOf<Int?>(null) }      // Açık zamanlayıcı
    var shareMenu by remember { mutableStateOf(false) }
    var photoMenu by remember { mutableStateOf(false) }

    // Galeriden fotoğraf seçme
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setCustomPhoto(uri)
    }

    val recipe = s.recipe

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(recipe?.name ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
                },
                actions = {
                    IconButton(onClick = { vm.toggleFavorite() }) {
                        Icon(
                            if (s.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            "Favori",
                            tint = if (s.favorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(onClick = { shareMenu = true }) { Icon(Icons.Filled.Share, "Paylaş") }
                        DropdownMenu(expanded = shareMenu, onDismissRequest = { shareMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("🟢 WhatsApp'ta paylaş") },
                                onClick = {
                                    shareMenu = false
                                    vm.shareText()?.let { ShareUtils.shareToWhatsApp(context, it) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📤 Diğer uygulamalar") },
                                onClick = {
                                    shareMenu = false
                                    vm.shareText()?.let { ShareUtils.shareAnywhere(context, it) }
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (recipe != null) {
                ExtendedFloatingActionButton(
                    onClick = { onAskAssistant(recipe.id) },
                    text = { Text("Takıldım, sor") },
                    icon = { Text("💬") }
                )
            }
        }
    ) { padding ->
        if (recipe == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (s.loading) CircularProgressIndicator() else Text("Tarif bulunamadı")
            }
            return@Scaffold
        }
        val scale = s.servings.toDouble() / recipe.servings
        // Adımlardaki {{malzeme}} yerine yazılacak miktar (kişi sayısına göre ölçeklenir)
        val amountOf = AmountFormatter.resolver(recipe.ingredients, s.ingredients, scale)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            // ---------- Benim notum (en üstte, kapalıyken tek satır) ----------
            item(key = "benim_notum") {
                s.note?.let { MyNoteCard(initial = it, onSave = { t -> vm.saveNote(t) }) }
            }

            // ---------- Büyük görsel + fotoğraf değiştirme ----------
            item {
                Box {
                    WikiImage(
                        wiki = recipe.wiki,
                        emoji = recipe.emoji,
                        customPath = s.customPhoto,
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        contentDescription = recipe.name
                    )
                    Box(Modifier.align(Alignment.BottomEnd).padding(10.dp)) {
                        SmallFloatingActionButton(onClick = { photoMenu = true }) { Text("📷") }
                        DropdownMenu(expanded = photoMenu, onDismissRequest = { photoMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Kendi fotoğrafımı seç") },
                                onClick = {
                                    photoMenu = false
                                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                            if (s.customPhoto != null) {
                                DropdownMenuItem(
                                    text = { Text("Kendi fotoğrafımı kaldır") },
                                    onClick = { photoMenu = false; vm.clearCustomPhoto() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("İnternette fotoğraflarına bak") },
                                onClick = {
                                    photoMenu = false
                                    ShareUtils.openUrl(context, ShareUtils.imageSearchUrl(recipe.name + " yemeği"))
                                }
                            )
                        }
                    }
                }
            }

            // ---------- Başlık, etiketler, özet ----------
            item {
                Column(Modifier.padding(16.dp)) {
                    Text("${recipe.emoji} ${recipe.name}", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CuisineTag(s.cuisine)
                        DifficultyBadge(recipe.difficulty)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "🔪 Hazırlık ${recipe.prepMinutes} dk  •  🔥 Pişirme ${recipe.cookMinutes} dk  •  👥 ${recipe.servings} kişilik",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recipe.summary.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(recipe.summary, style = MaterialTheme.typography.bodyLarge)
                    }
                    Spacer(Modifier.height(12.dp))
                    // Video ve WhatsApp butonları
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { ShareUtils.openUrl(context, ShareUtils.youtubeUrl(recipe.video)) },
                            modifier = Modifier.weight(1f)
                        ) { Text("▶️ Videoyu izle") }
                        Button(
                            onClick = { vm.shareText()?.let { ShareUtils.shareToWhatsApp(context, it) } },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White)
                        ) { Text("WhatsApp'a gönder") }
                    }
                }
            }

            // ---------- Sekmeler ----------
            item {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("🛒 Malzemeler") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("👩‍🍳 Yapılışı (${s.doneSteps}/${s.totalSteps})") })
                }
            }

            if (tab == 0) {
                // ---------- MALZEMELER ----------
                item {
                    if (s.techniques.containsKey("olcu_rehberi")) {
                        TextButton(
                            onClick = { openTechnique = "olcu_rehberi" },
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                        ) { Text("📏 Ölçüler nasıl anlaşılır? (silme, tepeleme, su bardağı…)") }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Kaç kişilik?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { vm.changeServings(-1) }, modifier = Modifier.size(48.dp), contentPadding = PaddingValues(0.dp)) { Text("−") }
                        Text("  ${s.servings}  ", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = { vm.changeServings(1) }, modifier = Modifier.size(48.dp), contentPadding = PaddingValues(0.dp)) { Text("+") }
                    }
                }
                item {
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            recipe.ingredients.groupBy { it.group }.forEach { (group, items) ->
                                if (group != null) {
                                    Text(
                                        group,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    )
                                }
                                items.forEach { ing ->
                                    Row(Modifier.padding(vertical = 5.dp)) {
                                        Text("•  ", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            AmountFormatter.ingredientLine(ing, s.ingredients, scale),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (ing.optional) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    FilledTonalButton(
                        onClick = { tab = 1 },
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    ) { Text("Malzemeler hazır, yapılışa geç 👉") }
                }
            } else {
                // ---------- YAPILIŞI (tik'li adımlar) ----------
                item {
                    Column(Modifier.padding(16.dp)) {
                        val progress = if (s.totalSteps == 0) 0f else s.doneSteps.toFloat() / s.totalSteps
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (s.doneSteps == s.totalSteps && s.totalSteps > 0) "🎉 Hepsi tamam, afiyet olsun!"
                                else "${s.totalSteps} adımdan ${s.doneSteps} tanesi bitti",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (s.doneSteps > 0) TextButton(onClick = { vm.resetSteps() }) { Text("Sıfırla") }
                        }
                        Text(
                            "💡 Yeşil yazılara dokunursan o tekniğin nasıl yapıldığını görürsün. Kalın kırmızı yazılar o adımda kullanacağın miktardır.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (s.techniques.containsKey("olcu_rehberi")) {
                            TextButton(onClick = { openTechnique = "olcu_rehberi" }) { Text("📏 Ölçü rehberi") }
                        }
                    }
                }
                var number = 1
                recipe.sections.forEach { section ->
                    item(key = "baslik_${section.title}") {
                        Text(
                            section.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 2.dp)
                        )
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    }
                    section.steps.forEach { step ->
                        val n = number++
                        item(key = step.id) {
                            Box(Modifier.padding(horizontal = 8.dp)) {
                                StepRow(
                                    number = n,
                                    step = step,
                                    done = step.id in s.checked,
                                    onToggle = { vm.toggleStep(step.id, it) },
                                    onTechnique = { openTechnique = it },
                                    onTimer = { timerMinutes = it },
                                    ingredientText = amountOf
                                )
                            }
                        }
                    }
                }
            }

            // ---------- KAYNAK ----------
            item {
                Card(
                    Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("📚 Kaynak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(recipe.source.note, style = MaterialTheme.typography.bodyMedium)
                        recipe.source.links.forEach { link ->
                            TextButton(onClick = { ShareUtils.openUrl(context, link.url) }) { Text("🔗 ${link.name}") }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Şeflerin anlatımıyla karşılaştır:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        listOf("Refika", "Arda Türkmen", "Nefis Yemek Tarifleri", "Yemek.com").forEach { chef ->
                            TextButton(onClick = {
                                ShareUtils.openUrl(context, ShareUtils.youtubeSearch("${recipe.name} tarifi $chef"))
                            }) { Text("▶️ $chef — ${recipe.name}") }
                        }
                    }
                }
            }
        }
    }

    // ---------- Açılır pencereler ----------
    openTechnique?.let { id ->
        val t = s.techniques[id]
        if (t != null) {
            TechniqueSheet(t) { openTechnique = null }
        } else {
            openTechnique = null
        }
    }
    timerMinutes?.let { m -> TimerDialog(m) { timerMinutes = null } }
}
