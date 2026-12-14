package com.mejme.yemektarifi.domain.usecase

import com.mejme.yemektarifi.domain.model.Cuisine
import com.mejme.yemektarifi.domain.model.IngredientDef
import com.mejme.yemektarifi.domain.model.Recipe
import com.mejme.yemektarifi.domain.model.Technique
import com.mejme.yemektarifi.domain.text.AmountFormatter
import com.mejme.yemektarifi.domain.text.StepMarkup

// =====================================================================
// KULLANIM SENARYOLARI (iş kuralları)
// Ekranlardan bağımsız, saf mantık. Test etmesi ve değiştirmesi kolay.
// =====================================================================

/** "Elimdeki malzemelerle ne yapabilirim?" sonucu */
data class PantryMatch(
    val recipe: Recipe,
    val have: List<String>,      // Elinde olan malzemelerin adları
    val missing: List<String>,   // Eksik malzemelerin adları
    val ratio: Float             // Eşleşme oranı (0..1)
)

class MatchPantryUseCase {
    /**
     * Seçilen malzemelere göre tarifleri puanlar.
     * - İsteğe bağlı malzemeler hesaba katılmaz.
     * - basicsAtHome açıksa tuz, su, karabiber gibi temel malzemeler "evde var" sayılır.
     * - En az bir malzemesi eşleşen tarifler, en az eksikten en çoğa sıralanır.
     */
    operator fun invoke(
        recipes: List<Recipe>,
        defs: Map<String, IngredientDef>,
        selected: Set<String>,
        basicsAtHome: Boolean
    ): List<PantryMatch> {
        if (selected.isEmpty()) return emptyList()
        return recipes.mapNotNull { r ->
            val needed = r.ingredients
                .filter { !it.optional }
                .map { it.id }
                .distinct()
                .filter { id -> !(basicsAtHome && defs[id]?.basic == true) }
            if (needed.isEmpty()) return@mapNotNull null
            val have = needed.filter { it in selected }
            if (have.isEmpty()) return@mapNotNull null
            val missing = needed.filter { it !in selected }
            PantryMatch(
                recipe = r,
                have = have.map { defs[it]?.name ?: it },
                missing = missing.map { defs[it]?.name ?: it },
                ratio = have.size.toFloat() / needed.size
            )
        }.sortedWith(compareBy<PantryMatch> { it.missing.size }.thenByDescending { it.ratio })
    }
}

class BuildShareTextUseCase {
    /**
     * WhatsApp'ta düzgün görünen paylaşım metni üretir.
     * WhatsApp biçimlendirmesi: *kalın*, _italik_
     */
    operator fun invoke(recipe: Recipe, cuisine: Cuisine?, defs: Map<String, IngredientDef>, servings: Int): String {
        val scale = servings.toDouble() / recipe.servings
        return buildString {
            appendLine("*${recipe.emoji} ${recipe.name}*")
            val mutfak = cuisine?.let { "${it.flag} ${it.name} • " } ?: ""
            appendLine("$mutfak${recipe.difficulty.label} • $servings kişilik • ⏱️ ${recipe.totalMinutes} dk")
            appendLine()
            appendLine("*🛒 Malzemeler*")
            // Malzemeleri grubuna göre (Hamur için, Sos için ...) sırayla yaz
            recipe.ingredients.groupBy { it.group }.forEach { (group, items) ->
                if (group != null) appendLine("_${group}_")
                items.forEach { appendLine("• " + AmountFormatter.ingredientLine(it, defs, scale)) }
            }
            appendLine()
            appendLine("*👩‍🍳 Yapılışı*")
            val amountOf = AmountFormatter.resolver(recipe.ingredients, defs, scale)
            var n = 1
            recipe.sections.forEach { s ->
                appendLine("_${s.title}_")
                s.steps.forEach { appendLine("${n++}. ${StepMarkup.plain(it.text, amountOf)}") }
                appendLine()
            }
            append("Afiyet olsun! 😋")
        }
    }
}

class BuildAssistantPromptUseCase {

    /** Kullanıcının şu an bulunduğu adım = tiklenmemiş ilk adım */
    fun currentStep(recipe: Recipe, checked: Set<String>, defs: Map<String, IngredientDef>): Pair<Int, String>? {
        val amountOf = AmountFormatter.resolver(recipe.ingredients, defs, 1.0)
        recipe.allSteps.forEachIndexed { i, st ->
            if (st.id !in checked) return (i + 1) to StepMarkup.plain(st.text, amountOf)
        }
        return null
    }

    /**
     * Yapay zekaya gönderilen "sistem talimatı".
     * Kullanıcı bir tarifteyse: tarifin tamamı + hangi adımların bittiği + şu anki adım eklenir.
     * Böylece asistan "hangi yemekte, hangi adımda" olduğunu otomatik bilir.
     */
    operator fun invoke(
        recipe: Recipe?,
        defs: Map<String, IngredientDef>,
        techniques: Map<String, Technique>,
        checked: Set<String>
    ): String = buildString {
        appendLine("Sen sıcak kanlı, sabırlı ve uzman bir Türk mutfağı şefisin. Karşındaki kişi HİÇ yemek yapmayı bilmiyor.")
        appendLine("Her zaman Türkçe, kısa, net ve adım adım cevap ver. Teknik terim kullanırsan kısaca açıkla.")
        appendLine("Gerekirse güvenlik uyarısı yap (kızgın yağ, yanık, kesik, çiğ tavuk/et hijyeni).")
        appendLine("Cevabını en fazla 8 cümle ya da kısa maddeler halinde tut.")
        if (recipe == null) {
            appendLine("Kullanıcı şu an belirli bir tarifin içinde değil; genel mutfak sorularını cevapla.")
            return@buildString
        }
        appendLine()
        appendLine("=== KULLANICININ ŞU AN YAPTIĞI TARİF ===")
        appendLine("Yemek: ${recipe.name} (${recipe.difficulty.label}, ${recipe.servings} kişilik)")
        appendLine("Malzemeler:")
        recipe.ingredients.forEach { appendLine("- " + AmountFormatter.ingredientLine(it, defs, 1.0)) }
        appendLine("Adımlar ([x] = kullanıcı bitirdi, [ ] = henüz yapmadı):")
        val amountOf = AmountFormatter.resolver(recipe.ingredients, defs, 1.0)
        var n = 1
        recipe.sections.forEach { s ->
            appendLine("## ${s.title}")
            s.steps.forEach { st ->
                val mark = if (st.id in checked) "[x]" else "[ ]"
                appendLine("$mark $n. ${StepMarkup.plain(st.text, amountOf)}")
                n++
            }
        }
        appendLine()
        val cur = currentStep(recipe, checked, defs)
        if (cur != null) {
            appendLine("KULLANICI ŞU AN ${cur.first}. ADIMDA: ${cur.second}")
        } else {
            appendLine("Kullanıcı tüm adımları bitirmiş görünüyor (servis/sunum aşamasında).")
        }
        appendLine("Soruları bu yemek ve bu adım bağlamında cevapla. Malzeme yerine başka bir şey sorulursa")
        appendLine("bu tarifte sonucun nasıl değişeceğini ve miktarını da söyle.")
        if (techniques.isNotEmpty()) {
            appendLine("Uygulamada açıklaması olan teknikler: " + techniques.values.joinToString { it.name })
        }
    }
}
