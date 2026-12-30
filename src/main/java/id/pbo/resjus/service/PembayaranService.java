package id.pbo.resjus.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Pembayaran;
import id.pbo.resjus.model.PembayaranNonTunai;
import id.pbo.resjus.model.PembayaranTunai;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.model.TipePesanan;
import id.pbo.resjus.repository.PembayaranRepository;
import id.pbo.resjus.repository.PembayaranRepository.HasilSimpan;

public class PembayaranService {
    private final PembayaranRepository repository;

    public PembayaranService(PembayaranRepository repository) {
        this.repository = Objects.requireNonNull(
                repository, "Repository pembayaran tidak boleh null.");
    }

    /**
     * Memproses pembayaran secara polimorfik ({@link PembayaranTunai} atau
     * {@link PembayaranNonTunai}). Data pesanan, detail pesanan, pembayaran,
     * dan pengurangan stok baru dicatat setelah konfirmasi pembayaran berhasil.
     * Jika pembayaran gagal atau penyimpanan DB gagal, pesanan tetap DRAFT
     * dan stok di memori tidak berubah.
     */
    public Pembayaran prosesPembayaran(
            Pesanan pesanan,
            Pembayaran pembayaran,
            BigDecimal persentaseDiskon,
            BigDecimal pajak,
            BigDecimal serviceCharge) {

        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        Objects.requireNonNull(pembayaran, "Objek pembayaran tidak boleh null.");
        if (!pesanan.getKasir().isAktif()) {
            throw new SecurityException(
                    "Akun Kasir tidak aktif dan tidak dapat memproses pembayaran.");
        }
        if (pesanan.getStatus() != StatusPesanan.DRAFT) {
            throw new IllegalStateException(
                    "Pembayaran hanya dapat diproses untuk pesanan DRAFT.");
        }

        validasiStokAgregat(pesanan);

        BigDecimal serviceBerlaku = pesanan.getTipe() == TipePesanan.TAKEAWAY
                ? BigDecimal.ZERO
                : defaultZero(serviceCharge);

        pembayaran.hitungTagihan(
                pesanan.hitungSubtotal(),
                defaultZero(persentaseDiskon),
                defaultZero(pajak),
                serviceBerlaku);

        if (!pembayaran.prosesPembayaran()) {
            throw new IllegalArgumentException(pesanGagalPembayaran(pembayaran));
        }

        HasilSimpan hasil;
        try {
            hasil = repository.simpan(pesanan, pembayaran);
        } catch (RuntimeException e) {
            pembayaran.tandaiGagal();
            throw e;
        }

        if (hasil.idPesanan() > 0) {
            pesanan.setIdPesanan(hasil.idPesanan());
        }
        if (hasil.idPembayaran() > 0) {
            pembayaran.setIdPembayaran(hasil.idPembayaran());
        }
        pesanan.setPembayaran(pembayaran);
        pesanan.mulaiDiproses(hasil.nomorAntrean(), hasil.tanggalAntrean());
        return pembayaran;
    }

    private static void validasiStokAgregat(Pesanan pesanan) {
        Map<Integer, Integer> totalPerMenu = new HashMap<>();
        for (DetailPesanan detail : pesanan.getDetail()) {
            int idMenu = detail.getMenu().getIdMenu();
            int jumlahBaru = totalPerMenu.getOrDefault(idMenu, 0) + detail.getJumlah();
            if (!detail.getMenu().stokCukup(jumlahBaru)) {
                throw new IllegalArgumentException(
                        "Stok menu tidak mencukupi: " + detail.getMenu().getNama());
            }
            totalPerMenu.put(idMenu, jumlahBaru);
        }
    }

    private static String pesanGagalPembayaran(Pembayaran pembayaran) {
        if (pembayaran instanceof PembayaranTunai tunai) {
            if (tunai.getUangDiterima() == null
                    || tunai.getUangDiterima().compareTo(BigDecimal.ZERO) < 0) {
                return "Uang diterima tidak boleh kosong atau negatif.";
            }
            return "Uang diterima kurang dari total tagihan.";
        }
        if (pembayaran instanceof PembayaranNonTunai) {
            return "Pembayaran non-tunai belum dikonfirmasi oleh kasir.";
        }
        return "Pembayaran tidak dapat diproses.";
    }

    private static BigDecimal defaultZero(BigDecimal nilai) {
        return nilai == null ? BigDecimal.ZERO : nilai;
    }
}
