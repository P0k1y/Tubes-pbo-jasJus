# ResJus

**ResJus (Restaurant Order & Payment Management System)** adalah rancangan aplikasi desktop untuk mengelola menu, pesanan, pembayaran, antrean dapur, dan laporan penjualan restoran. Aplikasi dirancang menggunakan Java Swing, Maven, MySQL, dan JDBC sebagai proyek akhir mata kuliah Pemrograman Berbasis Objek (PBO).

> **Status pengembangan:** fitur menu, laporan, pengguna, pesanan, dan pembayaran sedang terintegrasi bertahap. Pembayaran saat ini mendukung Tunai, QRIS, dan Transfer sebagai konfirmasi manual kasir, tanpa integrasi payment gateway atau Midtrans.

## Teknologi

| Teknologi | Keterangan |
|---|---|
| Java | JDK 21 atau lebih baru sesuai konfigurasi Maven saat ini |
| Java Swing | Target GUI desktop (`JFrame`, `JTabbedPane`, `JTable`) |
| Apache Maven | Build dan manajemen dependency |
| Maven Wrapper | Maven 3.9.10 |
| MySQL | Target basis data, nama database `resjus` |
| JDBC | Target koneksi aplikasi ke MySQL |
| JUnit Jupiter | Pengujian unit, versi 5.11.0 |

Java Swing, MySQL, dan JDBC adalah teknologi yang direncanakan. Dependency MySQL Connector/J dan fitur aplikasinya belum tersedia di konfigurasi proyek saat ini.

## Gambaran Sistem

ResJus menggunakan alur **counter service**: pelanggan memesan dan membayar kepada kasir, kemudian menunggu nomor antrean dipanggil. Pelanggan tidak mengoperasikan aplikasi.

### Peran

| Peran | Tanggung jawab |
|---|---|
| Admin | Mengelola menu dan kategori serta melihat laporan. |
| Kasir | Membuat dan membayar pesanan, melihat antrean dan riwayat, serta menyerahkan pesanan. |
| Koki | Melihat antrean dapur dan menandai pesanan sebagai siap. |
| Pelanggan | Menyampaikan pesanan, membayar, dan menerima struk serta pesanan; tidak memakai aplikasi. |

### Fitur yang Direncanakan

- Login dan logout dengan tampilan tab sesuai peran.
- Pengelolaan menu dan kategori: tambah, ubah, hapus, dan cari.
- Pembuatan pesanan dine-in atau takeaway, dengan nomor meja opsional untuk dine-in.
- Keranjang pesanan dengan jumlah dan catatan per item.
- Pembayaran Tunai, QRIS, atau Transfer. QRIS dan Transfer dikonfirmasi manual oleh kasir dan tidak memakai payment gateway.
- Nomor antrean harian dan tampilan antrean dapur.
- Perubahan status pesanan oleh koki dan kasir.
- Riwayat transaksi, pendapatan, dan menu terlaris.

Manajemen akun melalui GUI, pemesanan mandiri/online, reservasi, refund, split bill, pengelolaan resep/bahan baku, printer fisik, dan payment gateway sungguhan berada di luar ruang lingkup rancangan.

## Aturan Bisnis Utama

1. Pesanan baru berstatus `DRAFT`. Tipe pesanan adalah `DINE_IN` atau `TAKEAWAY`; nomor meja hanya digunakan untuk dine-in dan boleh kosong.
2. Kode menu harus unik, harga harus lebih besar dari nol, stok tidak negatif, dan jumlah item harus lebih besar dari nol serta tidak melebihi stok.
3. Harga satuan disalin ke detail pesanan sebagai snapshot sehingga perubahan harga menu tidak mengubah pesanan yang sudah dibuat.
4. Subtotal item adalah harga satuan dikali jumlah. Diskon persen opsional berada pada rentang 0–100 dan diberikan oleh kasir.
5. Tarif pajak dan service charge belum ditetapkan. Jangan mengasumsikan tarif tertentu; komponen tersebut hanya digunakan setelah kebijakan tarif disepakati.
6. Pembayaran tunai berhasil jika uang diterima sekurang-kurangnya sebesar total tagihan. Kembalian adalah selisih uang diterima dan total.
7. Hanya setelah pembayaran berhasil, pesanan berubah menjadi `DIPROSES`, stok dikurangi, nomor antrean harian dibuat, struk ditampilkan, dan pesanan diteruskan ke dapur. Pembayaran gagal membiarkan pesanan tetap `DRAFT`.
8. Alur status adalah `DRAFT` → `DIPROSES` → `SIAP` → `SELESAI`. Pesanan dapat menjadi `DIBATALKAN` hanya saat masih `DRAFT`.
9. Koki mengubah status `DIPROSES` menjadi `SIAP`; kasir mengubah `SIAP` menjadi `SELESAI`.
10. Total pendapatan dihitung dari pembayaran berstatus `LUNAS`. Input tidak valid harus ditangani tanpa menutup aplikasi.

## Rancangan GUI

| Tampilan | Class rancangan | Akses |
|---|---|---|
| Dialog login | `LoginDialog` | Semua peran |
| Jendela utama dan tab | `MainFrame` | Semua peran, tab sesuai peran |
| Pengelolaan menu | `PanelMenu` | Admin |
| Keranjang dan pembayaran | `PanelKasir` | Kasir |
| Antrean dapur | `PanelAntrean` | Koki dan kasir |
| Riwayat dan laporan | `PanelLaporan` | Admin dan kasir |
| Struk | `StrukDialog` | Kasir |

## Rancangan Arsitektur

Class GUI menangani tampilan dan event. Validasi serta aturan bisnis berada pada model dan `RestoController`, sedangkan akses data MySQL dipisahkan ke `repository/`.

```text
id.pbo.resjus
├── Main.java
├── config/                  # Konfigurasi aplikasi dan koneksi
├── controller/
│   └── RestoController.java
├── gui/
│   ├── LoginDialog.java
│   ├── MainFrame.java
│   ├── PanelMenu.java
│   ├── PanelKasir.java
│   ├── PanelAntrean.java
│   ├── PanelLaporan.java
│   └── StrukDialog.java
├── model/
│   ├── Pengguna.java        # Abstract
│   ├── Admin.java
│   ├── Kasir.java
│   ├── Koki.java
│   ├── KategoriMenu.java
│   ├── MenuItem.java
│   ├── Pesanan.java
│   ├── DetailPesanan.java
│   ├── StatusPesanan.java   # Enum
│   ├── TipePesanan.java     # Enum
│   ├── Pembayaran.java      # Abstract
│   ├── PembayaranTunai.java
│   └── PembayaranNonTunai.java
└── repository/              # Akses data / DAO
```

Struktur di atas adalah **target rancangan**, bukan daftar class yang semuanya sudah ada. Folder `src/test/java` menampung pengujian dengan package yang mengikuti source, yaitu `id.pbo.resjus`.

### Penerapan OOP yang Direncanakan

- **Encapsulation:** atribut model dibatasi dan perubahan data melewati method validasi.
- **Inheritance:** `Admin`, `Kasir`, dan `Koki` mewarisi `Pengguna`; pembayaran tunai dan non-tunai mewarisi `Pembayaran`.
- **Polymorphism:** `prosesPembayaran()` dan `getNamaMetode()` dioverride oleh tiap jenis pembayaran.
- **Abstraction:** `Pengguna` dan `Pembayaran` merupakan abstract class; panel GUI berinteraksi melalui `RestoController`.
- **Composition:** `Pesanan` memiliki detail pesanan dan paling banyak satu pembayaran.

## Rancangan Database

Database MySQL bernama `resjus` dirancang menggunakan enam tabel utama:

| Tabel | Data utama |
|---|---|
| `pengguna` | Nama, username unik, hash password, dan peran (`ADMIN`, `KASIR`, `KOKI`). |
| `kategori_menu` | Nama kategori unik. |
| `menu` | Kode menu unik, nama, kategori, harga, stok, dan ketersediaan. |
| `pesanan` | Kasir, tipe, meja opsional, waktu, status, dan nomor antrean harian. |
| `detail_pesanan` | Item pesanan, jumlah, snapshot harga satuan, dan catatan. |
| `pembayaran` | Metode, subtotal, diskon, pajak, service charge, total, nominal tunai, kembalian, waktu, dan status. |

Relasi utamanya: kategori ke menu `1:N`, kasir ke pesanan `1:N`, pesanan ke detail `1:N`, menu ke detail `1:N`, dan pesanan ke pembayaran `1:0..1`. Nomor antrean dan tanggal antrean boleh `NULL` saat pesanan masih `DRAFT`; pasangan tanggal dan nomor antrean harus unik.

Rancangan mengharuskan MySQL 8.0.16 atau lebih baru untuk constraint `CHECK`, InnoDB, charset `utf8mb4`, tipe `DECIMAL(12,2)` untuk nilai uang, serta validasi nilai harga, stok, jumlah, dan diskon. Simpan password sebagai hash, bukan teks biasa.

Membuat database:

```sql
CREATE DATABASE resjus
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Contoh URL JDBC target:

```text
jdbc:mysql://localhost:3306/resjus
```

> Koneksi JDBC, skema tabel, dan dependency MySQL Connector/J belum dikonfigurasi pada proyek saat ini. Jangan menyimpan kredensial database di repository.

## Persyaratan dan Menjalankan Proyek

Pastikan JDK 21 atau lebih baru tersedia. Maven tidak perlu dipasang terpisah karena repository menyertakan Maven Wrapper.

Clone repository:

```bash
git clone https://github.com/P0k1y/Tubes-pbo-jasJus.git
cd Tubes-pbo-jasJus
```

Perintah berikut dijalankan dari direktori yang berisi `pom.xml`.

Periksa versi wrapper:

```powershell
.\mvnw.cmd -version
```

```bash
./mvnw -version
```

Compile dan jalankan pengujian:

```powershell
.\mvnw.cmd clean test
```

```bash
./mvnw clean test
```

Jalankan entry point kerangka saat ini setelah compile:

```powershell
java -cp target/classes id.pbo.resjus.Main
```

```bash
java -cp target/classes id.pbo.resjus.Main
```

Saat ini `Main` hanya menampilkan teks awal di terminal; GUI Swing belum tersedia.

## Struktur Repository Saat Ini

```text
Tubes-pbo-jasJus/
├── .github/
├── .mvn/
│   └── wrapper/
├── src/
│   ├── main/java/id/pbo/resjus/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── gui/
│   │   ├── model/
│   │   │   ├── Kasir.java
│   │   │   └── Produk.java
│   │   ├── repository/
│   │   └── Main.java
│   └── test/java/id/pbo/resjus/
│       └── AppTest.java
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

Folder `target/` dibuat otomatis oleh Maven dan tidak perlu dimasukkan ke Git. Package kosong memakai `.gitkeep` agar struktur folder dapat disimpan.

## Rencana Pengujian

Sebelum rilis, pengujian perlu mencakup login dan hak akses peran, validasi menu/stok, pesanan dine-in dan takeaway, perubahan atau pembatalan `DRAFT`, kegagalan dan keberhasilan pembayaran, diskon dan kembalian, nomor antrean harian, transisi status, riwayat, dan pendapatan. Pembayaran non-tunai dalam rancangan hanya simulasi konfirmasi, bukan integrasi payment gateway.

## Pembagian Pekerjaan

| Anggota | Tanggung jawab rancangan |
|---|---|
| Azka Putra Wirayudha | Data master dan laporan: kategori, menu, panel menu, laporan, dan struk. |
| Arsah Africh Maliki | Pesanan dan antrean: detail pesanan, status, nomor antrean, keranjang, dan panel antrean. |
| Muhammad I'jaz Hasha | Pengguna, pembayaran, controller, integrasi, login, `MainFrame`, dan `Main`. |

Pembagian class dapat disesuaikan melalui kesepakatan kelompok, dengan tetap mengikuti rancangan dan batas tanggung jawab setiap layer.

## Alur Kerja Git

Gunakan branch fitur untuk pekerjaan masing-masing dan ajukan Pull Request ke branch integrasi kelompok. Jangan melakukan perubahan langsung pada branch rilis tanpa koordinasi.

Contoh perintah kerja:

```bash
git fetch origin
git switch develop
git pull origin develop
git switch -c feature/nama-fitur
```

Sebelum mengajukan Pull Request, periksa perubahan dan jalankan test:

```bash
git status
./mvnw clean test
```

## Konvensi Kode dan Commit

- Nama class menggunakan PascalCase, misalnya `MenuItem`, `Pesanan`, dan `PanelKasir`.
- Nama variabel dan method menggunakan camelCase, misalnya `nomorAntrean`, `hitungSubtotal()`, dan `kurangiStok()`.
- Tempatkan class pada package sesuai tanggung jawabnya.
- Pastikan compile dan pengujian berhasil sebelum mengajukan Pull Request.

Prefix commit yang disarankan: `feat:` untuk fitur, `fix:` untuk perbaikan, `refactor:` untuk perapian kode, `test:` untuk pengujian, `docs:` untuk dokumentasi, dan `chore:` untuk pemeliharaan.

---

**ResJus — Restaurant Order & Payment Management System**

Proyek Akhir Pemrograman Berbasis Objek (PBO)
