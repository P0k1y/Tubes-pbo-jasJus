package id.pbo.resjus.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Class abstrak dasar untuk seluruh metode pembayaran ResJus.
 * Turunan: {@link PembayaranTunai} dan {@link PembayaranNonTunai}.
 */
public abstract class Pembayaran {

    protected int idPembayaran;
    protected BigDecimal subtotal;
    protected BigDecimal diskonPersen;
    protected BigDecimal diskonNominal;
    protected BigDecimal pajak;
    protected BigDecimal serviceCharge;
    protected BigDecimal totalTagihan;
    protected LocalDateTime waktuBayar;
    protected StatusPembayaran status;
    protected boolean berhasil;

    protected Pembayaran() {
        this.status = StatusPembayaran.MENUNGGU;
        this.berhasil = false;
    }

    protected Pembayaran(
            int idPembayaran,
            BigDecimal subtotal,
            BigDecimal diskonPersen,
            BigDecimal pajak,
            BigDecimal serviceCharge,
            LocalDateTime waktuBayar,
            StatusPembayaran status,
            boolean berhasil) {

        if (idPembayaran < 0) {
            throw new IllegalArgumentException(
                    "ID pembayaran tidak boleh negatif.");
        }

        this.idPembayaran = idPembayaran;
        hitungTagihan(subtotal, diskonPersen, pajak, serviceCharge);

        this.waktuBayar = ValidasiKolomDatabase.normalisasiDatetime6(waktuBayar);

        this.status = status == null
                ? StatusPembayaran.MENUNGGU
                : status;

        this.berhasil = berhasil;
    }

    /**
     * Menghitung diskon nominal dan total tagihan dari komponen biaya.
     */
    public void hitungTagihan(
            BigDecimal subtotal,
            BigDecimal diskonPersen,
            BigDecimal pajak,
            BigDecimal serviceCharge) {

        BigDecimal sub = ValidasiKolomDatabase.normalisasiDecimal(
                validasiTidakNegatif(subtotal, "Subtotal"),
                12, 2, "Subtotal");

        BigDecimal persen = ValidasiKolomDatabase.normalisasiDecimal(
                diskonPersen == null ? BigDecimal.ZERO : diskonPersen,
                5, 2, "Persentase diskon");

        if (persen.compareTo(BigDecimal.ZERO) < 0
                || persen.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(
                    "Diskon harus berada pada rentang 0 sampai 100 persen.");
        }

        BigDecimal pjk = ValidasiKolomDatabase.normalisasiDecimal(
                pajak == null
                        ? BigDecimal.ZERO
                        : validasiTidakNegatif(pajak, "Pajak"),
                12, 2, "Pajak");

        BigDecimal svc = ValidasiKolomDatabase.normalisasiDecimal(
                serviceCharge == null
                        ? BigDecimal.ZERO
                        : validasiTidakNegatif(
                                serviceCharge, "Service charge"),
                12, 2, "Service charge");

        BigDecimal diskonNominalBaru = ValidasiKolomDatabase.normalisasiDecimal(
                sub.multiply(persen).divide(
                        BigDecimal.valueOf(100),
                        2,
                        RoundingMode.HALF_UP),
                12, 2, "Nominal diskon");

        BigDecimal totalTagihanBaru = ValidasiKolomDatabase.normalisasiDecimal(
                sub.subtract(diskonNominalBaru)
                        .add(pjk)
                        .add(svc),
                12, 2, "Total tagihan");

        this.subtotal = sub;
        this.diskonPersen = persen;
        this.diskonNominal = diskonNominalBaru;
        this.pajak = pjk;
        this.serviceCharge = svc;
        this.totalTagihan = totalTagihanBaru;
    }

    public abstract boolean prosesPembayaran();

    public abstract String getNamaMetode();

    public void tandaiGagal() {
        this.berhasil = false;
        this.status = StatusPembayaran.GAGAL;
    }

    public void tandaiDibatalkan() {
        this.berhasil = false;
        this.status = StatusPembayaran.DIBATALKAN;
    }

    protected void tandaiLunas() {
        this.berhasil = true;
        this.status = StatusPembayaran.LUNAS;

        if (this.waktuBayar == null) {
            this.waktuBayar = ValidasiKolomDatabase.normalisasiDatetime6(
                    LocalDateTime.now());
        }
    }

    protected void pastikanTagihanDihitung() {
        if (this.totalTagihan == null) {
            throw new IllegalStateException(
                    "Tagihan belum dihitung. Panggil hitungTagihan() terlebih dahulu.");
        }
    }

    protected static BigDecimal validasiTidakNegatif(
            BigDecimal nilai,
            String nama) {

        if (nilai == null || nilai.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    nama + " tidak boleh kosong atau negatif.");
        }

        return nilai;
    }

    public int getIdPembayaran() {
        return idPembayaran;
    }

    public void setIdPembayaran(int idPembayaran) {
        if (idPembayaran <= 0) {
            throw new IllegalArgumentException(
                    "ID pembayaran harus lebih dari 0.");
        }

        this.idPembayaran = idPembayaran;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiskonPersen() {
        return diskonPersen;
    }

    public BigDecimal getDiskonNominal() {
        return diskonNominal;
    }

    public BigDecimal getDiskon() {
        return diskonNominal;
    }

    public BigDecimal getPajak() {
        return pajak;
    }

    public BigDecimal getServiceCharge() {
        return serviceCharge;
    }

    public BigDecimal getTotalTagihan() {
        return totalTagihan;
    }

    public BigDecimal getTotal() {
        return totalTagihan;
    }

    public BigDecimal getUangDiterima() {
        return null;
    }

    public BigDecimal getKembalian() {
        return null;
    }

    public String getKodeReferensi() {
        return null;
    }

    public LocalDateTime getWaktuBayar() {
        return waktuBayar;
    }

    public void setWaktuBayar(LocalDateTime waktuBayar) {
        this.waktuBayar = ValidasiKolomDatabase.normalisasiDatetime6(waktuBayar);
    }

    public StatusPembayaran getStatus() {
        return status;
    }

    public boolean isBerhasil() {
        return berhasil;
    }
}