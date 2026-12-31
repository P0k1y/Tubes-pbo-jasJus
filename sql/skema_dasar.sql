-- Skema dasar ResJus.
-- Jalankan sebelum data_awal_pengguna.sql dan skema_pembayaran.sql.
-- Memerlukan MySQL 8.0.16+ untuk penegakan constraint CHECK.

CREATE DATABASE IF NOT EXISTS resjus
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE resjus;

CREATE TABLE IF NOT EXISTS peran (
    id_peran INT NOT NULL AUTO_INCREMENT,
    nama_peran ENUM('admin', 'kasir', 'koki') NOT NULL,
    CONSTRAINT pk_peran PRIMARY KEY (id_peran),
    CONSTRAINT uq_peran_nama UNIQUE (nama_peran)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS pengguna (
    id_pengguna INT NOT NULL AUTO_INCREMENT,
    nama VARCHAR(255) NOT NULL,
    username VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    password_hash VARCHAR(60) NOT NULL,
    id_peran INT NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_pengguna PRIMARY KEY (id_pengguna),
    CONSTRAINT uq_pengguna_username UNIQUE (username),
    CONSTRAINT fk_pengguna_peran FOREIGN KEY (id_peran)
        REFERENCES peran (id_peran)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT chk_pengguna_aktif CHECK (aktif IN (0, 1))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS kategori_menu (
    id_kategori INT NOT NULL AUTO_INCREMENT,
    nama_kategori VARCHAR(255) NOT NULL,
    CONSTRAINT pk_kategori_menu PRIMARY KEY (id_kategori),
    CONSTRAINT uq_kategori_menu_nama UNIQUE (nama_kategori)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS menu (
    id_menu INT NOT NULL,
    kode_menu VARCHAR(255) NOT NULL,
    nama VARCHAR(255) NOT NULL,
    id_kategori INT NOT NULL,
    harga DECIMAL(12, 2) NOT NULL,
    stok INT NOT NULL,
    tersedia BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_menu PRIMARY KEY (id_menu),
    CONSTRAINT uq_menu_kode UNIQUE (kode_menu),
    CONSTRAINT fk_menu_kategori FOREIGN KEY (id_kategori)
        REFERENCES kategori_menu (id_kategori)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT chk_menu_harga CHECK (harga > 0),
    CONSTRAINT chk_menu_stok CHECK (stok >= 0),
    CONSTRAINT chk_menu_tersedia CHECK (tersedia IN (0, 1))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- Aman dijalankan ulang: role yang sudah ada tidak ditambahkan kembali.
INSERT INTO peran (nama_peran)
VALUES ('admin'), ('kasir'), ('koki') AS data_baru
ON DUPLICATE KEY UPDATE nama_peran = data_baru.nama_peran;