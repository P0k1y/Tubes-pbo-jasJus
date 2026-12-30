package id.pbo.resjus.service;

import java.util.List;
import java.util.Objects;

import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.repository.PesananRepository;

/**
 * Mengelola alur status antrean dapur dengan otorisasi peran di lapisan service:
 * - DIPROSES -> SIAP    : hanya Koki aktif
 * - SIAP     -> SELESAI : hanya Kasir aktif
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

    public void tandaiSiap(Pesanan pesanan, Pengguna pengguna) {
        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        if (!(pengguna instanceof Koki koki) || !pengguna.isAktif()) {
            throw new SecurityException(
                    "Hanya akun Koki aktif yang dapat menandai pesanan SIAP.");
        }
        if (pesanan.getStatus() != StatusPesanan.DIPROSES) {
            throw new IllegalStateException(
                    "Hanya pesanan berstatus DIPROSES yang dapat ditandai SIAP.");
        }
        Integer idKoki = koki.getIdPengguna() > 0 ? koki.getIdPengguna() : null;
        repository.perbaruiStatus(pesanan.getIdPesanan(), StatusPesanan.SIAP, idKoki);
        // Hindari perubahan ganda jika repository memori memegang instance pesanan yang sama.
        if (pesanan.getStatus() != StatusPesanan.SIAP) {
            pesanan.tandaiSiap();
        }
    }

    public void serahkanPesanan(Pesanan pesanan, Pengguna pengguna) {
        Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        if (!(pengguna instanceof Kasir) || !pengguna.isAktif()) {
            throw new SecurityException(
                    "Hanya akun Kasir aktif yang dapat menyerahkan pesanan.");
        }
        if (pesanan.getStatus() != StatusPesanan.SIAP) {
            throw new IllegalStateException(
                    "Hanya pesanan berstatus SIAP yang dapat diserahkan.");
        }
        repository.perbaruiStatus(pesanan.getIdPesanan(), StatusPesanan.SELESAI, null);
        // Hindari perubahan ganda jika repository memori memegang instance pesanan yang sama.
        if (pesanan.getStatus() != StatusPesanan.SELESAI) {
            pesanan.tandaiSelesai();
        }
    }
}
