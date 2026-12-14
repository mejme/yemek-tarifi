package com.mejme.yemektarifi.domain.text

import com.mejme.yemektarifi.domain.model.IngredientDef
import com.mejme.yemektarifi.domain.model.RecipeIngredient
import java.util.Locale
import kotlin.math.floor

// =====================================================================
// METİN YARDIMCILARI
// =====================================================================

/** Adım metnindeki parça: düz yazı ya da tıklanabilir teknik bağlantısı */
sealed interface StepSegment {
    data class Plain(val text: String) : StepSegment
    data class TechniqueRef(val techniqueId: String, val label: String) : StepSegment
}

object StepMarkup {
    // [[kup_dograma|küçük küpler halinde doğra]] biçimini yakalar
    private val regex = Regex("""\[\[([a-z0-9_]+)\|([^\]]+)]]""")

    /** Metni düz yazı ve teknik bağlantısı parçalarına ayırır */
    fun parse(text: String): List<StepSegment> {
        val result = mutableListOf<StepSegment>()
        var last = 0
        for (m in regex.findAll(text)) {
            if (m.range.first > last) result += StepSegment.Plain(text.substring(last, m.range.first))
            result += StepSegment.TechniqueRef(m.groupValues[1], m.groupValues[2])
            last = m.range.last + 1
        }
        if (last < text.length) result += StepSegment.Plain(text.substring(last))
        return result
    }

    /** İşaretleri temizleyip sadece okunacak yazıyı döndürür (paylaşım ve yapay zeka için) */
    fun plain(text: String): String = regex.replace(text) { it.groupValues[2] }
}

object TextNormalizer {
    private val tr = Locale("tr", "TR")

    /** Türkçe karakterleri sadeleştirir: "Domates" ve "dömates" -> "domates" gibi aramada eşleşsin */
    fun normalize(s: String): String = s.lowercase(tr)
        .replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i')
        .replace('ö', 'o').replace('ş', 's').replace('ü', 'u')
        .replace('â', 'a').replace('î', 'i').replace('û', 'u')
        .trim()
}

object AmountFormatter {
    /**
     * Miktarı porsiyon oranıyla çarpar ve okunaklı yazar.
     * Örn. 0.5 -> "½", 1.5 -> "1½", null -> sadece birim ("bir tutam")
     */
    fun format(amount: Double?, unit: String, scale: Double): String {
        if (amount == null) return unit
        val v = amount * scale
        val whole = floor(v).toInt()
        val frac = v - whole
        val fracStr = when {
            frac < 0.08 -> ""
            frac < 0.29 -> "¼"
            frac < 0.42 -> "⅓"
            frac < 0.58 -> "½"
            frac < 0.71 -> "⅔"
            frac < 0.92 -> "¾"
            else -> return "${whole + 1} $unit".trim()
        }
        val num = when {
            whole == 0 && fracStr.isEmpty() -> "çok az"
            whole == 0 -> fracStr
            else -> "$whole$fracStr"
        }
        return "$num $unit".trim()
    }

    /** Bir malzeme satırını tam cümle olarak yazar: "1 su bardağı kırmızı mercimek (yıkanmış)" */
    fun ingredientLine(item: RecipeIngredient, defs: Map<String, IngredientDef>, scale: Double): String {
        val name = defs[item.id]?.name?.lowercase(Locale("tr", "TR")) ?: item.id
        val amount = format(item.amount, item.unit, scale)
        val base = if (amount.isBlank()) name else "$amount $name"
        val note = item.note?.let { " ($it)" } ?: ""
        val opt = if (item.optional) " — isteğe bağlı" else ""
        return base + note + opt
    }
}
