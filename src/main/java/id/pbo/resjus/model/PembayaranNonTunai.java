package id.pbo.resjus.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Implementasi pembayaran non-tunai (QRIS / Transfer).
 * Tidak ada integrasi payment gateway/API pihak ketiga:
 * kasir memeriksa pembayaran pelanggan secara manual lalu mengonfirmasi di sistem.
 */
public class PembayaranNonTunai extends Pembayaran {
    private final MetodePembayaran jenis;
    private final String kodeReferensi;
    private boolean dikonfirmasiKasir;

    public PembayaranNonTunai(
            MetodePembayaran jenis,
            String kodeReferensi,
            boolean dikonfirmasiKasir) {
        super();
        Objects.requireNonNull(jenis, "Jenis pembayaran non-tunai tidak boleh null.");
        if (jenis == MetodePembayaran.TUNAI) {
            throw new IllegalArgumentException(
                    "Jenis pembayaran non-tunai harus QRIS atau TRANSFER.");
        }
        this.jenis = jenis;
        this.kodeReferensi = normalisasiKodeReferensi(kodeReferensi);
        this.dikonfirmasiKasir = dikonfirmasiKasir;
    }

    public PembayaranNonTunai(
            int idPembayaran,
            MetodePembayaran jenis,
            BigDecimal subtotal,
            BigDecimal diskonPersen,
            BigDecimal pajak,
            BigDecimal serviceCharge,
            String kodeReferensi,
            boolean dikonfirmasiKasir,
            LocalDateTime waktuBayar,
            StatusPembayaran status,
            boolean berhasil) {
        super(idPembayaran, subtotal, diskonPersen, pajak, serviceCharge,
                waktuBayar, status, berhasil);
        Objects.requireNonNull(jenis, "Jenis pembayaran non-tunai tidak boleh null.");
        if (jenis == MetodePembayaran.TUNAI) {
            throw new IllegalArgumentException(
                    "Jenis pembayaran non-tunai harus QRIS atau TRANSFER.");
        }
        this.jenis = jenis;
        this.kodeReferensi = normalisasiKodeReferensi(kodeReferensi);
        this.dikonfirmasiKasir = dikonfirmasiKasir;
    }

    @Override
    public boolean prosesPembayaran() {
        pastikanTagihanDihitung();
        if (!dikonfirmasiKasir) {
            tandaiGagal();
            return false;
        }
        tandaiLunas();
        return true;
    }

    @Override
    public String getNamaMetode() {
        return jenis.name();
    }

    public MetodePembayaran getJenis() {
        return jenis;
    }

    @Override
    public String getKodeReferensi() {
        return kodeReferensi;
    }

    public boolean isDikonfirmasiKasir() {
        return dikonfirmasiKasir;
    }

    public void setDikonfirmasiKasir(boolean dikonfirmasiKasir) {
        this.dikonfirmasiKasir = dikonfirmasiKasir;
    }

    private static String normalisasiKodeReferensi(String kodeReferensi) {
        return kodeReferensi == null || kodeReferensi.isBlank()
                ? null
                : ValidasiKolomDatabase.validasiText(
                        kodeReferensi.trim(), "Kode referensi pembayaran");
    }
}
