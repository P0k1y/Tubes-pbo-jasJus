package id.pbo.resjus.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

import id.pbo.resjus.model.Admin;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pengguna;

public class PenggunaRepositoryJdbc implements PenggunaRepository {

    private final SumberKoneksi koneksi;

    public PenggunaRepositoryJdbc(SumberKoneksi koneksi) {
        this.koneksi = Objects.requireNonNull(koneksi);
    }

    /**
     * @return pengguna, atau null jika username tidak ditemukan
     * @throws IllegalStateException jika database bermasalah atau peran di database tidak dikenal
     */
    @Override
    public Pengguna cariByUsername(String username) {
        try {
            return cariDb(username);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal membaca data pengguna: " + e.getMessage(), e);
        }
    }

    private Pengguna cariDb(String username) throws SQLException {
        String sql = "SELECT p.id_pengguna, p.nama, p.username, p.password_hash, p.aktif, r.nama_peran "
                + "FROM pengguna p JOIN peran r ON r.id_peran = p.id_peran WHERE p.username = ?";
        try (Connection c = koneksi.buka(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null; // pengguna tidak ditemukan
                }
                int id = rs.getInt("id_pengguna");
                String nama = rs.getString("nama");
                String user = rs.getString("username");
                String hash = rs.getString("password_hash");
                boolean aktif = rs.getBoolean("aktif");
                String peran = rs.getString("nama_peran");
                return buatPengguna(peran, id, nama, user, hash, aktif);
            }
        }
    }

    private static Pengguna buatPengguna(
            String peran, int id, String nama, String user, String hash, boolean aktif) {
        String kode = peran == null ? "" : peran.trim().toUpperCase();
        switch (kode) {
            case "ADMIN":
                return new Admin(id, nama, user, hash, aktif);
            case "KASIR":
                return new Kasir(id, nama, user, hash, aktif);
            case "KOKI":
                return new Koki(id, nama, user, hash, aktif);
            default:
                throw new IllegalStateException(
                        "Peran tidak dikenal untuk pengguna '" + user + "': '" + peran + "'");
        }
    }
}