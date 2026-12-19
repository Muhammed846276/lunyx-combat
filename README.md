# Lunyx Combat (Fabric 1.21.11)

Fabric client mod for MC 1.21.11. Üç modül: Auto Pearl (wind charge), Auto Mace, Auto Spear.

## Özellikler

### 1) Auto Pearl Catch
- Elinde ender pearl varken yukarı bakıp sağ tık atınca inci fırlar, mod hemen aynı hotbar'daki **wind charge** slotuna geçip onu da atar, sonra eski slota döner.
- Tetik açısı ayarlanabilir (varsayılan: 60° yukarı).
- Wind charge hotbar'da yoksa hiçbir şey yapmaz (normal inci atışı bozulmaz).

### 2) Auto Mace
- Hedefe vururken `maceMinFallBlocks` (varsayılan 3 blok) üzeri düşüşte otomatik **mace** slotuna geçer, vurur, eski slota döner.
- **Stun Slam**: hedef kalkan tutuyorsa (blocking) önce balta ile vurur (kalkanı düşürür), ayarlı gecikme sonrası mace ile vurur.
- **Delay (ms)**: 0–500 ms. Varsayılan 100 ms. 0 yapılabilir.
- Mace/balta hotbar'da aranır; yoksa modül o aksiyonu atlar.

### 3) Auto Spear (Lunge)
- Sol tık bastığında hotbar'daki spear'a geçer, saldırı spear ile çıkar, sonraki tick eski slota döner.
- Auto Mace düşüş vuruşu devredeyken (yeterli fall distance) çakışmamak için spear swap'ı o durumda devre dışı bırakır.

## Kurulum / Derleme

Gereksinimler: JDK 21, internet.

```bash
./gradlew build
```

Çıktı: `build/libs/lunyx-combat-1.0.0.jar` (sources jar ayrıca üretilir).

Not: Bu ortamda Gradle wrapper dosyaları (`gradlew`, `gradle/wrapper/*`) dahil edilmedi. Kendi makinede:
- ya mevcut bir Fabric 1.21.11 örnek projesinden `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties` kopyala
- ya da sistemde Gradle varsa `gradle wrapper` çalıştırıp sonra `./gradlew build` de.

## Kullanım

- Config ekranı: **Right Shift** (varsayılan). Menüden modülleri aç/kapat, açı/fall/delay ayarla.
- Keybind'ler (atanmamış, Controls'dan bağla): AutoPearl/AutoMace/AutoSpear toggle.
- Ayarlar: `.minecraft/config/lunyx-combat.json`.

## Notlar / Sınırlar

- "Anticheat'i aşar" garantisi yok. Modül mantığı tamamen client-side slot swap + zamanlama; agresif ayarlar (0 ms, her vuruşta swap) bazı sunucularda tespit edilebilir. Delay ve min fall ayarlarını sunucuya göre ayarla.
- Spear tespiti: item tag `SPEARS` (varsa) veya isim/translation içinde "spear" geçmesi. 1.21.11'de spear item id'leri sürüme göre değişebileceği için tag+isim fallback kullanıldı; gerekirse `InvUtil.findSpear` içindeki kontrolü hedef sürümün item id'sine göre daralt.
- Mace/balta/ender pearl/wind charge vanilla item id'leri ile aranır.

## Dosya yapısı

- `src/client/java/com/lunyx/combat/` client kodu
- `src/client/java/com/lunyx/combat/mixin/` mixin'ler
- `src/main/resources/fabric.mod.json`, `lunyx-combat.mixins.json`
