# 🍲 Tarif Ekleme Rehberi

Tarifler `app/src/main/assets/recipes/` klasöründe durur:

| Dosya | Ne işe yarar |
|---|---|
| `cuisines.json` | Mutfaklar (🇹🇷 Türkiye, 🇮🇹 İtalya …) |
| `ingredients.json` | Malzeme havuzu ("Elimde Ne Var" araması buradan çalışır) |
| `techniques.json` | Teknik sözlüğü (küp doğrama, kavurma …) |
| `packs/*.json` | Tarif paketleri (her biri yaklaşık 20 tarif) |

## Yeni paket eklemek
1. `packs/` klasörüne yeni dosya koy: `tr_pack_02.json`, `tr_pack_03.json` …
2. Uygulama klasördeki tüm paketleri **otomatik** bulur, kod değişikliği gerekmez.
3. Kökteki `VERSION` dosyasındaki sayıyı 1 artır (örn. `1` → `2`). GitHub yeni APK'yı `yemek_tarifi_v2.apk` adıyla Releases sayfasına koyar.

## Tarif kalıbı (kısa)
```json
{
  "id": "tr_ornek_yemek",
  "name": "Örnek Yemek",
  "cuisine": "tr",
  "difficulty": "KOLAY",
  "servings": 4, "prepMinutes": 10, "cookMinutes": 30,
  "emoji": "🍲",
  "summary": "Tek cümlelik tanıtım",
  "tags": ["çorba"],
  "wiki": ["tr:Vikipedi sayfa adı", "en:Wikipedia title"],
  "video": { "youtubeId": null, "searchQuery": "örnek yemek tarifi" },
  "source": { "note": "Kaynak açıklaması", "links": [{ "name": "Site adı", "url": "https://..." }] },
  "ingredients": [ { "id": "sogan", "amount": 1, "unit": "adet", "note": "orta boy", "optional": false, "group": null } ],
  "sections": [
    { "title": "Hazırlık", "steps": [
      { "id": "s1", "text": "Soğanı [[kup_dograma|küçük küpler halinde doğra]].", "timerMinutes": null, "tip": null }
    ]}
  ]
}
```

- **Teknik bağlantısı:** `[[teknik_id|görünen yazı]]` → uygulamada yeşil ve tıklanabilir olur.
- **Adım içinde miktar:** `{{malzeme_id}}` → o adımda kullanılacak miktar kalın yazılır (örn. `Tencereye {{sivi_yag}} koy` → "Tencereye **2 yemek kaşığı (dolu) sıvı yağ** koy"). Kişi sayısı değişince miktar da değişir. Türkçe ek gerekiyorsa: `Soğanı ({{sogan}}) doğra`.
- **Aynı malzeme iki kez** geçiyorsa ikincisine `"key": "tereyagi_servis"` gibi ayrı bir ad ver ve adımda `{{tereyagi_servis}}` yaz.
- **Kaşık ölçüleri:** toz/salça için `silme ...` veya `tepeleme ...`, sıvılar için `yemek kaşığı (dolu)` yaz. Tereyağına not olarak "ceviz büyüklüğünde" gibi bir karşılık ekle.
- **Zorluk:** `COK_KOLAY`, `KOLAY`, `ORTA`, `ZOR`
- **Malzeme `id`'si** mutlaka `ingredients.json` içinde olmalı. Yeni malzeme gerekiyorsa önce oraya ekle.
- **`timerMinutes`** yazılırsa adımın yanında ⏱️ zamanlayıcı butonu çıkar.
- **`youtubeId`** doluysa doğrudan o video açılır; boşsa `searchQuery` ile YouTube araması açılır.

## Kontrol
Yüklemeden önce (Python varsa): `python3 tools/validate_recipes.py`
GitHub da her yüklemede bunu çalıştırır; hata varsa APK oluşmaz ve hatanın yeri yazılır.
