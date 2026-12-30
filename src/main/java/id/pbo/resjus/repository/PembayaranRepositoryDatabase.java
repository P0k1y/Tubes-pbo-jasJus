package id.pbo.resjus.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Pembayaran;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPembayaran;

/**
 * Menyimpan transaksi pembayaran LUNAS ke MySQL dalam satu transaksi atomik:
 * 1. Hitung nomor antrean berikutnya per tanggal_antrean (FOR UPDATE)
 * 2. INSERT pesanan dengan status_pesanan = 'diproses' (tanpa DRAFT di DB)
 * 3. INSERT detail_pesanan
 * 4. Kurangi stok pada tabel menu (gagal jika stok tidak mencukupi)
 * 5. INSERT pembayaran dengan status = 'lunas'
 * 6. COMMIT (atau ROLLBACK penuh bila salah satu langkah gagal)
 *
 * Keamanan konkurensi nomor antrean:
 * - Memakai `SELECT ... FOR UPDATE` + constraint unik `(tanggal_antrean, nomor_antrean)`.
 * - Bila dua transaksi bersamaan bentrok (MySQL error 1062 duplicate key atau
 *   1213 deadlock, termasuk kasus pesanan pertama hari itu saat gap lock belum
 *   menahan baris), transaksi di-rollback lalu diulang hingga {@value #MAX_PERCOBAAN} kali.
 */
public class PembayaranRepositoryDatabase implements PembayaranRepository {

    private static final int MAX_PERCOBAAN = 5;
    private static final int MYSQL_DUPLICATE_KEY = 1062;
    private static final int MYSQL_DEADLOCK = 1213;

    private static final String SQL_ANTREAN_BERIKUTNYA =
            "SELECT COALESCE(MAX(nomor_antrean), 0) + 1 AS nomor_berikutnya "
                    + "FROM pesanan WHERE tanggal_antrean = ? FOR UPDATE";

    private static final String SQL_INSERT_PESANAN =
            "INSERT INTO pesanan "
                    + "(id_kasir, nomor_antrean, tanggal_antrean, tipe_pesanan, "
                    + "nomor_meja, waktu_pesan, status_pesanan, catatan) "
                    + "VALUES (?, ?, ?, ?, ?, ?, 'diproses', ?)";

    private static final String SQL_INSERT_DETAIL =
            "INSERT INTO detail_pesanan "
                    + "(id_pesanan, id_menu, jumlah, harga_satuan, catatan) "
                    + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_KURANGI_STOK =
            "UPDATE menu SET stok = stok - ? WHERE id_menu = ? AND stok >= ?";

    private static final String SQL_INSERT_PEMBAYARAN =
            "INSERT INTO pembayaran "
                    + "(id_pesanan, metode, subtotal, diskon_persen, diskon_nominal, "
                    + "pajak, service_charge, total, uang_diterima, kembalian, "
                    + "kode_referensi, waktu_bayar, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'lunas')";

    private final SumberKoneksi sumberKoneksi;

    public PembayaranRepositoryDatabase() {
        this(new KoneksiDatabase());
    }

    public PembayaranRepositoryDatabase(SumberKoneksi sumberKoneksi) {
        this.sumberKoneksi = Objects.requireNonNull(
                sumberKoneksi, "Sumber koneksi tidak boleh null.");
    }

    @Override
    public HasilSimpan simpan(Pesanan pesanan, Pembayaran pembayaran) {
        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        Objects.requireNonNull(pembayaran, "Pembayaran tidak boleh null.");
        if (!pembayaran.isBerhasil() || pembayaran.getStatus() != StatusPembayaran.LUNAS) {
            throw new IllegalStateException(
                    "Hanya pembayaran berstatus LUNAS yang dapat disimpan.");
        }
        if (pesanan.getKasir().getIdPengguna() <= 0) {
            throw new IllegalArgumentException(
                    "Akun kasir belum memiliki ID database yang valid.");
        }
        if (pesanan.getDetail().isEmpty()) {
            throw new IllegalArgumentException(
                    "Pesanan minimal memiliki satu item.");
        }

        LocalDateTime waktuBayar = pembayaran.getWaktuBayar() != null
                ? pembayaran.getWaktuBayar()
                : LocalDateTime.now();
        LocalDate tanggalAntrean = waktuBayar.toLocalDate();

        try (Connection connection = sumberKoneksi.buka()) {
            connection.setAutoCommit(false);
            try {
                for (int percobaan = 1; percobaan <= MAX_PERCOBAAN; percobaan++) {
                    try {
                        int nomorAntrean = ambilNomorAntreanBerikutnya(connection, tanggalAntrean);
                        int idPesanan = insertPesanan(
                                connection, pesanan, nomorAntrean, tanggalAntrean);
                        insertDetailPesanan(connection, idPesanan, pesanan);
                        kurangiStokMenu(connection, pesanan);
                        int idPembayaran = insertPembayaran(
                                connection, idPesanan, pembayaran, waktuBayar);

                        connection.commit();
                        return new HasilSimpan(
                                idPesanan, idPembayaran, nomorAntrean, tanggalAntrean);
                    } catch (SQLException sqlEx) {
                        rollbackDenganAman(connection, sqlEx);
                        if (percobaan < MAX_PERCOBAAN && perluUlangTransaksi(sqlEx)) {
                            continue;
                        }
                        throw sqlEx;
                    } catch (Exception e) {
                        rollbackDenganAman(connection, e);
                        throw e;
                    }
                }
                throw new IllegalStateException(
                        "Gagal mengalokasikan nomor antrean setelah " + MAX_PERCOBAAN + " percobaan.");
            } finally {
                pulihkanAutoCommit(connection);
            }
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Gagal menyimpan transaksi pembayaran: " + e.getMessage(), e);
        }
    }

    private static boolean perluUlangTransaksi(SQLException sqlEx) {
        SQLException current = sqlEx;
        while (current != null) {
            int code = current.getErrorCode();
            if (code == MYSQL_DUPLICATE_KEY || code == MYSQL_DEADLOCK) {
                return true;
            }
            current = current.getNextException();
        }
        return false;
    }

    private int ambilNomorAntreanBerikutnya(Connection connection, LocalDate tanggalAntrean)
            throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(SQL_ANTREAN_BERIKUTNYA)) {
            stmt.setDate(1, Date.valueOf(tanggalAntrean));
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 1;
            }
        }
    }

    private int insertPesanan(
            Connection connection,
            Pesanan pesanan,
            int nomorAntrean,
            LocalDate tanggalAntrean) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(
                SQL_INSERT_PESANAN, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, pesanan.getKasir().getIdPengguna());
            stmt.setInt(2, nomorAntrean);
            stmt.setDate(3, Date.valueOf(tanggalAntrean));
            stmt.setString(4, pesanan.getTipe().name().toLowerCase(Locale.ROOT));
            if (pesanan.getNomorMeja() == null) {
                stmt.setNull(5, Types.VARCHAR);
            } else {
                stmt.setString(5, pesanan.getNomorMeja());
            }
            stmt.setTimestamp(6, Timestamp.valueOf(pesanan.getWaktuPesan()));
            if (pesanan.getCatatan() == null) {
                stmt.setNull(7, Types.VARCHAR);
            } else {
                stmt.setString(7, pesanan.getCatatan());
            }
            if (stmt.executeUpdate() != 1) {
                throw new IllegalStateException("Gagal menyimpan data pesanan.");
            }
            return ambilGeneratedKey(stmt, "ID pesanan");
        }
    }

    private void insertDetailPesanan(
            Connection connection,
            int idPesanan,
            Pesanan pesanan) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(SQL_INSERT_DETAIL)) {
            for (DetailPesanan detail : pesanan.getDetail()) {
                stmt.setInt(1, idPesanan);
                stmt.setInt(2, detail.getMenu().getIdMenu());
                stmt.setInt(3, detail.getJumlah());
                stmt.setBigDecimal(4, detail.getHargaSatuan());
                if (detail.getCatatan() == null) {
                    stmt.setNull(5, Types.VARCHAR);
                } else {
                    stmt.setString(5, detail.getCatatan());
                }
                if (stmt.executeUpdate() != 1) {
                    throw new IllegalStateException(
                            "Gagal menyimpan detail pesanan untuk menu: "
                                    + detail.getMenu().getNama());
                }
            }
        }
    }

    private void kurangiStokMenu(Connection connection, Pesanan pesanan) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(SQL_KURANGI_STOK)) {
            for (DetailPesanan detail : pesanan.getDetail()) {
                stmt.setInt(1, detail.getJumlah());
                stmt.setInt(2, detail.getMenu().getIdMenu());
                stmt.setInt(3, detail.getJumlah());
                if (stmt.executeUpdate() != 1) {
                    throw new IllegalStateException(
                            "Stok menu tidak mencukupi saat menyimpan pembayaran: "
                                    + detail.getMenu().getNama());
                }
            }
        }
    }

    private int insertPembayaran(
            Connection connection,
            int idPesanan,
            Pembayaran pembayaran,
            LocalDateTime waktuBayar) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(
                SQL_INSERT_PEMBAYARAN, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, idPesanan);
            stmt.setString(2, pembayaran.getNamaMetode().toLowerCase(Locale.ROOT));
            stmt.setBigDecimal(3, pembayaran.getSubtotal());
            stmt.setBigDecimal(4, pembayaran.getDiskonPersen());
            stmt.setBigDecimal(5, pembayaran.getDiskonNominal());
            stmt.setBigDecimal(6, pembayaran.getPajak());
            stmt.setBigDecimal(7, pembayaran.getServiceCharge());
            stmt.setBigDecimal(8, pembayaran.getTotalTagihan());
            setNullableDecimal(stmt, 9, pembayaran.getUangDiterima());
            setNullableDecimal(stmt, 10, pembayaran.getKembalian());
            if (pembayaran.getKodeReferensi() == null) {
                stmt.setNull(11, Types.VARCHAR);
            } else {
                stmt.setString(11, pembayaran.getKodeReferensi());
            }
            stmt.setTimestamp(12, Timestamp.valueOf(waktuBayar));
            if (stmt.executeUpdate() != 1) {
                throw new IllegalStateException("Gagal menyimpan data pembayaran.");
            }
            return ambilGeneratedKey(stmt, "ID pembayaran");
        }
    }

    private static void setNullableDecimal(
            PreparedStatement stmt, int index, BigDecimal nilai) throws SQLException {
        if (nilai == null) {
            stmt.setNull(index, Types.DECIMAL);
        } else {
            stmt.setBigDecimal(index, nilai);
        }
    }

    private static int ambilGeneratedKey(PreparedStatement stmt, String label)
            throws SQLException {
        try (ResultSet keys = stmt.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        throw new IllegalStateException(label + " tidak dihasilkan oleh database.");
    }

    private static void rollbackDenganAman(Connection connection, Exception penyebab) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            penyebab.addSuppressed(rollbackError);
        }
    }

    private static void pulihkanAutoCommit(Connection connection) {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Jangan menutupi exception utama saat koneksi sedang ditutup/bermasalah.
        }
    }
}
