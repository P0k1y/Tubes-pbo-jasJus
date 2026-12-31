
package id.pbo.resjus.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import id.pbo.resjus.config.DbConnection;
import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;

public class LaporanRepositoryDatabase implements LaporanRepository {

    @Override
    public List<LaporanTransaksi> cariTransaksi(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) {

        String sql = "SELECT CAST(p.id_pesanan AS CHAR) AS nomor_pesanan, " +
                "pb.waktu_bayar AS tanggal_transaksi, " +
                "pb.total AS total_transaksi, " +
                "pb.status AS status_pembayaran " +
                "FROM pesanan p " +
                "INNER JOIN pembayaran pb " +
                "ON pb.id_pesanan = p.id_pesanan " +
                "WHERE pb.waktu_bayar >= ? " +
                "AND pb.waktu_bayar < ? " +
                "ORDER BY pb.waktu_bayar DESC, p.id_pesanan DESC";

        List<LaporanTransaksi> daftar = new ArrayList<>();

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            aturRentangTanggal(
                    statement, tanggalAwal, tanggalAkhir);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    Timestamp waktuBayar = result.getTimestamp("tanggal_transaksi");

                    String status = result.getString("status_pembayaran");

                    daftar.add(new LaporanTransaksi(
                            result.getString("nomor_pesanan"),
                            waktuBayar.toLocalDateTime(),
                            result.getBigDecimal("total_transaksi"),
                            status == null
                                    ? "TIDAK DIKETAHUI"
                                    : status.toUpperCase(Locale.ROOT)));
                }
            }

            return daftar;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mengambil riwayat transaksi", e);
        }
    }

    @Override
    public BigDecimal hitungPendapatanLunas(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) {

        String sql = "SELECT COALESCE(SUM(total), 0) AS total_pendapatan " +
                "FROM pembayaran " +
                "WHERE LOWER(status) = 'lunas' " +
                "AND waktu_bayar >= ? " +
                "AND waktu_bayar < ?";

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            aturRentangTanggal(
                    statement, tanggalAwal, tanggalAkhir);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    BigDecimal total = result.getBigDecimal("total_pendapatan");

                    return total == null
                            ? BigDecimal.ZERO
                            : total;
                }
            }

            return BigDecimal.ZERO;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal menghitung pendapatan pembayaran lunas", e);
        }
    }

    @Override
    public List<MenuTerlaris> cariMenuTerlaris(
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) {

        String sql = "SELECT m.nama AS nama_menu, " +
                "SUM(dp.jumlah) AS jumlah_terjual " +
                "FROM detail_pesanan dp " +
                "INNER JOIN pesanan p " +
                "ON p.id_pesanan = dp.id_pesanan " +
                "INNER JOIN menu m " +
                "ON m.id_menu = dp.id_menu " +
                "WHERE EXISTS ( " +
                "    SELECT 1 FROM pembayaran pb " +
                "    WHERE pb.id_pesanan = p.id_pesanan " +
                "    AND LOWER(pb.status) = 'lunas' " +
                "    AND pb.waktu_bayar >= ? " +
                "    AND pb.waktu_bayar < ? " +
                ") " +
                "GROUP BY m.id_menu, m.nama " +
                "ORDER BY jumlah_terjual DESC, m.nama ASC";

        List<MenuTerlaris> daftar = new ArrayList<>();

        try (Connection connection = DbConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            aturRentangTanggal(
                    statement, tanggalAwal, tanggalAkhir);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    daftar.add(new MenuTerlaris(
                            result.getString("nama_menu"),
                            result.getInt("jumlah_terjual")));
                }
            }

            return daftar;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mengambil data menu terlaris", e);
        }
    }

    private void aturRentangTanggal(
            PreparedStatement statement,
            LocalDate tanggalAwal,
            LocalDate tanggalAkhir) throws Exception {

        Timestamp awal = Timestamp.valueOf(
                tanggalAwal.atStartOfDay());

        Timestamp batasAkhir = Timestamp.valueOf(
                tanggalAkhir.plusDays(1).atStartOfDay());

        statement.setTimestamp(1, awal);
        statement.setTimestamp(2, batasAkhir);
    }
}
