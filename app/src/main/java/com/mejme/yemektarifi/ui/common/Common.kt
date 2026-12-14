package com.mejme.yemektarifi.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mejme.yemektarifi.YemekApp
import com.mejme.yemektarifi.di.AppContainer
import com.mejme.yemektarifi.domain.model.Cuisine
import com.mejme.yemektarifi.domain.model.Difficulty
import com.mejme.yemektarifi.domain.model.RecipeVideo
import com.mejme.yemektarifi.ui.theme.color
import java.io.File

// =====================================================================
// ORTAK ARAYÜZ PARÇALARI VE YARDIMCILAR
// =====================================================================

/** Compose içinden uygulama bağımlılık kabına erişim */
@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as YemekApp).container

/**
 * ViewModel oluşturma kısayolu: ViewModel'e ihtiyacı olan depoları kaptan verir.
 * Örn: val vm = appViewModel { HomeViewModel(it.recipeRepository, it.userDataRepository) }
 */
@Suppress("UNCHECKED_CAST")
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM
): VM {
    val container = appContainer()
    return viewModel(
        key = key,
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T = create(container) as T
        }
    )
}

/**
 * Yemek/teknik görseli.
 * Önce kullanıcının kendi fotoğrafı, yoksa Vikipedi görseli gösterilir.
 * Görsel gelene kadar (veya hiç bulunamazsa) renkli zemin üzerinde emoji görünür.
 */
@Composable
fun WikiImage(
    wiki: List<String>,
    emoji: String,
    modifier: Modifier = Modifier,
    customPath: String? = null,
    contentDescription: String? = null
) {
    val container = appContainer()
    val url by produceState<String?>(initialValue = null, wiki) {
        value = container.imageRepository.resolveWikiImage(wiki)
    }
    val model: Any? = customPath?.let { File(it) } ?: url
    Box(
        modifier.background(
            Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 56.sp)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

/** Zorluk rozeti: "Çok Kolay", "Kolay", "Orta", "Zor" */
@Composable
fun DifficultyBadge(difficulty: Difficulty, modifier: Modifier = Modifier) {
    val c = difficulty.color()
    Text(
        text = difficulty.label,
        color = c,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(c.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** Mutfak etiketi: "🇹🇷 Türkiye" */
@Composable
fun CuisineTag(cuisine: Cuisine?, modifier: Modifier = Modifier) {
    if (cuisine == null) return
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${cuisine.flag} ${cuisine.name}", style = MaterialTheme.typography.labelLarge)
    }
}

/** Paylaşım ve bağlantı açma işlemleri */
object ShareUtils {

    /** Tarifi doğrudan WhatsApp'a gönderir; WhatsApp yoksa genel paylaşım menüsünü açar */
    fun shareToWhatsApp(context: Context, text: String) {
        val base = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        // Normal WhatsApp ve WhatsApp Business sırayla denenir
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            try {
                context.startActivity(Intent(base).setPackage(pkg))
                return
            } catch (_: ActivityNotFoundException) {
            }
        }
        Toast.makeText(context, "WhatsApp bulunamadı, diğer uygulamalar açılıyor", Toast.LENGTH_SHORT).show()
        shareAnywhere(context, text)
    }

    /** Telefonun standart "Paylaş" menüsü */
    fun shareAnywhere(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, "Tarifi paylaş"))
    }

    fun openUrl(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Bağlantıyı açacak uygulama bulunamadı", Toast.LENGTH_SHORT).show()
        }
    }

    /** Video ID'si varsa o video, yoksa YouTube araması */
    fun youtubeUrl(video: RecipeVideo): String =
        video.youtubeId?.let { "https://www.youtube.com/watch?v=$it" }
            ?: ("https://www.youtube.com/results?search_query=" + Uri.encode(video.searchQuery))

    fun youtubeSearch(query: String) = "https://www.youtube.com/results?search_query=" + Uri.encode(query)

    /** Google Görseller'de arama (daha fazla fotoğraf görmek için) */
    fun imageSearchUrl(query: String) = "https://www.google.com/search?tbm=isch&q=" + Uri.encode(query)
}
