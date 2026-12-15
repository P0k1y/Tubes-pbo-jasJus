package id.pbo.resjus.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LaporanTransaksi {
    private final String nomorPesanan;
    private final LocalDateTime tanggal;
    private final BigDecimal total;
    private final String statusPembayaran;

    public LaporanTransaksi(String nomorPesanan, LocalDateTime tanggal, BigDecimal total, String statusPembayaran) {

        if (nomorPesanan == null || nomorPesanan.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor pesanan wajib diisi.");
        }

        if (nomorPesanan == null || nomorPesanan.trim().isEmpty()) {
            throw new IllegalArgumentException("Tanggal transaksi wajib diisi.");
        }

        if (total == null || total.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Total transaksi tidak valid.");
        }

        if (statusPembayaran == null || statusPembayaran.trim().isEmpty()) {
            throw new IllegalArgumentException("Status pembayaran wajib diisi.");
        }

        this.nomorPesanan = nomorPesanan;
        this.tanggal = tanggal;
        this.total = total;
        this.statusPembayaran = statusPembayaran;
    }

    public String getNomorPesanan() {
        return nomorPesanan;
    }

    public LocalDateTime getTanggal() {
        return tanggal;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getStatusPembayaran() {
        return statusPembayaran;
    }
}
