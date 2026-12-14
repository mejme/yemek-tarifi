package com.mejme.yemektarifi.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejme.yemektarifi.BuildConfig
import com.mejme.yemektarifi.domain.model.AppSettings
import com.mejme.yemektarifi.ui.common.ShareUtils
import com.mejme.yemektarifi.ui.common.appContainer
import kotlinx.coroutines.launch

// =====================================================================
// AYARLAR: yapay zeka anahtarı, yazı boyutu, ekran açık kalsın, temel malzemeler
// =====================================================================

@Composable
fun SettingsScreen() {
    val container = appContainer()
    val repo = container.userDataRepository
    val settings by repo.settings.collectAsStateWithLifecycle(AppSettings())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val recipeCount by produceState(0) { value = container.recipeRepository.recipes().size }

    // Anahtar ve model metin kutuları (Kaydet'e basınca yazılır)
    var key by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    LaunchedEffect(settings.apiKey, settings.model) {
        key = settings.apiKey
        model = settings.model
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Ayarlar ⚙️", style = MaterialTheme.typography.headlineSmall)

        // ---------- Yapay zeka ----------
        SectionCard("🤖 Yapay zeka asistanı") {
            Text(
                "Asistan Google Gemini ile çalışır. Ücretsiz anahtarı Google AI Studio'dan alıp buraya yapıştır. " +
                    "Anahtar sadece bu telefonda saklanır.",
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = { ShareUtils.openUrl(context, "https://aistudio.google.com/app/apikey") }) {
                Text("🔑 Anahtar almak için Google AI Studio'yu aç")
            }
            OutlinedTextField(
                value = key,
                onValueChange = { key = it; saved = false },
                label = { Text("Gemini API anahtarı") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Gizle" else "Göster") } },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it; saved = false },
                label = { Text("Model adı") },
                supportingText = { Text("Varsayılan: ${AppSettings.DEFAULT_MODEL}. Hata alırsan Google'ın güncel model adını yaz.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Button(onClick = {
                scope.launch {
                    repo.updateSettings { it.copy(apiKey = key.trim(), model = model.trim().ifEmpty { AppSettings.DEFAULT_MODEL }) }
                    saved = true
                }
            }) { Text(if (saved) "Kaydedildi ✅" else "Kaydet") }
        }

        // ---------- Görünüm ----------
        SectionCard("👀 Görünüm ve kullanım") {
            Text("Yazı boyutu: %${(settings.textScale * 100).toInt()}", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = settings.textScale,
                onValueChange = { v -> scope.launch { repo.updateSettings { it.copy(textScale = v) } } },
                valueRange = 0.85f..1.4f,
                steps = 10
            )
            SwitchRow(
                title = "Tarif açıkken ekran kararmasın",
                checked = settings.keepScreenOn,
                onChange = { v -> scope.launch { repo.updateSettings { it.copy(keepScreenOn = v) } } }
            )
            SwitchRow(
                title = "Tuz, su, karabiber, sıvı yağ evde var say (Elimde Ne Var ekranında)",
                checked = settings.basicsAtHome,
                onChange = { v -> scope.launch { repo.updateSettings { it.copy(basicsAtHome = v) } } }
            )
        }

        // ---------- Hakkında ----------
        SectionCard("ℹ️ Hakkında") {
            Text("Yemek Tarifi ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
            Text("$recipeCount tarif yüklü", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Görseller Vikipedi'den otomatik gelir. İstersen her tarife kendi fotoğrafını ekleyebilirsin (tarif sayfasındaki 📷 butonu).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
