# 💎 Açgözlü Madenciler (Android Tablet Parti Oyunu)

**4–7 kişilik** (9 yaş çocuklar ve yetişkinler için ideal), **General Mobile E-Tab 5 (Android 5.1 Lollipop)** uyumlu, **Google Play Servisleri gerektirmeyen** ve **Firebase Realtime Database** ile anlık senkronize olan sıra tabanlı / karar anlı parti oyunu!

---

## 🎮 Oyun Nasıl Oynanır?
* **5 Mağara Turu** boyunca hep birlikte elmas ararsınız (`100` – `1.000 💎`, 10'un katı paylaşım).
* Her adımda sırası gelen **Meşale Lideri 🔦** yeni kartı açar.
* **5 Tuzak Türü** (`🔥 Lav`, `🐍 Yılan`, `👻 Hayalet`, `💣 Bomba`, `🐉 Ejderha`):
  * Bir tuzak **1. kez** çıkarsa sadece uyarı verir.
  * **Aynı tuzak 2. kez** çıkarsa **MAĞARA ÇÖKER** ve içeride kalanlar çantalarındaki elmasları kaybeder!
* Her karttan sonra herkes gizlice **🔦 DEVAM ET** veya **⛺ KAMPA DÖN** seçer.
* **👑 Altın Sandık (`1.000` – `2.000 💎`):** Kampa **tek başına** dönen cesur madenci yerdeki tüm sandıkları kapar!
* Kampa erken dönenler beklerken **😱 😂 🔥 👏** emoji tezahürat butonlarıyla içeridekileri gaza getirir!
* Oyun sonunda herkes **Şampiyonlar Podyumu**nda yerini ve özel rozetini alır.

---

## 🚀 Adım 1: Ücretsiz Firebase Realtime Database Kurulumu (2 Dakika)

1. [console.firebase.google.com](https://console.firebase.google.com) adresine girin ve **"Proje Oluştur"** (ör. `acgozlu-madenciler`) deyin. *(Google Analytics'i kapatabilirsiniz, gerek yok.)*
2. Sol menüden **Build (Derle) → Realtime Database** bölümüne tıklayın.
3. **"Veritabanı Oluştur"** (Create Database) butonuna basın.
4. Konum olarak **Belgium (europe-west1)** seçin.
5. Güvenlik kurallarında **"Test modunda başlat"** (Start in test mode) seçip oluşturun.
6. Üstte çıkan veritabanı adresini kopyalayın. Şuna benzer olacaktır:
   ```
   https://acgozlu-madenciler-default-rtdb.europe-west1.firebasedatabase.app
   ```
7. Bu adresi projenin içindeki şu dosyaya yapıştırın (sonda `/` olmadan):
   `app/src/main/java/com/madenciler/oyun/FirebaseConfig.java` → `DEFAULT_FIREBASE_URL` satırı.

> **İpucu:** Adresi kodun içine yazmadan direkt APK derlerseniz de sorun değil — uygulamanın sağ üstündeki **"Ayarlar"** butonundan da girebilirsiniz! (Kodun içine yazarsanız 7 tablete tek tek girmek zorunda kalmazsınız.)

---

## 📦 Adım 2: GitHub Actions ile Kurulumsuz APK Üretme (3 Dakika)

Bilgisayarınıza Android Studio kurmanıza **hiç gerek yok!**

1. [github.com/new](https://github.com/new) adresinden yeni bir depo (Repository) oluşturun *(ör. `acgozlu-madenciler`, Public veya Private olabilir)*.
2. Bu klasördeki **tüm dosya ve klasörleri** (`.github` klasörü dahil!) GitHub deponuza yükleyin (`git push` veya GitHub web arayüzünden).
3. GitHub deponuzun üst menüsünden **Actions** sekmesine tıklayın.
4. **"Build APK (Acgozlu Madenciler)"** işleminin çalışıp **yeşil tik (✅)** olmasını bekleyin (~2-3 dakika).
5. Tamamlanan işlemin içine tıklayın, en altta **Artifacts** bölümünden **`acgozlu-madenciler-apk`** dosyasını indirin ve ZIP'ten çıkarın → `app-debug.apk` kullanıma hazır!

---

## 📱 Adım 3: General Mobile E-Tab 5'e Kurulum & Test İpuçları

1. E-Tab 5'te **Ayarlar → Güvenlik → Bilinmeyen Kaynaklar** seçeneğini açın.
2. **ÇOK ÖNEMLİ:** E-Tab 5'lerde **Ayarlar → Tarih ve Saat** kısmının güncel yılı ve saati gösterdiğinden emin olun *(tarih 2015'te kalırsa eski tabletler Firebase HTTPS bağlantısını reddeder)*.
3. `app-debug.apk` dosyasını tabletlere (USB, Bluetooth, WhatsApp Web veya Google Drive ile) aktarıp dokunarak kurun.
4. **Buluşmadan önce 2 cihazla test edin:** 1 adet E-Tab 5 ve kendi Android telefonunuza APK'yı kurup 2 kişiyle 1 tur oynayarak her şeyin akıcı çalıştığını doğrulayın!

---

## ✨ Google AI Studio ile Oyunu Özelleştirme

İleride yeni tuzaklar, farklı elmas miktarları, yeni mağara isimleri veya ekstra kurallar eklemek isterseniz, ilgili tek bir dosyayı (ör. `GameEngine.java` veya `MainActivity.java`) **Google AI Studio**'ya yapıştırıp şu kalıpla istekte bulunabilirsiniz:

> *"Bu Android 5.1 Lollipop (minSdk 21, Java 8, OkHttp 3.12, Google Play Servisleri yok) uyumlu Açgözlü Madenciler oyunumun `GameEngine.java` dosyasıdır. Tüm emojiler Unicode 6.0 (Android 5.1 uyumlu) kalacak şekilde şu değişikliği yap: [istediğiniz değişiklik]"*

Değişen dosyayı GitHub'a yüklediğiniz anda **2-3 dakika içinde yeni APK otomatik olarak derlenir!**
