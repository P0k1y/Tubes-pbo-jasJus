package id.pbo.resjus.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import id.pbo.resjus.config.DbConnection;
import id.pbo.resjus.model.KategoriMenu;

public class KategoriRepositoryDatabase implements KategoriRepository {

    @Override
    public List<KategoriMenu> semuaKategori() {
        String sql = "SELECT id_kategori, nama_kategori " +
                "FROM kategori_menu ORDER BY id_kategori";

        List<KategoriMenu> daftar = new ArrayList<>();

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                daftar.add(buatKategori(result));
            }

            return daftar;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mengambil seluruh data kategori", e);
        }
    }

    @Override
    public KategoriMenu cariId(int id) {
        String sql = "SELECT id_kategori, nama_kategori " +
                "FROM kategori_menu WHERE id_kategori = ?";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return buatKategori(result);
                }
            }

            return null;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mencari kategori berdasarkan ID", e);
        }
    }

    @Override
    public KategoriMenu cariNama(String nama) {
        if (nama == null || nama.isBlank()) {
            return null;
        }

        String sql = "SELECT id_kategori, nama_kategori " +
                "FROM kategori_menu " +
                "WHERE LOWER(nama_kategori) = LOWER(?)";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nama.trim());

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return buatKategori(result);
                }
            }

            return null;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mencari kategori berdasarkan nama", e);
        }
    }

    @Override
    public KategoriMenu simpan(String nama) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException(
                    "Nama kategori tidak boleh kosong");
        }

        String namaBersih = nama.trim();

        if (cariNama(namaBersih) != null) {
            throw new IllegalArgumentException(
                    "Nama kategori sudah digunakan");
        }

        String sql = "INSERT INTO kategori_menu (nama_kategori) VALUES (?)";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, namaBersih);

            int jumlahBaris = statement.executeUpdate();

            if (jumlahBaris == 0) {
                throw new IllegalStateException(
                        "Kategori gagal disimpan");
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return new KategoriMenu(
                            keys.getInt(1),
                            namaBersih);
                }
            }

            throw new IllegalStateException(
                    "ID kategori yang baru disimpan tidak ditemukan");

        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())
                    && e.getErrorCode() == 1062) {
                throw new IllegalArgumentException(
                        "Nama kategori sudah digunakan", e);
            }

            throw new IllegalStateException(
                    "Gagal menyimpan data kategori", e);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal menyimpan data kategori", e);
        }
    }

    @Override
    public void perbarui(KategoriMenu kategori) {
        if (kategori == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak boleh null");
        }

        if (kategori.getNamaKategori() == null
                || kategori.getNamaKategori().isBlank()) {
            throw new IllegalArgumentException(
                    "Nama kategori tidak boleh kosong");
        }

        KategoriMenu kategoriLama = cariId(
                kategori.getIdKategori());

        if (kategoriLama == null) {
            throw new IllegalArgumentException(
                    "Kategori tidak ditemukan");
        }

        KategoriMenu duplikat = cariNama(
                kategori.getNamaKategori());

        if (duplikat != null
                && duplikat.getIdKategori() != kategori.getIdKategori()) {
            throw new IllegalArgumentException(
                    "Nama kategori sudah digunakan");
        }

        String sql = "UPDATE kategori_menu SET nama_kategori = ? " +
                "WHERE id_kategori = ?";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(
                    1, kategori.getNamaKategori().trim());

            statement.setInt(
                    2, kategori.getIdKategori());

            statement.executeUpdate();

        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())
                    && e.getErrorCode() == 1062) {
                throw new IllegalArgumentException(
                        "Nama kategori sudah digunakan", e);
            }

            throw new IllegalStateException(
                    "Gagal memperbarui data kategori", e);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal memperbarui data kategori", e);
        }
    }

    @Override
    public void hapus(int id) {
        String sql = "DELETE FROM kategori_menu WHERE id_kategori = ?";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            int jumlahBaris = statement.executeUpdate();

            if (jumlahBaris == 0) {
                throw new IllegalArgumentException(
                        "Kategori tidak ditemukan");
            }

        } catch (IllegalArgumentException e) {
            throw e;

        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                throw new IllegalArgumentException(
                        "Kategori tidak dapat dihapus karena masih digunakan oleh menu",
                        e);
            }

            throw new IllegalStateException(
                    "Gagal menghapus data kategori", e);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal menghapus data kategori", e);
        }
    }

    private KategoriMenu buatKategori(ResultSet result)
            throws SQLException {

        return new KategoriMenu(
                result.getInt("id_kategori"),
                result.getString("nama_kategori"));
    }
}
