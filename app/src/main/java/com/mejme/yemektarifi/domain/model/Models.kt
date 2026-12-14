package com.mejme.yemektarifi.domain.model

import kotlinx.serialization.Serializable

// =====================================================================
// ALAN (DOMAIN) MODELLERİ
// Uygulamanın her yerinde kullanılan veri tipleri. JSON tarif paketleri
// doğrudan bu sınıflara dönüştürülür (@Serializable bunu sağlar).
// =====================================================================

/** Zorluk seviyesi. JSON'da adıyla yazılır: "COK_KOLAY", "KOLAY", "ORTA", "ZOR" */
@Serializable
enum class Difficulty(val label: String, val order: Int) {
    COK_KOLAY("Çok Kolay", 0),
    KOLAY("Kolay", 1),
    ORTA("Orta", 2),
    ZOR("Zor", 3)
}

/** Bir mutfak (ülke). Örn: id = "tr", name = "Türkiye", flag = "🇹🇷" */
@Serializable
data class Cuisine(val id: String, val name: String, val flag: String)

@Serializable
data class CuisineCatalog(val cuisines: List<Cuisine>)

/** Malzeme havuzundaki bir malzeme tanımı (arama ve eşleştirme için) */
@Serializable
data class IngredientDef(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),   // Arama için eş anlamlılar (örn. "salça")
    val category: String = "Diğer",
    val basic: Boolean = false                  // Tuz, su gibi her evde olduğu varsayılan malzemeler
)

@Serializable
data class IngredientCatalog(val ingredients: List<IngredientDef>)

/** Mutfak tekniği (küp doğrama, kavurma ...). Tarif adımlarında renkli bağlantı olarak çıkar. */
@Serializable
data class Technique(
    val id: String,
    val name: String,
    val emoji: String = "🔪",
    val summary: String,
    val description: String,
    val steps: List<String> = emptyList(),
    val tip: String? = null,
    val wiki: List<String> = emptyList()        // Görsel için Vikipedi sayfa adları ("tr:Başlık", "en:Title")
)

@Serializable
data class TechniqueCatalog(val techniques: List<Technique>)

/** Tarifteki bir malzeme satırı. amount boşsa (null) sadece birim yazılır, örn. "bir tutam" */
@Serializable
data class RecipeIngredient(
    val id: String,
    val amount: Double? = null,
    val unit: String = "",
    val note: String? = null,
    val optional: Boolean = false,
    val group: String? = null,                  // Örn. "Hamur için", "Sos için"
    val key: String? = null                     // Aynı malzeme tarifte iki kez geçiyorsa ayırt etmek için (örn. "tereyagi_sos")
) {
    /** Adım metinlerinde {{...}} ile bu malzemeye verilen ad: key yoksa malzeme id'si */
    val ref: String get() = key ?: id
}

/**
 * Tek bir yapılış adımı.
 * Metin içinde [[teknik_id|görünen yazı]] şeklinde teknik bağlantısı olabilir.
 * {{malzeme}} yazılan yere o malzemenin miktarı yazılır (örn. {{sivi_yag}} -> "2 yemek kaşığı (dolu) sıvı yağ").
 * Miktar, seçilen kişi sayısına göre otomatik büyür/küçülür.
 */
@Serializable
data class RecipeStep(
    val id: String,
    val text: String,
    val timerMinutes: Int? = null,              // Varsa adımın yanında ⏱️ zamanlayıcı butonu çıkar
    val tip: String? = null
)

/** Adımları gruplayan başlık (Hazırlık, Pişirme, Servis ...) */
@Serializable
data class RecipeSection(val title: String, val steps: List<RecipeStep>)

@Serializable
data class SourceLink(val name: String, val url: String)

@Serializable
data class RecipeSource(
    val note: String = "Geleneksel Türk mutfağı tarifi. Ölçüler, yaygın kabul gören klasik oranlar " +
        "esas alınarak yeni başlayanlar için adım adım yeniden yazıldı.",
    val links: List<SourceLink> = emptyList()
)

@Serializable
data class RecipeVideo(
    val youtubeId: String? = null,              // Belirli bir video varsa ID'si (örn. "dQw4w9WgXcQ")
    val searchQuery: String                     // Yoksa YouTube'da bu arama açılır
)

/** Tarifin tamamı */
@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val cuisine: String,
    val difficulty: Difficulty,
    val servings: Int,
    val prepMinutes: Int,
    val cookMinutes: Int,
    val emoji: String = "🍽️",
    val summary: String = "",
    val tags: List<String> = emptyList(),
    val wiki: List<String> = emptyList(),
    val video: RecipeVideo,
    val source: RecipeSource = RecipeSource(),
    val ingredients: List<RecipeIngredient>,
    val sections: List<RecipeSection>
) {
    /** Toplam süre (dakika) */
    val totalMinutes: Int get() = prepMinutes + cookMinutes

    /** Tüm adımlar tek listede (sıra korunur) */
    val allSteps: List<RecipeStep> get() = sections.flatMap { it.steps }
}

/** Bir JSON paket dosyası (örn. tr_pack_01.json) */
@Serializable
data class RecipePack(val packId: String, val schemaVersion: Int = 1, val recipes: List<Recipe>)

/** Uygulama ayarları */
data class AppSettings(
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL,
    val textScale: Float = 1f,
    val keepScreenOn: Boolean = true,
    val basicsAtHome: Boolean = true
) {
    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
    }
}

/** Asistan sohbetindeki tek bir mesaj */
data class ChatMessage(val fromUser: Boolean, val text: String)
