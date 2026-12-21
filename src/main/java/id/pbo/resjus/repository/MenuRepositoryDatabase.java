package id.pbo.resjus.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import id.pbo.resjus.config.DbConnection;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;

public class MenuRepositoryDatabase implements MenuRepository {

    private static final String QUERY_MENU = "SELECT m.id_menu, m.kode_menu, m.nama, " +
            "m.id_kategori, k.nama_kategori, " +
            "m.harga, m.stok, m.tersedia " +
            "FROM menu m " +
            "JOIN kategori_menu k ON m.id_kategori = k.id_kategori ";

    @Override
    public List<MenuItem> semuaMenu() {
        String sql = QUERY_MENU + "ORDER BY m.id_menu";

        List<MenuItem> daftar = new ArrayList<>();

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                daftar.add(buatMenu(result));
            }

            return daftar;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mengambil seluruh data menu", e);
        }
    }

    @Override
    public MenuItem cariKode(String kode) {
        String sql = QUERY_MENU +
                "WHERE UPPER(m.kode_menu) = UPPER(?)";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, kode);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return buatMenu(result);
                }
            }

            return null;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mencari menu berdasarkan kode", e);
        }
    }

    @Override
    public List<MenuItem> cari(String kataKunci) {
        if (kataKunci == null || kataKunci.isBlank()) {
            return semuaMenu();
        }

        String sql = QUERY_MENU +
                "WHERE LOWER(m.kode_menu) LIKE LOWER(?) " +
                "OR LOWER(m.nama) LIKE LOWER(?) " +
                "ORDER BY m.nama";

        List<MenuItem> daftar = new ArrayList<>();
        String pola = "%" + kataKunci.trim() + "%";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pola);
            statement.setString(2, pola);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    daftar.add(buatMenu(result));
                }
            }

            return daftar;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mencari data menu", e);
        }
    }

    @Override
    public void simpan(MenuItem menu) {
        String sql = "INSERT INTO menu " +
                "(id_menu, kode_menu, nama, id_kategori, harga, stok, tersedia) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, menu.getIdMenu());
            statement.setString(2, menu.getKodeMenu());
            statement.setString(3, menu.getNama());
            statement.setInt(4, menu.getKategori().getIdKategori());
            statement.setBigDecimal(5, menu.getHarga());
            statement.setInt(6, menu.getStok());
            statement.setBoolean(7, menu.isTersedia());

            statement.executeUpdate();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal menyimpan data menu", e);
        }
    }

    @Override
    public void perbarui(MenuItem menu) {
        String sql = "UPDATE menu SET " +
                "kode_menu = ?, nama = ?, id_kategori = ?, " +
                "harga = ?, stok = ?, tersedia = ? " +
                "WHERE id_menu = ?";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, menu.getKodeMenu());
            statement.setString(2, menu.getNama());
            statement.setInt(3, menu.getKategori().getIdKategori());
            statement.setBigDecimal(4, menu.getHarga());
            statement.setInt(5, menu.getStok());
            statement.setBoolean(6, menu.isTersedia());
            statement.setInt(7, menu.getIdMenu());

            int jumlahBaris = statement.executeUpdate();

            if (jumlahBaris == 0) {
                throw new IllegalArgumentException(
                        "Menu tidak ditemukan");
            }

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal memperbarui data menu", e);
        }
    }

    @Override
    public boolean digunakanDalamPesanan(int idMenu) {
        String sql = "SELECT COUNT(*) AS jumlah " +
                "FROM detail_pesanan WHERE id_menu = ?";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, idMenu);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt("jumlah") > 0;
                }
            }

            return false;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal memeriksa penggunaan menu dalam pesanan", e);
        }
    }

    @Override
    public void hapus(String kode) {
        String sql = "DELETE FROM menu WHERE kode_menu = ?";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, kode);

            int jumlahBaris = statement.executeUpdate();

            if (jumlahBaris == 0) {
                throw new IllegalArgumentException(
                        "Menu tidak ditemukan");
            }

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal menghapus data menu", e);
        }
    }

    private MenuItem buatMenu(ResultSet result) throws Exception {
        KategoriMenu kategori = new KategoriMenu(
                result.getInt("id_kategori"),
                result.getString("nama_kategori"));

        return new MenuItem(
                result.getInt("id_menu"),
                result.getString("kode_menu"),
                result.getString("nama"),
                kategori,
                result.getBigDecimal("harga"),
                result.getInt("stok"),
                result.getBoolean("tersedia"));
    }
}
