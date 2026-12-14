package com.mejme.yemektarifi

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mejme.yemektarifi.domain.text.AmountFormatter
import com.mejme.yemektarifi.domain.text.StepMarkup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * GitHub'da gerçek bir Android emülatöründe çalışan otomatik testler.
 * Bir test başarısız olursa yeni APK yayınlanmaz.
 */
@RunWith(AndroidJUnit4::class)
class UygulamaTestleri {

    @get:Rule
    val kural = createAndroidComposeRule<MainActivity>()

    /** Tüm tariflerin tüm adımları Android'in düzenli ifade motorunda hatasız işlenebilmeli */
    @Test
    fun tumAdimlarHatasizIslenir() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as YemekApp
        val c = app.container
        val tarifler = c.recipeRepository.recipes()
        val tanimlar = c.recipeRepository.ingredients()
        assertTrue("Hiç tarif yüklenmedi", tarifler.isNotEmpty())
        tarifler.forEach { r ->
            val miktar = AmountFormatter.resolver(r.ingredients, tanimlar, 1.0)
            r.allSteps.forEach { st ->
                StepMarkup.parse(st.text)                    // ekranda gösterim
                val duz = StepMarkup.plain(st.text, miktar)  // paylaşım ve asistan metni
                assertFalse("${r.id}/${st.id}: işaret kaldı -> $duz", duz.contains("{{") || duz.contains("[["))
            }
            // WhatsApp paylaşım metni de üretilebilmeli
            c.buildShareText(r, null, tanimlar, r.servings)
        }
    }

    /** Bir tarifi açıp "Yapılışı" sekmesine basınca uygulama kapanmamalı ve adımlar görünmeli */
    @Test
    fun yapilisSekmesiAcilir() {
        // Tarif listesi yüklenene kadar bekle ve "Cacık" kartını aç
        kural.waitUntil(15_000) { kural.onAllNodesWithText("Cacık", substring = true).fetchSemanticsNodes().isNotEmpty() }
        kural.onAllNodesWithText("Cacık", substring = true).onFirst().performClick()
        // Ana sayfa ekrandan tamamen kalkana kadar bekle (geçiş animasyonu)
        kural.waitUntil(10_000) {
            kural.onAllNodesWithText("Bugün ne pişiriyoruz", substring = true).fetchSemanticsNodes().isEmpty()
        }

        // Detay ekranında "Yapılışı" sekmesine kadar kaydır (küçük ekranlarda aşağıda kalır) ve dokun
        kural.waitUntil(10_000) { kural.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty() }
        kural.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Yapılışı", substring = true))
        kural.onAllNodesWithText("Yapılışı", substring = true).onFirst().performClick()
        kural.waitForIdle()

        // Adımlara kaydır: uygulama kapanırsa veya adımlar çizilemezse test burada başarısız olur
        kural.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Adım 1"))
        kural.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Adım 8"))

        // Listenin sonuna (Kaynak kartı) kadar kaydırarak tüm adımların çizilmesini sağla
        kural.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Kaynak", substring = true))
        kural.waitForIdle()
    }
}
