#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Tarif paketlerini kontrol eden betik.
GitHub her derlemede bunu çalıştırır; hata varsa APK üretilmez ve hangi tarifte sorun olduğu yazılır.

Kendi bilgisayarında çalıştırmak için:  python3 tools/validate_recipes.py
"""
import json
import re
import sys
from pathlib import Path

# Tarif dosyalarının bulunduğu klasör
KOK = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "recipes"
ZORLUKLAR = {"COK_KOLAY", "KOLAY", "ORTA", "ZOR"}
TEKNIK_ISARETI = re.compile(r"\[\[([a-z0-9_]+)\|([^\]]+)\]\]")
MALZEME_ISARETI = re.compile(r"\{\{([a-z0-9_]+)\}\}")

hatalar = []
uyarilar = []


def oku(yol):
    """JSON dosyasını okur; bozuksa hatayı kaydeder."""
    try:
        return json.loads(yol.read_text(encoding="utf-8"))
    except Exception as e:  # JSON yazım hatası (virgül, tırnak vb.)
        hatalar.append(f"{yol.name}: JSON okunamadı -> {e}")
        return None


mutfaklar = {m["id"] for m in (oku(KOK / "cuisines.json") or {}).get("cuisines", [])}
malzemeler = {m["id"] for m in (oku(KOK / "ingredients.json") or {}).get("ingredients", [])}
teknikler = {t["id"] for t in (oku(KOK / "techniques.json") or {}).get("techniques", [])}

tum_tarif_idleri = set()
sayac = {z: 0 for z in ZORLUKLAR}

for paket in sorted((KOK / "packs").glob("*.json")):
    veri = oku(paket)
    if veri is None:
        continue
    for t in veri.get("recipes", []):
        ad = f"{paket.name} / {t.get('id', '?')}"
        # Zorunlu alanlar
        for alan in ["id", "name", "cuisine", "difficulty", "servings", "prepMinutes", "cookMinutes", "video", "ingredients", "sections"]:
            if alan not in t:
                hatalar.append(f"{ad}: '{alan}' alanı eksik")
        if t.get("id") in tum_tarif_idleri:
            hatalar.append(f"{ad}: aynı tarif kimliği (id) başka yerde de var")
        tum_tarif_idleri.add(t.get("id"))
        if t.get("cuisine") not in mutfaklar:
            hatalar.append(f"{ad}: bilinmeyen mutfak '{t.get('cuisine')}'")
        if t.get("difficulty") not in ZORLUKLAR:
            hatalar.append(f"{ad}: geçersiz zorluk '{t.get('difficulty')}'")
        else:
            sayac[t["difficulty"]] += 1
        if "searchQuery" not in t.get("video", {}):
            hatalar.append(f"{ad}: video.searchQuery eksik")
        # Malzemeler havuzda tanımlı mı? Adımlardaki {{anahtar}} için anahtarlar tekil mi?
        anahtarlar = set()
        for m in t.get("ingredients", []):
            if m.get("id") not in malzemeler:
                hatalar.append(f"{ad}: malzeme '{m.get('id')}' ingredients.json içinde yok")
            anahtar = m.get("key") or m.get("id")
            if anahtar in anahtarlar:
                hatalar.append(f"{ad}: malzeme anahtarı '{anahtar}' iki kez var; ikincisine farklı bir \"key\" ver")
            anahtarlar.add(anahtar)
        kullanilan = set()
        # Adımlar
        adim_idleri = set()
        if not t.get("sections"):
            hatalar.append(f"{ad}: hiç adım başlığı yok")
        for b in t.get("sections", []):
            if not b.get("steps"):
                hatalar.append(f"{ad}: '{b.get('title')}' başlığının altında adım yok")
            for a in b.get("steps", []):
                if a.get("id") in adim_idleri:
                    hatalar.append(f"{ad}: adım kimliği '{a.get('id')}' tekrar ediyor")
                adim_idleri.add(a.get("id"))
                for tek_id, _ in TEKNIK_ISARETI.findall(a.get("text", "")):
                    if tek_id not in teknikler:
                        hatalar.append(f"{ad}/{a.get('id')}: teknik '{tek_id}' techniques.json içinde yok")
                for k in MALZEME_ISARETI.findall(a.get("text", "")):
                    kullanilan.add(k)
                    if k not in anahtarlar:
                        hatalar.append(f"{ad}/{a.get('id')}: {{{{{k}}}}} malzeme listesinde yok")
                # Yarım kalmış işaret: [[ var ama kapanmamış
                if a.get("text", "").count("[[") != len(TEKNIK_ISARETI.findall(a.get("text", ""))):
                    hatalar.append(f"{ad}/{a.get('id')}: bozuk [[teknik|yazı]] işareti")

        # Uyarı: listede olup hiçbir adımda miktarı geçmeyen malzemeler (hata değil)
        eksik = [a for a in anahtarlar if a not in kullanilan]
        if eksik:
            uyarilar.append(f"{ad}: adımlarda miktarı yazılmayan malzemeler -> {', '.join(sorted(eksik))}")

for u in uyarilar:
    print("⚠️ ", u)
print(f"Toplam tarif: {len(tum_tarif_idleri)}  |  " + "  ".join(f"{z}: {s}" for z, s in sayac.items()))
if hatalar:
    print("\n❌ HATALAR:")
    for h in hatalar:
        print("  -", h)
    sys.exit(1)
print("✅ Tüm tarifler geçerli")
