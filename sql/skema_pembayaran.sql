-- Skema MySQL ResJus untuk pesanan, detail_pesanan, dan pembayaran
-- Mengikuti ERD rancangan revisi (tanpa status DRAFT di database).
-- Pesanan, detail pesanan, dan pembayaran baru disimpan dalam 1 transaksi
-- setelah pembayaran berhasil dikonfirmasi oleh kasir.
--
-- =====================================================================
-- URUTAN PENERAPAN SKEMA & DEPENDENSI
-- =====================================================================
-- Prasyarat: MySQL 8.0.16+ (agar constraint CHECK ditegakkan).
-- 1. Buat database:
--      CREATE DATABASE IF NOT EXISTS resjus
--          CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--      USE resjus;
-- 2. Pastikan tabel prasyarat berikut sudah dibuat terlebih dahulu:
--      a. peran          (PK: id_peran, UK: nama_peran)
--      b. pengguna       (PK: id_pengguna, FK: id_peran -> peran.id_peran)
--         -> isi akun awal dengan: sql/data_awal_pengguna.sql
--      c. kategori_menu  (PK: id_kategori, UK: nama_kategori)
--      d. menu           (PK: id_menu, FK: id_kategori -> kategori_menu.id_kategori)
-- 3. Jalankan file ini (sql/skema_pembayaran.sql) dengan urutan internal:
--      pesanan -> detail_pesanan -> pembayaran
--
-- Catatan sinkronisasi enum `pembayaran.metode`:
-- - Disinkronkan dengan enum Java `MetodePembayaran`: TUNAI, QRIS, TRANSFER.
-- - Nilai 'kartu' dihapus. Jika database Anda sudah memiliki tabel `pembayaran`
--   versi lama yang masih memuat 'kartu' (pastikan tidak ada baris 'kartu'),
--   jalankan migrasi manual:
--      ALTER TABLE pembayaran
--          MODIFY COLUMN metode ENUM('tunai', 'qris', 'transfer') NOT NULL;
--
-- Catatan indeks antrean harian:
-- - Constraint UNIQUE (tanggal_antrean, nomor_antrean) (bernama
--   `uq_pesanan_antrean` atau `uq_antrean_harian`) menjaga agar nomor antrean
--   tidak duplikat dalam satu hari. Aplikasi juga melakukan retry transaksi
--   pada error duplikat MySQL (1062) dan deadlock (1213).
-- =====================================================================

CREATE TABLE IF NOT EXISTS pesanan (
    id_pesanan INT AUTO_INCREMENT PRIMARY KEY,
    id_kasir INT NOT NULL,
    id_koki INT NULL,
    nomor_antrean INT NOT NULL,
    tanggal_antrean DATE NOT NULL,
    tipe_pesanan ENUM('dine_in', 'takeaway') NOT NULL,
    nomor_meja VARCHAR(10) NULL,
    nama_pelanggan VARCHAR(100) NULL,
    waktu_pesan DATETIME NOT NULL,
    status_pesanan ENUM('diproses', 'siap', 'selesai', 'dibatalkan')
        NOT NULL DEFAULT 'diproses',
    catatan VARCHAR(255) NULL,
    CONSTRAINT uq_pesanan_antrean UNIQUE (tanggal_antrean, nomor_antrean),
    CONSTRAINT fk_pesanan_kasir FOREIGN KEY (id_kasir)
        REFERENCES pengguna(id_pengguna) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_pesanan_koki FOREIGN KEY (id_koki)
        REFERENCES pengguna(id_pengguna) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT chk_pesanan_antrean CHECK (nomor_antrean > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS detail_pesanan (
    id_detail INT AUTO_INCREMENT PRIMARY KEY,
    id_pesanan INT NOT NULL,
    id_menu INT NOT NULL,
    jumlah INT NOT NULL,
    harga_satuan DECIMAL(12,2) NOT NULL,
    catatan VARCHAR(255) NULL,
    CONSTRAINT fk_detail_pesanan_pesanan FOREIGN KEY (id_pesanan)
        REFERENCES pesanan(id_pesanan) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_detail_pesanan_menu FOREIGN KEY (id_menu)
        REFERENCES menu(id_menu) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_detail_jumlah CHECK (jumlah > 0),
    CONSTRAINT chk_detail_harga CHECK (harga_satuan > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pembayaran (
    id_pembayaran INT AUTO_INCREMENT PRIMARY KEY,
    id_pesanan INT NOT NULL,
    metode ENUM('tunai', 'qris', 'transfer') NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    diskon_persen DECIMAL(5,2) NOT NULL DEFAULT 0,
    diskon_nominal DECIMAL(12,2) NOT NULL DEFAULT 0,
    pajak DECIMAL(12,2) NOT NULL DEFAULT 0,
    service_charge DECIMAL(12,2) NOT NULL DEFAULT 0,
    total DECIMAL(12,2) NOT NULL,
    uang_diterima DECIMAL(12,2) NULL,
    kembalian DECIMAL(12,2) NULL,
    kode_referensi VARCHAR(100) NULL,
    waktu_bayar DATETIME NOT NULL,
    status ENUM('menunggu', 'lunas', 'gagal', 'dibatalkan') NOT NULL,
    CONSTRAINT uq_pembayaran_pesanan UNIQUE (id_pesanan),
    CONSTRAINT fk_pembayaran_pesanan FOREIGN KEY (id_pesanan)
        REFERENCES pesanan(id_pesanan) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_pembayaran_diskon CHECK (diskon_persen BETWEEN 0 AND 100),
    CONSTRAINT chk_pembayaran_subtotal CHECK (subtotal >= 0),
    CONSTRAINT chk_pembayaran_diskon_nominal CHECK (diskon_nominal >= 0),
    CONSTRAINT chk_pembayaran_pajak CHECK (pajak >= 0),
    CONSTRAINT chk_pembayaran_service CHECK (service_charge >= 0),
    CONSTRAINT chk_pembayaran_total CHECK (total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
