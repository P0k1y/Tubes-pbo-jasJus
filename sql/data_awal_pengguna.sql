-- Akun awal. Tabel peran sudah berisi admin/kasir/koki (jangan di-insert lagi).
-- Password awal: admin123 / kasir123 / koki123 (bcrypt) -- ganti untuk penggunaan nyata.
INSERT INTO pengguna (nama, username, password_hash, id_peran, aktif) VALUES
('Administrator', 'admin', '$2a$10$lkepFENx6fB7QA6t3yYG/ewOc3EP3H.ydrT0U9Tok/.Uf/.2PqdoW', (SELECT id_peran FROM peran WHERE nama_peran='admin'), 1),
('Budi Kasir',    'kasir', '$2a$10$BRWDJfcJHFq15g39Lm1jeu7UqQNcumhV9hY3FvwF3Gvi0rnuY6t66', (SELECT id_peran FROM peran WHERE nama_peran='kasir'), 1),
('Sari Koki',     'koki',  '$2a$10$b1jR2LHT9o/BVKxCknvF5OTU0aqobBxctRf8EzgGy6l8ycb3Gpi9m', (SELECT id_peran FROM peran WHERE nama_peran='koki'),  1);