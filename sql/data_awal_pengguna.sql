-- Akun awal. Tabel peran sudah berisi admin/kasir/koki (jangan di-insert lagi).
-- Password awal: admin123 / kasir123 / koki123 (bcrypt) -- ganti untuk penggunaan nyata.
INSERT INTO pengguna (nama, username, password_hash, id_peran, aktif)
SELECT akun.nama, akun.username, akun.password_hash, peran.id_peran, akun.aktif
FROM (
    SELECT
        'Administrator' AS nama,
        'admin' AS username,
        '$2a$10$lkepFENx6fB7QA6t3yYG/ewOc3EP3H.ydrT0U9Tok/.Uf/.2PqdoW' AS password_hash,
        'admin' AS nama_peran,
        1 AS aktif
    UNION ALL
    SELECT
        'Budi Kasir',
        'kasir',
        '$2a$10$BRWDJfcJHFq15g39Lm1jeu7UqQNcumhV9hY3FvwF3Gvi0rnuY6t66',
        'kasir',
        1
    UNION ALL
    SELECT
        'Sari Koki',
        'koki',
        '$2a$10$b1jR2LHT9o/BVKxCknvF5OTU0aqobBxctRf8EzgGy6l8ycb3Gpi9m',
        'koki',
        1
) AS akun
JOIN peran ON peran.nama_peran = akun.nama_peran
LEFT JOIN pengguna AS pengguna_lama
    ON pengguna_lama.username = akun.username
WHERE pengguna_lama.id_pengguna IS NULL;
