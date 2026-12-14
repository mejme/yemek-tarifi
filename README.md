# 🍲 Yemek Tarifi

Hiç yemek yapmayı bilmeyenler için adım adım **Türk mutfağı** tarifleri ve mutfak asistanı (Android).

## 📲 APK'yı indir
**[Releases sayfası](../../releases/latest)** → `yemek_tarifi_vX.apk` dosyasına dokun → indir → kur.
(Telefon "bilinmeyen kaynaklardan yükleme" izni isteyebilir; bu normal.)

## ✨ Özellikler
- ✅ Başlıklara bölünmüş, tik atılabilen adımlar ve ilerleme çubuğu
- 🔪 Renkli teknik kelimeleri: dokununca fotoğraflı anlatım açılır
- ⏱️ Süreli adımlarda zamanlayıcı
- 🛒 Porsiyona göre otomatik ölçeklenen malzeme listesi
- 🥕 "Elimde ne var?" — yazdıkça filtrelenen malzeme seçimi, eşleşen tarifler
- 🤖 Hangi yemekte ve hangi adımda olduğunu bilen yapay zeka asistanı (Gemini)
- 🟢 Tarifi malzemeleri ve adımlarıyla WhatsApp'ta paylaşma
- ▶️ YouTube videosu, 📚 kaynak bilgisi, ❤️ favoriler, 📷 kendi fotoğrafını ekleme

## 🏗️ Mimari
Kotlin + Jetpack Compose (Material 3), Clean Architecture (`domain` / `data` / `ui`) + MVVM.
Tarifler JSON paketlerinde: bkz. [docs/TARIF_EKLEME_REHBERI.md](docs/TARIF_EKLEME_REHBERI.md)

Her `main` yüklemesinde GitHub Actions APK'yı derleyip Releases'a koyar.
