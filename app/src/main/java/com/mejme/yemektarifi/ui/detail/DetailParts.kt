package com.mejme.yemektarifi.ui.detail

import android.media.RingtoneManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mejme.yemektarifi.domain.model.RecipeStep
import com.mejme.yemektarifi.domain.model.Technique
import com.mejme.yemektarifi.domain.text.StepMarkup
import com.mejme.yemektarifi.domain.text.StepSegment
import com.mejme.yemektarifi.ui.common.ShareUtils
import com.mejme.yemektarifi.ui.common.WikiImage
import kotlinx.coroutines.delay

// =====================================================================
// DETAY EKRANININ PARÇALARI: adım satırı, teknik penceresi, zamanlayıcı
// =====================================================================

/**
 * Tek bir adım: solda tik kutusu, sağda metin.
 * Metindeki teknik kelimeleri farklı renkte ve tıklanabilir.
 * Satırın herhangi bir yerine dokunmak da adımı tikler.
 */
@Composable
fun StepRow(
    number: Int,
    step: RecipeStep,
    done: Boolean,
    onToggle: (Boolean) -> Unit,
    onTechnique: (String) -> Unit,
    onTimer: (Int) -> Unit,
    ingredientText: (String) -> String
) {
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.SemiBold,
        textDecoration = TextDecoration.Underline
    )
    // Malzeme miktarları kalın ve ana renkte yazılır (örn. "2 yemek kaşığı (dolu) sıvı yağ")
    val amountStyle = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    // Metni parçalara ayırıp teknik bağlantılarını ve miktarları renklendir
    val annotated = buildAnnotatedString {
        StepMarkup.parse(step.text).forEach { seg ->
            when (seg) {
                is StepSegment.Plain -> append(seg.text)
                is StepSegment.TechniqueRef -> withLink(
                    LinkAnnotation.Clickable(
                        tag = seg.techniqueId,
                        styles = TextLinkStyles(style = linkStyle)
                    ) { onTechnique(seg.techniqueId) }
                ) { append(seg.label) }
                is StepSegment.IngredientRef -> withStyle(amountStyle) { append(ingredientText(seg.key)) }
            }
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle(!done) }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(checked = done, onCheckedChange = onToggle)
        Column(Modifier.weight(1f).padding(top = 10.dp, end = 4.dp).alpha(if (done) 0.5f else 1f)) {
            Text(
                "Adım $number",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                annotated,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                )
            )
            step.tip?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    "💡 $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            step.timerMinutes?.let { m ->
                AssistChip(onClick = { onTimer(m) }, label = { Text("⏱️ $m dk zamanlayıcı") })
            }
        }
    }
}

/** Teknik kelimesine dokununca alttan açılan açıklama penceresi (fotoğraf + anlatım + adımlar) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechniqueSheet(technique: Technique, onDismiss: () -> Unit) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            WikiImage(
                wiki = technique.wiki,
                emoji = technique.emoji,
                modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp)),
                contentDescription = technique.name
            )
            Spacer(Modifier.height(14.dp))
            Text("${technique.emoji} ${technique.name}", style = MaterialTheme.typography.headlineSmall)
            Text(technique.summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(10.dp))
            Text(technique.description, style = MaterialTheme.typography.bodyLarge)
            if (technique.steps.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Nasıl yapılır?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                technique.steps.forEachIndexed { i, s ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text("${i + 1}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                        Text(s, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            technique.tip?.let {
                Spacer(Modifier.height(12.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Text("💡 $it", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ShareUtils.openUrl(context, ShareUtils.imageSearchUrl(technique.name + " mutfak")) }) {
                    Text("📷 Fotoğraflar")
                }
                OutlinedButton(onClick = { ShareUtils.openUrl(context, ShareUtils.youtubeSearch(technique.name + " nasıl yapılır")) }) {
                    Text("▶️ Videolu anlatım")
                }
            }
        }
    }
}

/** Basit geri sayım: süre bitince bildirim sesi çalar */
@Composable
fun TimerDialog(minutes: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var remaining by remember { mutableIntStateOf(minutes * 60) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining--
        }
        if (remaining == 0) {
            runCatching {
                RingtoneManager.getRingtone(
                    context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                )?.play()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⏱️ Zamanlayıcı") },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "%02d:%02d".format(remaining / 60, remaining % 60),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (remaining == 0) Text("Süre doldu! 🔔", style = MaterialTheme.typography.titleMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
        dismissButton = {
            if (remaining > 0) {
                TextButton(onClick = { running = !running }) { Text(if (running) "Duraklat" else "Devam") }
            }
        }
    )
}

/**
 * "Benim notum:" kutusu. Kapalıyken tek satır yer kaplar; dokununca açılır ve yazılabilir.
 * Yazılanlar yazmayı bıraktıktan yarım saniye sonra otomatik kaydedilir.
 */
@Composable
fun MyNoteCard(initial: String, onSave: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf(initial) }
    var savedText by remember { mutableStateOf(initial) }

    // Otomatik kayıt: yazı değiştikten 500 ms sonra
    LaunchedEffect(text) {
        if (text != savedText) {
            delay(500)
            onSave(text)
            savedText = text
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        // Başlık satırı: dokununca açılır/kapanır
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📝 Benim notum:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (expanded) "" else text.ifBlank { "dokun ve not ekle" }.replace("\n", " "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = if (text.isBlank()) 0.6f else 1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 6.dp)
            )
            Text(if (expanded) "▲" else "▼", style = MaterialTheme.typography.bodyMedium)
        }
        if (expanded) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Örn: Tuzu biraz az koydum, daha iyi oldu.") },
                    minLines = 3
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (text == savedText) "Kaydedildi ✓" else "Kaydediliyor…",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onSave(text); savedText = text; expanded = false }) { Text("Kapat") }
                }
            }
        }
    }
}
