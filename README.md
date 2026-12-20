# Müşteri Radarı (Android APK)

Panel, uygulamanın içine gömülü (app/src/main/assets/index.html). Tek WebView ekranı.

## Telefondan, bilgisayarsız APK alma
1. github.com'da yeni bir depo (repository) aç.
2. Bu klasörün içindekileri (.github klasörü dahil) depoya yükle.
3. Depoda Actions sekmesi > "APK" > Run workflow (push'ta kendiliğinden de çalışır).
4. Bitince çalıştırmanın sayfasından "MusteriRadari-APK" dosyasını indir, zip'i aç, app-debug.apk'yı kur.
   (Bilinmeyen kaynaklardan kuruluma izin vermen gerekir.)

## Android Studio ile
Klasörü aç, Build > Build APK(s). Çıktı: app/build/outputs/apk/debug/app-debug.apk

## Gelen sekmesi (Google Uyarıları RSS)
1. google.com/alerts > uyarı yaz (örn. "tabela yaptırmak istiyorum Esenyurt") > "Seçenekleri göster" > Teslim yeri: **RSS feed** > Uyarı oluştur.
2. Uyarının yanındaki RSS simgesine dokun, açılan adresi kopyala (https://www.google.com/alerts/feeds/... ile başlar).
3. Uygulamada Gelen sekmesi > linki yapıştır > Ekle.
Uygulama kapalıyken ~15 dakikada bir kontrol edilir; yeni haber varsa bildirim gelir.
Telefonda pil tasarrufu uygulamayı kısıtlıyorsa: Ayarlar > Uygulamalar > Müşteri Radarı > Pil > Kısıtlama yok.
