package id.pbo.resjus.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Implementasi pembayaran tunai.
 * Kasir memasukkan nominal uang diterima dan sistem menghitung kembalian.
 */
public class PembayaranTunai extends Pembayaran {
    private final BigDecimal uangDiterima;
    private BigDecimal kembalian;

    public PembayaranTunai(BigDecimal uangDiterima) {
        super();
        this.uangDiterima = uangDiterima;
    }

    public PembayaranTunai(
            int idPembayaran,
            BigDecimal subtotal,
            BigDecimal diskonPersen,
            BigDecimal pajak,
            BigDecimal serviceCharge,
            BigDecimal uangDiterima,
            BigDecimal kembalian,
            LocalDateTime waktuBayar,
            StatusPembayaran status,
            boolean berhasil) {
        super(idPembayaran, subtotal, diskonPersen, pajak, serviceCharge,
                waktuBayar, status, berhasil);
        this.uangDiterima = uangDiterima;
        this.kembalian = kembalian;
    }

    public BigDecimal hitungKembalian() {
        pastikanTagihanDihitung();
        if (uangDiterima == null || uangDiterima.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Uang diterima tidak boleh kosong atau negatif.");
        }
        if (uangDiterima.compareTo(totalTagihan) < 0) {
            throw new IllegalArgumentException(
                    "Uang diterima kurang dari total tagihan.");
        }
        return uangDiterima.subtract(totalTagihan);
    }

    @Override
    public boolean prosesPembayaran() {
        pastikanTagihanDihitung();
        if (uangDiterima == null
                || uangDiterima.compareTo(BigDecimal.ZERO) < 0
                || uangDiterima.compareTo(totalTagihan) < 0) {
            this.kembalian = null;
            tandaiGagal();
            return false;
        }
        this.kembalian = uangDiterima.subtract(totalTagihan);
        tandaiLunas();
        return true;
    }

    @Override
    public String getNamaMetode() {
        return MetodePembayaran.TUNAI.name();
    }

    @Override
    public BigDecimal getUangDiterima() {
        return uangDiterima;
    }

    @Override
    public BigDecimal getKembalian() {
        return kembalian;
    }
}
