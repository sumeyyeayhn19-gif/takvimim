# Takvimim: APK yapma notları

Bu dosya, `takvim.html` sayfasını Android uygulamasına (APK) çevirecek kişi ya da Claude içindir. Amaç: bildirim çubuğunda **sabit duran namaz vakti bildirimi** ve önemli günler için hatırlatmalar.

## 1. Elde ne var

- `takvim.html`: tek dosyalık, kendi içinde çalışan sayfa (HTML, CSS, JS). Bölümleri: Takvim, İmsakiye, Önemli günler.
- Sayfa internet ya da hesap olmadan çalışır. Veriyi `localStorage` içinde tutar (`takvimim.v1` etkinlikler, `takvimim.cfg` ayarlar, `takvimim.hijri`, `takvimim.sec`). `window.claude` yoksa bu yola düşer, yani APK içinde ek bir şey gerekmez.
- Tek dış bağımlılık: Google Fonts (Figtree, Outfit). APK içinde internet olmayabilir, bu yüzden iki yazı tipini dosya olarak pakete koyup `@font-face` ile bağla. Bağlanmazsa sistem yazı tipine düşer, çalışır ama görünüm değişir.
- Sayfa, yayınlandığı yerde otomatik eklenen bir iskelet bekliyor. APK'ya koyarken şu iskeleti kendin ekle:
  `<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">` ve bir `<style>`: `:root{color-scheme:light;padding-block:env(safe-area-inset-top,0px) env(safe-area-inset-bottom,0px)} body{margin:0;font:14px system-ui} img{max-width:100%} [hidden]{display:none!important}`. Sonra sayfanın kendi içeriği, sonra `</body></html>`.
  Önemli: `[hidden]{display:none!important}` kuralı olmazsa gizli pencereler (ayarlar, etkinlik formu) görünür kalır.

## 2. APK'ya çevirme (öneri: Capacitor)

1. `npm i @capacitor/core @capacitor/cli @capacitor/android`, sonra `npx cap init` ve `www/index.html` olarak `takvim.html`'i koy.
2. `npx cap add android`, `npx cap sync`, Android Studio'da aç, debug APK al. Kendi telefonuna kurmak için yeterli, mağaza şart değil.
3. Android 13 ve üstünde bildirim izni (`POST_NOTIFICATIONS`) çalışma anında istenir.

## 3. Asıl istenen: sabit (devam eden) vakit bildirimi

Bildirim çubuğunu aşağı çekince şunu görmek isteniyor: sıradaki vakit, saati ve kalan süre. Genişletince altı vaktin hepsi.

**Neden sayfadan olmaz:** Web sayfası kapalıyken çalışamaz. Bu bildirim yerel Android koduyla yapılmalı, küçük bir Capacitor eklentisi (Kotlin) yazılması gerekiyor.

Tasarım:

- **Foreground service** + `NotificationCompat.Builder` ile `setOngoing(true)`, düşük öncelikli kanal (sessiz, ses/titreşim yok), `VISIBILITY_PUBLIC` (kilit ekranında da görünsün). Android 14'te foreground service türü bildirilmeli (ör. `specialUse`, manifestte açıklamasıyla). Kişisel APK için mağaza kuralı sorun olmaz.
- **Kalan süre:** `setUsesChronometer(true)`, `setChronometerCountDown(true)` ve `setWhen(sıradakiVaktinMilisaniyesi)` kullanılırsa sistem geri sayımı kendi günceller, uygulamanın her dakika uyanması gerekmez.
- **Vakit değişince:** Her vakitte ve gece yarısında tam zamanlı alarm (`AlarmManager.setExactAndAllowWhileIdle`) kurup bildirimi yenile. İzinler: `SCHEDULE_EXACT_ALARM` ya da `USE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED` (telefon açılınca servisi yeniden başlatmak için), `FOREGROUND_SERVICE`.
- **Daraltılmış görünüm:** "Öğle 12:57 · 52 dk kala". **Genişletilmiş:** altı vakit alt alta, sıradaki vurgulu (`BigTextStyle` ya da `RemoteViews`).
- **Ramazan günleri:** "İftara 2 sa 10 dk" ve "Sahur bitimine ..." satırı ekle (sayfadaki `renderImHero` mantığı).
- **Dokununca:** Uygulama İmsakiye bölümünde açılsın (`takvimim.sec` = `imsak`).
- **Pil:** Bazı telefonlar servisi öldürür. İlk açılışta "pil optimizasyonundan muaf tut" ekranına yönlendir.

**Vakit hesabı yerel kodda da gerekir.** Servis JS çalıştıramaz, o yüzden sayfadaki `prayerTimes` fonksiyonunu (`takvim.html` içinde "Vakit hesabı" yorumunun altı) Kotlin'e aynen taşı. Yöntem:

- Güneşin konumu (Meeus yaklaşımı), UTC+3 sabit.
- Türkiye (Diyanet): imsak 18°, yatsı 17°, ikindi gölge 1 katı. Ekler (dakika): imsak 0, güneş -7, öğle +5, ikindi +4, akşam +7, yatsı 0. Sonuçlar en yakın dakikaya yuvarlanır.
- Mekke, Medine, Cidde (`'sa'` işaretli şehirler): Umm el-Kura. İmsak 18,5°, yatsı akşamdan 90 dk sonra, ek yok.
- Şehir listesi `CITIES` dizisinde (81 il + 3 Suudi şehri, enlem/boylam).

**Doğrulama değerleri** (taşıdıktan sonra bunlarla karşılaştır; ilk beşi Diyanet'in yayımladığı İstanbul vakitleridir, en fazla 1 dk fark beklenir):

| Tarih | İmsak | Güneş | Öğle | İkindi | Akşam | Yatsı |
|---|---|---|---|---|---|---|
| 2026-11-29 İstanbul | 06:30 | 08:00 | 12:57 | 15:22 | 17:44 | 19:09 |
| 2026-12-10 İstanbul | 06:39 | 08:11 | 13:02 | 15:22 | 17:43 | 19:09 |
| 2026-12-20 İstanbul | 06:46 | 08:18 | 13:07 | 15:25 | 17:45 | 19:12 |

(Diyanet'in yayımladığı: 29 Kasım 06:30 08:00 12:57 15:23 17:44 19:09.)

**Ayarların aktarımı:** Sayfa ayarları `localStorage['takvimim.cfg']` içinde JSON tutar (`city`, `lead`, `time`, `cats`, `fast`, `fastTypes`, `remind`). Eklenti bir `setConfig(json)` yöntemi alsın, SharedPreferences'a yazsın. Sayfa ayarı değiştirince çağırsın (`saveCfg` fonksiyonunun içine eklenebilir). Şehir değişince bildirim de yenilensin.

## 4. Önemli günler için hatırlatma bildirimleri

Ayarlarda zaten var: kaç gün önce (`lead`: 0, 1, 2, 7), saat (`time`), hangi türler (`cats`). Sayfadaki `reminderItems(from, to)` bu ayarlara göre gün listesi üretir.

- `@capacitor/local-notifications` ile önümüzdeki 60 gün için bildirimleri planla. Uygulama her açıldığında ve haftada bir yeniden planla.
- Gerçek "alarm" (telefon çalsın) isteniyorsa tam zamanlı alarm izni ve ayrı bir yüksek öncelikli kanal gerekir. Normal bildirim sadece bildirim gösterir.
- Hicri tarihlerin kaynağı: 2026 ve 2027 için Diyanet'ten alınmış sabit tablo (`HJ_FIX`), diğer yıllar hesapla bulunur ve `est: true` ile "tahmini" işaretlidir. Diyanet yeni yılın tarihlerini açıkladığında `HJ_FIX` dizisine eklenmeli.

## 5. Sonra eklenebilecekler

- **Canlı kıble pusulası:** Telefonun yön sensörüyle (`TYPE_ROTATION_VECTOR`) ok dönsün. Sayfada kıble açısı hazır (`qibla(lat, lon)`), sadece cihaz yönü eksik.
- **Ana ekran widget'ı:** Sıradaki vakit ve kalan süre.
- **Vakitte sessize alma:** Namaz vaktinde telefonu otomatik rahatsız etme moduna alma (izin gerekir).
- **Ezan sesi:** Vakit girince kısa bir ses, açılıp kapanabilir.
- **Oruç defteri ve zikirmatik:** Sayfa tarafında eklenebilir, APK gerektirmez.
