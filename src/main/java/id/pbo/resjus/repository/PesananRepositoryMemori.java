package id.pbo.resjus.repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;

public class PesananRepositoryMemori implements PesananRepository {
    private final List<Pesanan> data = new ArrayList<>();
    private final PembayaranRepositoryMemori sumberPembayaran;

    public PesananRepositoryMemori() {
        this(null);
    }

    public PesananRepositoryMemori(PembayaranRepositoryMemori sumberPembayaran) {
        this.sumberPembayaran = sumberPembayaran;
    }

    public void tambah(Pesanan pesanan) {
        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        data.add(pesanan);
    }

    @Override
    public List<Pesanan> cariAntreanAktif() {
        List<Pesanan> sumber = sumberPembayaran != null
                ? sumberPembayaran.semuaPesanan()
                : data;

        return sumber.stream()
                .filter(p -> p.getStatus() == StatusPesanan.DIPROSES
                        || p.getStatus() == StatusPesanan.SIAP)
                .sorted(Comparator
                        .comparing(Pesanan::getTanggalAntrean,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Pesanan::getNomorAntrean,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public void perbaruiStatus(int idPesanan, StatusPesanan statusBaru, Integer idKoki) {
        Pesanan target = cariBerdasarkanId(idPesanan);
        if (target == null) {
            throw new IllegalArgumentException(
                    "Pesanan dengan ID " + idPesanan + " tidak ditemukan.");
        }
        if (statusBaru == StatusPesanan.SIAP) {
            if (target.getStatus() != StatusPesanan.DIPROSES) {
                throw new IllegalStateException(
                        "Hanya pesanan DIPROSES yang dapat ditandai SIAP.");
            }
            target.tandaiSiap();
        } else if (statusBaru == StatusPesanan.SELESAI) {
            if (target.getStatus() != StatusPesanan.SIAP) {
                throw new IllegalStateException(
                        "Hanya pesanan SIAP yang dapat diserahkan (SELESAI).");
            }
            target.tandaiSelesai();
        } else {
            throw new IllegalArgumentException(
                    "Perubahan status antrean tidak valid: " + statusBaru);
        }
    }

    private Pesanan cariBerdasarkanId(int idPesanan) {
        List<Pesanan> sumber = sumberPembayaran != null
                ? sumberPembayaran.semuaPesanan()
                : data;
        return sumber.stream()
                .filter(p -> p.getIdPesanan() == idPesanan)
                .findFirst()
                .orElse(null);
    }
}
