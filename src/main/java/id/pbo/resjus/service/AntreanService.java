package id.pbo.resjus.service;

import java.util.List;
import java.util.Objects;

import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.repository.PesananRepository;

/**
 * Mengelola alur status antrean dapur: DIPROSES -> SIAP (Koki) -> SELESAI (Kasir).
 */
public class AntreanService {
    private final PesananRepository repository;

    public AntreanService(PesananRepository repository) {
        this.repository = Objects.requireNonNull(
                repository, "Repository pesanan tidak boleh null.");
    }

    public List<Pesanan> daftarAntrean() {
        return repository.cariAntreanAktif();
    }

    public void tandaiSiap(Pesanan pesanan, Koki koki) {
        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        if (pesanan.getStatus() != StatusPesanan.DIPROSES) {
            throw new IllegalStateException(
                    "Hanya pesanan berstatus DIPROSES yang dapat ditandai SIAP.");
        }
        Integer idKoki = koki != null && koki.getIdPengguna() > 0
                ? koki.getIdPengguna()
                : null;
        repository.perbaruiStatus(pesanan.getIdPesanan(), StatusPesanan.SIAP, idKoki);
        pesanan.tandaiSiap();
    }

    public void serahkanPesanan(Pesanan pesanan) {
        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        if (pesanan.getStatus() != StatusPesanan.SIAP) {
            throw new IllegalStateException(
                    "Hanya pesanan berstatus SIAP yang dapat diserahkan.");
        }
        repository.perbaruiStatus(pesanan.getIdPesanan(), StatusPesanan.SELESAI, null);
        pesanan.tandaiSelesai();
    }
}
