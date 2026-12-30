package id.pbo.resjus.repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;

public class PesananRepositoryDatabase implements PesananRepository {

    private static final String SQL_ANTREAN_AKTIF =
            "SELECT p.id_pesanan, p.id_kasir, u.nama AS nama_kasir, u.username AS username_kasir, "
                    + "p.nomor_antrean, p.tanggal_antrean, p.tipe_pesanan, p.nomor_meja, "
                    + "p.waktu_pesan, p.status_pesanan, p.catatan AS catatan_pesanan, "
                    + "dp.id_detail, dp.id_menu, dp.jumlah, dp.harga_satuan, dp.catatan AS catatan_detail, "
                    + "m.kode_menu, m.nama AS nama_menu, m.harga AS harga_menu, "
                    + "m.stok, m.tersedia, m.id_kategori, k.nama_kategori "
                    + "FROM pesanan p "
                    + "JOIN pengguna u ON p.id_kasir = u.id_pengguna "
                    + "JOIN detail_pesanan dp ON dp.id_pesanan = p.id_pesanan "
                    + "JOIN menu m ON dp.id_menu = m.id_menu "
                    + "JOIN kategori_menu k ON m.id_kategori = k.id_kategori "
                    + "WHERE p.status_pesanan IN ('diproses', 'siap') "
                    + "ORDER BY p.tanggal_antrean ASC, p.nomor_antrean ASC, dp.id_detail ASC";

    private static final String SQL_TANDAI_SIAP =
            "UPDATE pesanan SET status_pesanan = 'siap', id_koki = ? "
                    + "WHERE id_pesanan = ? AND status_pesanan = 'diproses'";

    private static final String SQL_SERAHKAN =
            "UPDATE pesanan SET status_pesanan = 'selesai' "
                    + "WHERE id_pesanan = ? AND status_pesanan = 'siap'";

    private final SumberKoneksi sumberKoneksi;

    public PesananRepositoryDatabase() {
        this(new KoneksiDatabase());
    }

    public PesananRepositoryDatabase(SumberKoneksi sumberKoneksi) {
        this.sumberKoneksi = Objects.requireNonNull(
                sumberKoneksi, "Sumber koneksi tidak boleh null.");
    }

    @Override
    public List<Pesanan> cariAntreanAktif() {
        Map<Integer, PesananHeader> headers = new LinkedHashMap<>();

        try (Connection connection = sumberKoneksi.buka();
                PreparedStatement stmt = connection.prepareStatement(SQL_ANTREAN_AKTIF);
                ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int idPesanan = rs.getInt("id_pesanan");
                PesananHeader header = headers.computeIfAbsent(idPesanan, id -> {
                    try {
                        return bacaHeader(rs, id);
                    } catch (SQLException e) {
                        throw new IllegalStateException("Gagal membaca header pesanan.", e);
                    }
                });

                KategoriMenu kategori = new KategoriMenu(
                        rs.getInt("id_kategori"),
                        rs.getString("nama_kategori"));
                MenuItem menu = new MenuItem(
                        rs.getInt("id_menu"),
                        rs.getString("kode_menu"),
                        rs.getString("nama_menu"),
                        kategori,
                        rs.getBigDecimal("harga_menu"),
                        rs.getInt("stok"),
                        rs.getBoolean("tersedia"));
                DetailPesanan detail = DetailPesanan.dariDatabase(
                        rs.getInt("id_detail"),
                        menu,
                        rs.getInt("jumlah"),
                        rs.getBigDecimal("harga_satuan"),
                        rs.getString("catatan_detail"));
                header.detail.add(detail);
            }

            List<Pesanan> hasil = new ArrayList<>(headers.size());
            for (PesananHeader h : headers.values()) {
                hasil.add(Pesanan.dariDatabase(
                        h.idPesanan,
                        h.kasir,
                        h.tipe,
                        h.nomorMeja,
                        h.waktuPesan,
                        h.detail,
                        h.catatan,
                        h.status,
                        h.nomorAntrean,
                        h.tanggalAntrean));
            }
            return hasil;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal mengambil daftar antrean aktif: " + e.getMessage(), e);
        }
    }

    @Override
    public void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki) {
        if (idPesanan <= 0) {
            throw new IllegalArgumentException("ID pesanan tidak valid.");
        }
        Objects.requireNonNull(statusBaru, "Status baru tidak boleh null.");

        if (statusBaru != StatusPesanan.SIAP && statusBaru != StatusPesanan.SELESAI) {
            throw new IllegalArgumentException(
                    "Perubahan status antrean tidak valid: " + statusBaru);
        }

        String sql = statusBaru == StatusPesanan.SIAP ? SQL_TANDAI_SIAP : SQL_SERAHKAN;

        try (Connection connection = sumberKoneksi.buka();
                PreparedStatement stmt = connection.prepareStatement(sql)) {

            if (statusBaru == StatusPesanan.SIAP) {
                if (idKoki != null && idKoki > 0) {
                    stmt.setInt(1, idKoki);
                } else {
                    stmt.setNull(1, Types.INTEGER);
                }
                stmt.setInt(2, idPesanan);
            } else {
                stmt.setInt(1, idPesanan);
            }

            if (stmt.executeUpdate() != 1) {
                String syarat = statusBaru == StatusPesanan.SIAP ? "DIPROSES" : "SIAP";
                throw new IllegalStateException(
                        "Status pesanan gagal diubah: pastikan pesanan berstatus " + syarat + ".");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal memperbarui status pesanan: " + e.getMessage(), e);
        }
    }

    private static PesananHeader bacaHeader(ResultSet rs, int idPesanan) throws SQLException {
        Kasir kasir = new Kasir(
                rs.getInt("id_kasir"),
                rs.getString("nama_kasir"),
                rs.getString("username_kasir"),
                null,
                true);
        TipePesanan tipe = TipePesanan.valueOf(
                rs.getString("tipe_pesanan").trim().toUpperCase(Locale.ROOT));
        StatusPesanan status = StatusPesanan.valueOf(
                rs.getString("status_pesanan").trim().toUpperCase(Locale.ROOT));
        Timestamp waktuTs = rs.getTimestamp("waktu_pesan");
        LocalDateTime waktuPesan = waktuTs != null ? waktuTs.toLocalDateTime() : LocalDateTime.now();
        Date tanggalSql = rs.getDate("tanggal_antrean");
        LocalDate tanggalAntrean = tanggalSql != null ? tanggalSql.toLocalDate() : null;
        int nomorAntrean = rs.getInt("nomor_antrean");

        return new PesananHeader(
                idPesanan,
                kasir,
                tipe,
                rs.getString("nomor_meja"),
                waktuPesan,
                rs.getString("catatan_pesanan"),
                status,
                nomorAntrean > 0 ? nomorAntrean : null,
                tanggalAntrean);
    }

    private static final class PesananHeader {
        final int idPesanan;
        final Kasir kasir;
        final TipePesanan tipe;
        final String nomorMeja;
        final LocalDateTime waktuPesan;
        final String catatan;
        final StatusPesanan status;
        final Integer nomorAntrean;
        final LocalDate tanggalAntrean;
        final List<DetailPesanan> detail = new ArrayList<>();

        PesananHeader(
                int idPesanan,
                Kasir kasir,
                TipePesanan tipe,
                String nomorMeja,
                LocalDateTime waktuPesan,
                String catatan,
                StatusPesanan status,
                Integer nomorAntrean,
                LocalDate tanggalAntrean) {
            this.idPesanan = idPesanan;
            this.kasir = kasir;
            this.tipe = tipe;
            this.nomorMeja = nomorMeja;
            this.waktuPesan = waktuPesan;
            this.catatan = catatan;
            this.status = status;
            this.nomorAntrean = nomorAntrean;
            this.tanggalAntrean = tanggalAntrean;
        }
    }
}
