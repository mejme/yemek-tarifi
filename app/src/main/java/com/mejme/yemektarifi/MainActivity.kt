package com.mejme.yemektarifi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejme.yemektarifi.domain.model.AppSettings
import com.mejme.yemektarifi.ui.navigation.YemekNavHost
import com.mejme.yemektarifi.ui.theme.YemekTheme

/**
 * Uygulamanın tek ekranı (Activity). Tüm sayfalar Compose ile bunun içinde çizilir.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()   // Uygulama tüm ekranı kullansın (durum çubuğu altına kadar)
        val container = (application as YemekApp).container

        setContent {
            val settings by container.userDataRepository.settings.collectAsStateWithLifecycle(AppSettings())
            YemekTheme {
                // Ayarlardaki "yazı boyutu" tüm uygulamaya uygulanır
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * settings.textScale)) {
                    YemekNavHost()
                }
            }
        }
    }
}
