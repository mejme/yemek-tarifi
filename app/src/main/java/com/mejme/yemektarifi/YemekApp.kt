package com.mejme.yemektarifi

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.mejme.yemektarifi.di.AppContainer

/**
 * Uygulama sınıfı: uygulama açılınca ilk çalışan yer.
 * Bağımlılık kabını (AppContainer) bir kez oluşturur.
 */
class YemekApp : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /** Görsel yükleyici (Coil) bizim internet istemcimizi kullansın; geçiş animasyonu açık */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(container.okHttp)
            .crossfade(true)
            .build()
}
