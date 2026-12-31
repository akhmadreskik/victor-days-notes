# Victor Days Notes

**Buku catatan digital untuk Windows dan Android** · Imperial 5.9.1

Tulis rumus dengan stylus di laptop, buka kembali susunan halaman yang sama di tablet, lalu baca catatan dari ponsel. Victor Days Notes menyimpan buku di perangkat. Untuk berpindah perangkat, pengguna dapat membawa arsip terenkripsi atau mengaktifkan sinkronisasi melalui Supabase.

![Editor Windows dengan tab Kimia XI dan Informatika X, pilihan tinta, dan pratinjau halaman](docs/editor.png)

*Editor Windows 5.9.1 dengan dua buku terbuka.*

## Tentang saya

Saya **Akhmad Reski Kurniawan, S.T.**, lulusan Teknik Kimia Institut Teknologi Sepuluh Nopember (ITS). Saya mengajar Kimia dan Informatika di tingkat SMA di Pasuruan. Pengalaman bekerja di bidang utilitas dan pengolahan air limbah, lalu beralih ke ruang kelas, membentuk kebiasaan saya dalam mengembangkan perangkat lunak. Saya mulai dari masalah yang saya alami sendiri, mencoba solusi dalam penggunaan sehari-hari, dan menguji kembali bagian yang belum bekerja dengan baik.

Victor Days Notes berawal dari cara saya menyiapkan materi pelajaran. Untuk menjelaskan reaksi kimia, saya sering menulis rumus, menggambar panah, lalu menyisipkan keterangan di atas atau di bawahnya. Posisi tiap goresan ikut menentukan maknanya. Saya ingin mempertahankan susunan itu saat berpindah perangkat.

Saya merancang alur penggunaan, menentukan prioritas fitur, dan menguji aplikasi dengan stylus. Saya menggunakan bantuan AI dalam penulisan kode, penelusuran masalah, dan penyusunan pengujian.

## Alur penggunaan

- **Siapkan materi.** Kelompokkan buku dalam folder per kelas. Di Android tersedia 20 pola kertas, termasuk grafik, laboratorium, dan reaksi.
- **Tulis dan revisi.** Atur warna dan ketebalan tinta. Gunakan penghapus, urungkan perubahan, atau pilih mode perapian goresan. Alat laso di Android memudahkan pemindahan bagian tulisan.
- **Lanjutkan di perangkat lain.** Ekspor buku sebagai arsip `.vdb` dan impor dengan frasa enkripsi yang sama. Sinkronisasi otomatis memerlukan konfigurasi layanan sendiri.

![Perpustakaan dengan buku terakhir, pilihan kertas, dan koleksi](docs/library.png)

*Perpustakaan Windows 5.9.1 dengan buku dan halaman contoh dari pengujian antarmuka.*

## Keputusan teknis

| Masalah yang saya temui | Cara aplikasi menanganinya |
| --- | --- |
| Pena terasa lambat ketika halaman mulai penuh | [Kanvas Windows](Windows591/Pad.cs) memisahkan kertas, goresan tersimpan, dan pratinjau pena. Goresan baru dapat ditambahkan tanpa selalu menggambar ulang halaman. |
| Tulisan sulit dibaca saat skala berubah | [Editor Android](Android591/Sheet.java) mempertahankan titik goresan dan menggambar bagian halaman pada resolusi lebih tinggi sebelum menampilkannya. |
| Sidebar tablet terlalu lebar di layar ponsel | [Pengaturan tata letak](Android591/LibraryLayout.java) menghitung ruang yang tersisa dan memilih panel samping atau panel yang menutupi konten sementara. |
| Buku perlu dibaca oleh dua aplikasi native | Implementasi arsip [C#](Windows591/Archive.cs) dan [Java](Android591/Archive.java) berbagi format data. Pengujian dua arah memeriksa tinta, tekanan pena, metadata, dan teks Unicode. |

## Menjalankan dan menguji

| Platform | Teknologi | Titik masuk |
| --- | --- | --- |
| Windows x64 | C#, WPF, .NET 8 | [Windows591](Windows591) |
| Android 11 ke atas | Java, Android Canvas, SQLite | [Android591](Android591) |
| Sinkronisasi opsional | Supabase Auth dan Storage | [Skema penyimpanan](docs/setup.sql) |

Ikuti [panduan build dan pengujian](docs/BUILD.md) untuk membuat installer Windows dan APK uji. Konfigurasi publik menonaktifkan akses cloud sampai pengguna memasukkan konfigurasi proyek sendiri.

Kedua aplikasi berhasil dikompilasi dari salinan ini. Uji pertukaran arsip dua arah, migrasi SQLite, 288 kombinasi tata letak sidebar, serta 45.408 sampel pemetaan area gambar lulus. Pengujian penyimpanan cloud memakai simulasi. Hasil ini belum mengukur latensi stylus pada perangkat fisik atau memverifikasi sinkronisasi melalui server aktif.

