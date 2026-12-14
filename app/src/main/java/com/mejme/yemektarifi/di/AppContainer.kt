package com.mejme.yemektarifi.di

import android.content.Context
import com.mejme.yemektarifi.data.ai.GeminiAssistantRepository
import com.mejme.yemektarifi.data.image.WikiImageRepository
import com.mejme.yemektarifi.data.json.AssetRecipeRepository
import com.mejme.yemektarifi.data.local.DataStoreUserDataRepository
import com.mejme.yemektarifi.domain.repository.AssistantRepository
import com.mejme.yemektarifi.domain.repository.ImageRepository
import com.mejme.yemektarifi.domain.repository.RecipeRepository
import com.mejme.yemektarifi.domain.repository.UserDataRepository
import com.mejme.yemektarifi.domain.usecase.BuildAssistantPromptUseCase
import com.mejme.yemektarifi.domain.usecase.BuildShareTextUseCase
import com.mejme.yemektarifi.domain.usecase.MatchPantryUseCase
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Bağımlılık kabı: uygulamadaki tüm depoları ve kullanım senaryolarını TEK yerde oluşturur.
 * Ekranlar ihtiyaç duyduklarını buradan alır. (Hilt gibi bir kütüphane yerine sade, elle yazılmış DI.)
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Tüm internet istekleri için ortak istemci (Vikipedi kimliksiz isteği reddettiği için User-Agent ekliyoruz) */
    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "YemekTarifiApp/1.0 (Android; kisisel kullanim)")
                    .build()
            )
        }
        .build()

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    // ---------- Depolar ----------
    val recipeRepository: RecipeRepository = AssetRecipeRepository(appContext, json)
    val userDataRepository: UserDataRepository = DataStoreUserDataRepository(appContext)
    val assistantRepository: AssistantRepository = GeminiAssistantRepository(okHttp, userDataRepository)
    val imageRepository: ImageRepository = WikiImageRepository(appContext, okHttp)

    // ---------- Kullanım senaryoları ----------
    val matchPantry = MatchPantryUseCase()
    val buildShareText = BuildShareTextUseCase()
    val buildAssistantPrompt = BuildAssistantPromptUseCase()

    val context: Context get() = appContext
}
