# Build dan pengujian 5.9.1

Gunakan Windows x64 dan PowerShell 7. Jalankan perintah dari akar repositori. Untuk menghindari konflik dengan data atau tanda tangan aplikasi yang sudah terpasang, gunakan akun Windows uji dan emulator Android bersih.

## Prasyarat

- .NET Desktop Runtime 8 x64, Roslyn bawaan PowerShell 7, dan kompiler .NET Framework di `%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe`.
- Android Studio dengan JBR di lokasi standar, Android SDK Platform 36, dan Build Tools 36.0.0. Tetapkan `ANDROID_HOME` jika SDK berada di luar `%USERPROFILE%\AppData\Local\Android\Sdk`.
- Node.js dengan modul `node:sqlite` untuk pemeriksaan data Android.

## Kompilasi dan pertukaran arsip

```powershell
pwsh -File ./Android591/build.ps1
pwsh -File ./Windows591/build.ps1
pwsh -File ./Windows591/test.ps1
```

Hasil kompilasi berada di `Android591/VictorDays-5.9.1-Imperial.apk` dan `Windows591/VictorDays-5.9.1-Setup.exe`. Skrip Android membuat kunci uji lokal di `Android591/.private`. Jaga kerahasiaan folder tersebut. APK dengan tanda tangan berbeda tidak bisa dipasang sebagai pembaruan atas instalasi sebelumnya.

Pengujian memakai kelas Android hasil kompilasi dan data sintetis untuk membuat arsip di Java, mengeditnya di Windows, dan membuka hasil ekspor kembali di Java. Jalankan dengan konfigurasi contoh.

## Pemeriksaan Android

```powershell
Push-Location Android591
node purge.cjs
node viewport.cjs
$env:Path="C:\Program Files\Android\Android Studio\jbr\bin;$env:Path"
javac -d test LibraryLayout.java test/LayoutTest.java
java -cp test id.victordays.paper.LayoutTest
Pop-Location
```

## Sinkronisasi opsional

1. Gunakan proyek Supabase baru khusus pengujian. Tinjau [setup.sql](setup.sql) sebelum menjalankannya sekali di proyek kosong. Periksa akses dengan dua akun terpisah dan buku fiktif.
2. Di salinan lokal [Cloud.java](../Android591/Cloud.java), ganti nilai konstanta `PROJECT` dan `PUBLIC` dengan referensi proyek serta publishable key. Di [Cloud.cs](../Windows591/Cloud.cs), isi konstanta `Url` dengan URL HTTPS proyek tanpa garis miring akhir dan `Api` dengan publishable key yang sama. Pertahankan pengecekan nilai contoh pada fungsi pengiriman.
3. Kompilasi ulang. Gunakan akun uji dan frasa enkripsi yang sama di kedua perangkat. Jangan simpan perubahan konfigurasi pribadi dalam commit publik.

Jangan masukkan kunci administratif ke aplikasi klien. Simpan kata sandi, frasa enkripsi, data catatan, dan kunci penandatanganan di luar repositori.

