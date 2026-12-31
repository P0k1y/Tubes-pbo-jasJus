package id.pbo.resjus.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import id.pbo.resjus.model.DetailPesanan;
import id.pbo.resjus.model.Pembayaran;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPembayaran;

public class PembayaranRepositoryMemori implements PembayaranRepository {
    private final List<Pembayaran> dataPembayaran = new ArrayList<>();
    private final List<Pesanan> dataPesanan = new ArrayList<>();
    private final Map<LocalDate, Integer> antreanPerHari = new HashMap<>();
    private int idPesananBerikutnya = 0;
    private int idPembayaranBerikutnya = 0;

    @Override
    public HasilSimpan simpan(Pesanan pesanan, Pembayaran pembayaran) {
        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        Objects.requireNonNull(pembayaran, "Pembayaran tidak boleh null.");
        if (!pembayaran.isBerhasil() || pembayaran.getStatus() != StatusPembayaran.LUNAS) {
            throw new IllegalStateException(
                    "Hanya pembayaran berstatus LUNAS yang dapat disimpan.");
        }

        // Validasi stok agregat per menu sebelum mencatat transaksi.
        Map<Integer, Integer> kebutuhanPerMenu = new HashMap<>();
        for (DetailPesanan detail : pesanan.getDetail()) {
            int idMenu = detail.getMenu().getIdMenu();
            int totalJumlah = kebutuhanPerMenu.getOrDefault(idMenu, 0) + detail.getJumlah();
            if (!detail.getMenu().stokCukup(totalJumlah)) {
                throw new IllegalStateException(
                        "Stok menu tidak mencukupi: " + detail.getMenu().getNama());
            }
            kebutuhanPerMenu.put(idMenu, totalJumlah);
        }

        LocalDateTime waktuBayar = (pembayaran.getWaktuBayar() != null
                ? pembayaran.getWaktuBayar()
                : LocalDateTime.now()).truncatedTo(ChronoUnit.MICROS);
        LocalDate tanggalAntrean = waktuBayar.toLocalDate();
        int nomorAntrean = antreanPerHari.getOrDefault(tanggalAntrean, 0) + 1;
        antreanPerHari.put(tanggalAntrean, nomorAntrean);

        int idPesanan = pesanan.getIdPesanan() > 0
                ? pesanan.getIdPesanan()
                : ++idPesananBerikutnya;
        if (idPesanan > idPesananBerikutnya) {
            idPesananBerikutnya = idPesanan;
        }
        int idPembayaran = ++idPembayaranBerikutnya;

        dataPesanan.add(pesanan);
        dataPembayaran.add(pembayaran);

        return new HasilSimpan(idPesanan, idPembayaran, nomorAntrean, tanggalAntrean);
    }

    public List<Pembayaran> semuaPembayaran() {
        return Collections.unmodifiableList(dataPembayaran);
    }

    public List<Pesanan> semuaPesanan() {
        return Collections.unmodifiableList(dataPesanan);
    }
}
