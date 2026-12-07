# Skrip Video Demo Tugas Akhir — Sistem CAT SD & AI Proctoring

> **Target Durasi:** Minimal 7 menit  
> **Format Produksi:**  
> 1. Rekam layar (*screen recording*) aplikasi Android & Panel Web dari awal sampai akhir sesuai kolom **Arahan Rekaman Layar**.  
> 2. Masing-masing dari **4 anggota** merekam suara/video penjelasan sesuai pembagian segmen pada skrip ini, lalu digabungkan dengan rekaman layar aplikasi.

---

## Checklist Persyaratan Tugas

| No | Syarat Wajib | Posisi di Skrip |
|---|---|---|
| 1 | Memberi Salam | Segmen 1 |
| 2 | Memperkenalkan Semua Kelompoknya (4 Anggota) | Segmen 1 |
| 3 | Menyebutkan Nama Judul Sistemnya | Segmen 1 |
| 4 | Menjelaskan Sistem Secara Detail dari Tampilan Awal Sampai Akhir | Segmen 2 – Segmen 6 |
| 5 | Mendemokan Semua Hak Akses Setiap Aktor (`Siswa`, `Guru/Pengawas`, `Administrator`) | Segmen 2 – Segmen 6 |
| 6 | Memberikan Kesimpulan Akhir | Segmen 7 |
| 7 | Memberi Salam Penutup | Segmen 7 |

---

## Pembagian Peran 4 Anggota

- **Anggota 1 (Moderator / Pembuka & Penutup):** **Mohamad Yusuf** (`2313020037`)
- **Anggota 2 (Demo Aktor Siswa & AI Proctoring Android):** **Muhammad Zam Zam Mubarok** (`2313020052`)
- **Anggota 3 (Demo Aktor Guru/Pengawas — Bank Soal & Monitoring AI):** **Yehosyua Stefanus Putra Bagaskara** (`2313020053`)
- **Anggota 4 (Demo Aktor Administrator — Rekap Nilai & Manajemen Akun):** **Putri Cantika Salsabilla** (`2313020055`)

> **Catatan Persiapan Sebelum Rekam Layar:**
> - Jalankan server backend Laravel (`php artisan serve` di `http://localhost:8000`).
> - Siapkan emulator/HP Android dengan aplikasi **CAT SD** terpasang dan terhubung ke backend.
> - Siapkan 3 akun uji: **1 akun Siswa** (mis. kelas 5), **1 akun Guru/Pengawas**, dan **1 akun Administrator**.

---

## Segmen 1 — Pembukaan, Perkenalan Kelompok & Judul Sistem
**Pembicara:** **Mohamad Yusuf** (`2313020037`)

### Arahan Rekaman Layar
- Tampilkan layar judul sederhana atau langsung halaman awal aplikasi Android (`LoginScreen`) berdampingan dengan halaman login Web (`http://localhost:8000/admin/login`).

### Naskah Narasi (Mohamad Yusuf)
> "Assalamu’alaikum warahmatullahi wabarakatuh. Selamat pagi/siang/sore kepada Bapak/Ibu dosen penguji serta teman-teman sekalian.  
>
> Pada kesempatan kali ini, kami akan mempresentasikan sekaligus mendemokan hasil Tugas Akhir kami. Sebelum masuk ke demo sistem, izinkan saya memperkenalkan seluruh anggota kelompok kami terlebih dahulu:  
> 1. Saya sendiri, **Mohamad Yusuf**, dengan NPM **2313020037**, sebagai pembuka, penutup, dan pemapar arsitektur sistem.  
> 2. **Muhammad Zam Zam Mubarok**, dengan NPM **2313020052**, yang akan mendemokan aplikasi ujian sisi Siswa dan fitur AI Proctoring.  
> 3. **Yehosyua Stefanus Putra Bagaskara**, dengan NPM **2313020053**, yang akan mendemokan hak akses Guru/Pengawas pada Panel Web.  
> 4. **Putri Cantika Salsabilla**, dengan NPM **2313020055**, yang akan mendemokan hak akses Administrator, pengolahan nilai, dan manajemen akun.  
>
> Judul sistem yang kami bangun adalah: **'Sistem Ujian Berbasis Komputer untuk Sekolah Dasar (CAT SD) Terintegrasi AI Proctoring Real-Time'**.  
>
> Secara arsitektur, sistem ini terdiri dari dua bagian utama: aplikasi mobile Android berbasis Kotlin dan Jetpack Compose untuk **Siswa**, serta panel manajemen web berbasis Laravel untuk **Guru/Pengawas** dan **Administrator**, yang saling terhubung melalui REST API dan autentikasi JWT."

---

## Segmen 2 — Demo Aktor 1: Siswa — Login, Beranda & Ujian + AI Proctoring
**Pembicara:** **Muhammad Zam Zam Mubarok** (`2313020052`)

### Arahan Rekaman Layar
1. Buka aplikasi Android **CAT SD** di `LoginScreen`.
2. Masukkan username/NISN dan password akun **Siswa**, lalu klik **Masuk**.
3. Di `HomeScreen`, tunjukkan daftar mata pelajaran sesuai kelas siswa (mis. Kelas 5 SD), jumlah soal, dan durasi ujian.
4. Klik salah satu ujian untuk masuk ke `ExamScreen`.
5. Kerjakan 2–3 soal (tunjukkan timer berjalan, navigasi nomor soal, dan tombol Ragu-ragu).
6. Simulasikan pelanggaran AI Proctoring:
   - Tolehkan wajah atau tutup kamera sebentar agar muncul peringatan deteksi wajah (`LOOKING_AWAY` / `NO_FACE`).
   - Pindah aplikasi/tekan tombol Home lalu kembali lagi agar tercatat pelanggaran `SWITCH_TAB`.
7. Klik **Selesai / Kumpulkan Ujian**.

### Naskah Narasi (Muhammad Zam Zam Mubarok)
> "Baik, terima kasih. Sekarang kita masuk ke demo hak akses aktor pertama, yaitu **Siswa SD**, melalui aplikasi Android.  
>
> Di tampilan awal atau halaman **Login**, siswa masuk menggunakan username atau NISN beserta password yang telah didaftarkan oleh admin atau guru. Setelah berhasil login, sistem akan menerbitkan token JWT dan mengarahkan siswa ke halaman **Beranda (HomeScreen)**.  
>
> Di halaman Beranda, siswa hanya dapat melihat daftar mata pelajaran ujian yang sesuai dengan tingkat kelasnya masing-masing—mulai dari kelas 1 sampai kelas 6 SD—lengkap dengan informasi durasi pengerjaan dan jumlah soal.  
>
> Sekarang kita pilih salah satu ujian untuk masuk ke halaman pengerjaan soal (**ExamScreen**). Di sini tersedia hitung mundur waktu ujian, navigasi nomor soal, serta penanda ragu-ragu.  
>
> Yang menjadi keunggulan utama sistem ini adalah **AI Proctoring Real-Time** yang berjalan selama ujian berlangsung. Kamera depan menggunakan **Google ML Kit Face Tracking** untuk memantau apakah wajah siswa terlihat tunggal dan menghadap ke layar. Ketika siswa menoleh terlalu jauh atau wajah tidak terdeteksi, sistem langsung menampilkan peringatan dan mengirim log pelanggaran ke server.  
>
> Begitu juga jika siswa mencoba keluar dari aplikasi atau berpindah tab, sensor aplikasi akan langsung mencatat pelanggaran pindah aplikasi (`SWITCH_TAB`). Sekarang kita selesaikan ujiannya."

---

## Segmen 3 — Demo Aktor 1: Siswa — Hasil, Pembahasan, Riwayat, Profil & Batasan Akses Web
**Pembicara:** **Muhammad Zam Zam Mubarok** (`2313020052`)

### Arahan Rekaman Layar
1. Tunjukkan `ResultScreen` (skor akhir, jumlah benar/salah).
2. Klik **Lihat Pembahasan** untuk masuk ke `ReviewScreen`, gulir 1–2 soal (menunjukkan jawaban siswa vs kunci jawaban).
3. Buka `HistoryScreen` untuk menunjukkan riwayat ujian yang baru dikerjakan.
4. Buka `ProfileScreen`, tunjukkan profil siswa dan fitur **Pindah Kelas** yang meminta **Kode Verifikasi**.
5. **Demo Batasan Hak Akses Siswa:** Buka browser ke `http://localhost:8000/admin/login`, coba login menggunakan akun **Siswa** yang sama, dan tunjukkan pesan error: *"Akses ditolak! Akun ... adalah akun Siswa."*

### Naskah Narasi (Muhammad Zam Zam Mubarok)
> "Setelah ujian dikumpulkan, siswa langsung melihat halaman **Hasil Ujian (ResultScreen)** yang menampilkan skor akhir serta rincian jawaban benar dan salah.  
>
> Siswa juga dapat membuka halaman **Pembahasan (ReviewScreen)** untuk mengevaluasi soal mana saja yang sudah benar dan salah beserta kunci jawabannya, serta melihat seluruh rekaman nilai sebelumnya pada menu **Riwayat (HistoryScreen)**.  
>
> Pada menu **Profil (ProfileScreen)**, siswa dapat melihat data diri, mengganti avatar, dan melakukan pindah kelas. Namun, pindah kelas tidak bisa dilakukan sembarangan karena dilindungi oleh **Kode Verifikasi Ganti Kelas** yang hanya diketahui oleh Guru atau Admin.  
>
> Terakhir, untuk membuktikan pembatasan hak akses aktor Siswa, kita coba login ke **Panel Web Admin** menggunakan akun Siswa ini. Terlihat sistem langsung **menolak akses** dengan peringatan bahwa akun Siswa tidak diizinkan masuk ke panel web. Selanjutnya, panel web akan dijelaskan oleh rekan saya."

---

## Segmen 4 — Demo Aktor 2: Guru / Pengawas — Login, Bank Soal & Ujian
**Pembicara:** **Yehosyua Stefanus Putra Bagaskara** (`2313020053`)

### Arahan Rekaman Layar
1. Di halaman `http://localhost:8000/admin/login`, login menggunakan akun dengan role **Guru / Pengawas** (`teacher`).
2. Tunjukkan header kanan atas menampilkan badge **Guru/Pengawas**.
3. Pada tab **Bank Soal & Ujian** (`?tab=exams`), filter kelas (mis. Kelas 1–6), tunjukkan daftar mata pelajaran, lalu buka/tambah/edit satu contoh soal pilihan ganda (beserta pilihan A–D dan kunci jawaban).

### Naskah Narasi (Yehosyua Stefanus Putra Bagaskara)
> "Terima kasih. Sekarang kita masuk ke demo hak akses aktor kedua, yaitu **Guru / Pengawas**, pada Panel Web di alamat `/admin/login`.  
>
> Setelah berhasil masuk, di pojok kanan atas terlihat status akun yang sedang aktif adalah **Guru/Pengawas**. Guru memiliki akses untuk mengelola materi ujian dan melakukan pengawasan.  
>
> Pada tab pertama, **Bank Soal & Ujian**, guru dapat memilih jenjang kelas dari Kelas 1 hingga Kelas 6 SD, membuat atau mengubah jadwal dan durasi mata pelajaran ujian, serta mengelola butir soal pilihan ganda lengkap dengan opsi jawaban dan kunci jawabannya. Setiap perubahan di sini akan langsung tersinkronisasi ke aplikasi Android siswa saat siswa membuka halaman ujian."

---

## Segmen 5 — Demo Aktor 2: Guru / Pengawas — Monitoring AI Proctoring Live
**Pembicara:** **Yehosyua Stefanus Putra Bagaskara** (`2313020053`)

### Arahan Rekaman Layar
1. Klik tab **Monitoring AI Proctoring** (`?tab=monitoring`).
2. Tunjukkan 3 kartu statistik: **Total Pelanggaran**, **Pindah Tab/App**, dan **Deteksi Wajah**.
3. Tunjukkan tombol **Auto-Refresh: Aktif (10s)**, kolom pencarian nama siswa, dan dropdown **Filter Tipe Pelanggaran** (`SWITCH_TAB`, `NO_FACE`, `MULTIPLE_FACES`, `LOOKING_AWAY`, `RAPID_ANSWERING`).
4. Tunjukkan baris log pelanggaran milik siswa yang tadi baru saja didemokan di Android.

### Naskah Narasi (Yehosyua Stefanus Putra Bagaskara)
> "Berikutnya adalah tab **Monitoring AI Proctoring**. Halaman ini menampilkan telemetri pengawasan secara real-time dengan fitur **Auto-Refresh setiap 10 detik**.  
>
> Di bagian atas terdapat ringkasan total pelanggaran, jumlah pindah tab/aplikasi, serta pelanggaran deteksi wajah. Di tabel bawahnya, kita dapat melihat log pelanggaran yang tadi baru saja tercatat dari perangkat Android siswa—lengkap dengan nama siswa, kelas, tipe pelanggaran, keterangan deteksi, nomor soal saat kejadian, dan waktu kejadian. Guru atau pengawas juga dapat mencari nama siswa tertentu maupun memfilter berdasarkan tipe pelanggaran."

---

## Segmen 6 — Demo Aktor 3: Administrator — Rekap Nilai, Manajemen Akun & Pengaturan Kode
**Pembicara:** **Putri Cantika Salsabilla** (`2313020055`)

### Arahan Rekaman Layar
1. Klik tab **Pengolahan Nilai & Rekap** (`?tab=recap`), tunjukkan rekap nilai per kelas (6 Kelas SD), klik/tunjukkan tombol **Cetak Laporan** (pratinjau cetak A4 landscape), dan tunjukkan tombol hapus riwayat ujian siswa (untuk mengizinkan ujian ulang).
2. Logout dari akun Guru, lalu login kembali sebagai **Administrator** (`admin`) untuk menunjukkan badge **⭐ Administrator** di header.
3. Klik tab **Manajemen Akun & Password** (`?tab=users`).
4. Tunjukkan daftar akun (Administrator, Guru/Pengawas, dan Siswa) beserta fitur tambah/edit akun dan pengaturan role.
5. Gulir ke bagian **Kode Verifikasi Penggantian Kelas**, tunjukkan cara melihat/mengubah kode verifikasi tersebut, lalu klik **Keluar (Logout)**.

### Naskah Narasi (Putri Cantika Salsabilla)
> "Baik, saya lanjutkan ke tab **Pengolahan Nilai & Rekap** serta demo hak akses aktor ketiga, yaitu **Administrator**.  
>
> Di tab Pengolahan Nilai & Rekap, seluruh hasil ujian siswa dikelompokkan rapi untuk 6 kelas SD. Tersedia fitur cetak laporan berformat A4 landscape yang siap digunakan sebagai arsip sekolah, serta tombol hapus riwayat ujian apabila guru atau admin ingin mengizinkan siswa mengulang ujian tertentu.  
>
> Sekarang kita coba keluar dari akun Guru dan masuk menggunakan akun **Administrator**. Pada header kanan atas, status berubah menjadi **Administrator**.  
>
> Pada tab **Manajemen Akun & Password**, Administrator mengelola seluruh pengguna sistem—baik akun Siswa, Guru/Pengawas, maupun Administrator—mulai dari pembuatan akun baru, pembaruan data dan role, hingga pengelolaan password. Di halaman ini juga terdapat pengaturan **Kode Verifikasi Penggantian Kelas** yang nantinya digunakan siswa di aplikasi Android saat ingin berpindah kelas. Setelah selesai, pengguna dapat keluar melalui tombol **Keluar** untuk mengakhiri sesi."

---

## Segmen 7 — Kesimpulan Akhir & Salam Penutup
**Pembicara:** **Mohamad Yusuf** (`2313020037`)

### Arahan Rekaman Layar
- Tampilkan kembali halaman ringkasan dashboard atau layar penutup yang menampilkan judul sistem dan nama seluruh anggota kelompok.

### Naskah Narasi (Mohamad Yusuf)
> "Demikian demo lengkap sistem **CAT SD Terintegrasi AI Proctoring** dari tampilan awal hingga akhir beserta seluruh hak akses masing-masing aktor.  
>
> Sebagai **kesimpulan akhir**:  
> 1. Sistem ini berhasil mengintegrasikan ujian berbasis Android (Jetpack Compose) dengan panel manajemen web (Laravel) secara real-time melalui REST API dan autentikasi JWT.  
> 2. Pembagian hak akses untuk tiga aktor—**Siswa**, **Guru/Pengawas**, dan **Administrator**—berjalan sesuai fungsinya masing-masing, termasuk penolakan akses siswa pada panel web serta proteksi kode verifikasi saat pindah kelas.  
> 3. Fitur **AI Proctoring** berbasis Google ML Kit Face Tracking dan deteksi perpindahan aplikasi mampu membantu pengawasan ujian secara otomatis dan terpantau langsung oleh guru/pengawas.  
>
> Kami menyadari sistem ini masih dapat terus dikembangkan di masa mendatang. Besar harapan kami aplikasi ini dapat memberikan manfaat nyata bagi pelaksanaan evaluasi belajar di tingkat Sekolah Dasar.  
>
> Terima kasih atas perhatian Bapak/Ibu dosen dan rekan-rekan sekalian. Mohon maaf apabila terdapat kekurangan dalam penyampaian.  
> Wassalamu’alaikum warahmatullahi wabarakatuh."
