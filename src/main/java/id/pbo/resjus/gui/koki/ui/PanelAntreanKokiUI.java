package id.pbo.resjus.gui.koki.ui;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.Koki;
import id.pbo.resjus.model.Pesanan;
import id.pbo.resjus.model.StatusPesanan;
import id.pbo.resjus.service.AntreanService;

/**
 * Halaman antrean dapur yang menampilkan pesanan aktif dari AntreanService.
 */
public class PanelAntreanKokiUI extends JPanel {

    private final AntreanService antreanService;
    private final Koki kokiAktif;
    private final List<Pesanan> daftarAntrean;
    private final PanelDaftarAntreanKokiUI panelDaftarAntrean;
    private final PanelDetailPesananKokiUI panelDetailPesanan;

    private Pesanan pesananTerpilih;
    private boolean dalamModeError;
    private boolean sedangMemproses;
    private volatile CountDownLatch workerLatch;

    /**
     * Constructor tanpa service hanya dipakai untuk meninjau komponen UI.
     * Halaman ini mulai dalam keadaan kosong dan tidak menggunakan data contoh.
     */
    public PanelAntreanKokiUI() {
        this(null, null);
    }

    public PanelAntreanKokiUI(AntreanService antreanService, Koki kokiAktif) {
        this.antreanService = antreanService;
        this.kokiAktif = kokiAktif;
        this.daftarAntrean = new ArrayList<>();

        if ((antreanService == null) != (kokiAktif == null)) {
            throw new IllegalArgumentException(
                    "AntreanService dan Koki aktif harus diberikan bersama.");
        }

        setLayout(new BorderLayout());
        setBackground(ResJusTheme.WORKSPACE_BG);
        setName("panelAntreanKoki");

        panelDaftarAntrean = new PanelDaftarAntreanKokiUI(this::pilihPesanan);
        panelDetailPesanan = new PanelDetailPesananKokiUI(this::tandaiPesananTerpilihSiap);

        JPanel gridUtama = new JPanel(new GridBagLayout());
        gridUtama.setOpaque(false);

        GridBagConstraints gbcKiri = new GridBagConstraints();
        gbcKiri.gridx = 0;
        gbcKiri.gridy = 0;
        gbcKiri.weightx = 0.64;
        gbcKiri.weighty = 1.0;
        gbcKiri.fill = GridBagConstraints.BOTH;
        gbcKiri.insets = new Insets(0, 0, 0, ResJusTheme.SPACE_16);
        gridUtama.add(panelDaftarAntrean, gbcKiri);

        GridBagConstraints gbcKanan = new GridBagConstraints();
        gbcKanan.gridx = 1;
        gbcKanan.gridy = 0;
        gbcKanan.weightx = 0.36;
        gbcKanan.weighty = 1.0;
        gbcKanan.fill = GridBagConstraints.BOTH;
        gridUtama.add(panelDetailPesanan, gbcKanan);

        add(gridUtama, BorderLayout.CENTER);

        if (antreanService == null) {
            tampilkanAntreanKosong();
        } else {
            muatData();
        }
    }

    public void muatData() {
        pastikanEDT();
        if (sedangMemproses) {
            return;
        }
        if (antreanService == null) {
            tampilkanGagalMemuat(
                    "Antrean belum terhubung",
                    "AntreanService belum tersedia untuk halaman ini.",
                    null);
            return;
        }

        aturSedangMemproses(true);
        panelDaftarAntrean.tampilkanMemuat();
        if (daftarAntrean.isEmpty()) {
            panelDetailPesanan.tampilkanMemuat();
        }

        mulaiMuatAntrean(false, null, true);
    }

    private void mulaiMuatAntrean(
            boolean setelahTandaiSiap,
            String nomorAntrean,
            boolean operasiBaru) {
        if (operasiBaru) {
            workerLatch = new CountDownLatch(1);
        }
        SwingWorker<List<Pesanan>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Pesanan> doInBackground() {
                return antreanService.daftarAntrean();
            }

            @Override
            protected void done() {
                try {
                    terapkanDaftar(get());
                    if (setelahTandaiSiap) {
                        panelDetailPesanan.tampilkanStatusAksi(
                                "Pesanan #" + nomorAntrean
                                        + " berhasil ditandai SIAP dan antrean telah dimuat ulang.",
                                true);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    tanganiGagalMuatAntrean(
                            setelahTandaiSiap,
                            nomorAntrean,
                            "Pemuatan antrean dibatalkan.");
                } catch (ExecutionException e) {
                    tanganiGagalMuatAntrean(
                            setelahTandaiSiap,
                            nomorAntrean,
                            pesanAkar(e));
                } catch (RuntimeException e) {
                    tanganiGagalMuatAntrean(
                            setelahTandaiSiap,
                            nomorAntrean,
                            "Gagal menampilkan antrean: " + pesanAkar(e));
                } finally {
                    aturSedangMemproses(false);
                    tandaiWorkerSelesai();
                }
            }
        };
        worker.execute();
    }

    private void tanganiGagalMuatAntrean(
            boolean setelahTandaiSiap,
            String nomorAntrean,
            String detailError) {
        String pesanError = setelahTandaiSiap
                ? "Pesanan #" + nomorAntrean
                        + " berhasil ditandai SIAP, tetapi antrean gagal dimuat ulang: " + detailError
                : "Gagal memuat antrean: " + detailError;
        tampilkanGagalMemuat(
                "Antrean gagal dimuat",
                pesanError,
                this::muatData);
        if (setelahTandaiSiap) {
            panelDetailPesanan.tampilkanStatusAksi(
                    "Status SIAP pesanan #" + nomorAntrean
                            + " sudah tersimpan. Coba muat ulang antrean.",
                    true);
        }
    }

    public void muatAntrean(List<Pesanan> dataBaru) {
        pastikanEDT();
        if (dataBaru == null) {
            throw new IllegalArgumentException("Data antrean tidak boleh null.");
        }

        Integer idTerpilihSebelumnya = pesananTerpilih == null
                ? null
                : pesananTerpilih.getIdPesanan();
        List<Pesanan> antreanTervalidasi = new ArrayList<>();
        Set<Integer> idPesananUnik = new HashSet<>();

        for (Pesanan pesanan : dataBaru) {
            if (pesanan == null || !statusAntreanAktif(pesanan)) {
                continue;
            }
            if (!idPesananUnik.add(pesanan.getIdPesanan())) {
                throw new IllegalArgumentException(
                        "ID pesanan duplikat dalam daftar antrean aktif: " + pesanan.getIdPesanan());
            }
            antreanTervalidasi.add(pesanan);
        }

        dalamModeError = false;
        daftarAntrean.clear();
        daftarAntrean.addAll(antreanTervalidasi);

        Pesanan kandidatTerpilih = idTerpilihSebelumnya == null
                ? null
                : cariPesananById(idTerpilihSebelumnya);
        if (kandidatTerpilih == null && !daftarAntrean.isEmpty()) {
            kandidatTerpilih = daftarAntrean.get(0);
        }

        pesananTerpilih = kandidatTerpilih;
        Integer idTerpilih = kandidatTerpilih == null ? null : kandidatTerpilih.getIdPesanan();
        panelDaftarAntrean.setDaftarPesanan(daftarAntrean, idTerpilih);
        if (kandidatTerpilih == null) {
            panelDetailPesanan.tampilkanKosong();
        } else {
            panelDetailPesanan.tampilkanPesanan(kandidatTerpilih);
        }
    }

    public void pilihPesanan(String nomorAntrean) {
        pastikanEDT();
        for (Pesanan pesanan : daftarAntrean) {
            if (nomorAntreanTampilan(pesanan).equals(nomorAntrean)) {
                pilihPesanan(pesanan);
                return;
            }
        }
    }

    public void pilihPesanan(Pesanan pesanan) {
        pastikanEDT();
        if (dalamModeError || sedangMemproses || pesanan == null) {
            return;
        }
        Pesanan terverifikasi = cariPesananById(pesanan.getIdPesanan());
        if (terverifikasi == null) {
            return;
        }
        pesananTerpilih = terverifikasi;
        panelDaftarAntrean.perbaruiPilihanDanStatus(terverifikasi.getIdPesanan());
        panelDetailPesanan.tampilkanPesanan(terverifikasi);
    }

    public void tandaiPesananTerpilihSiap() {
        pastikanEDT();
        if (sedangMemproses || dalamModeError || antreanService == null
                || kokiAktif == null || pesananTerpilih == null
                || pesananTerpilih.getStatus() != StatusPesanan.DIPROSES) {
            return;
        }

        Pesanan pesananUntukDiubah = pesananTerpilih;
        String nomorAntrean = nomorAntreanTampilan(pesananUntukDiubah);
        aturSedangMemproses(true);
        panelDetailPesanan.tampilkanStatusAksi("Menyimpan status pesanan...", false);

        workerLatch = new CountDownLatch(1);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                antreanService.tandaiSiap(pesananUntukDiubah, kokiAktif);
                return null;
            }

            @Override
            protected void done() {
                boolean berhasilDisimpan = false;
                try {
                    get();
                    berhasilDisimpan = true;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    panelDetailPesanan.tampilkanStatusAksi(
                            "Penyimpanan status dibatalkan.",
                            false);
                } catch (ExecutionException e) {
                    panelDetailPesanan.tampilkanStatusAksi(
                            "Gagal menandai siap: " + pesanAkar(e),
                            false);
                } catch (RuntimeException e) {
                    panelDetailPesanan.tampilkanStatusAksi(
                            "Gagal menandai siap: " + pesanAkar(e),
                            false);
                }
                if (!berhasilDisimpan) {
                    aturSedangMemproses(false);
                    tandaiWorkerSelesai();
                    return;
                }

                panelDetailPesanan.tampilkanStatusAksi(
                        "Status SIAP tersimpan. Memuat ulang antrean...",
                        true);
                panelDaftarAntrean.tampilkanMemuat();
                mulaiMuatAntrean(true, nomorAntrean, false);
            }
        };
        worker.execute();
    }

    public void tampilkanAntreanKosong() {
        pastikanEDT();
        pesananTerpilih = null;
        muatAntrean(Collections.emptyList());
    }

    public void tampilkanGagalMemuat() {
        tampilkanGagalMemuat(
                "Antrean gagal dimuat",
                "Muat ulang untuk melihat pesanan yang sedang diproses atau siap.",
                antreanService == null ? null : this::muatData);
    }

    private void tampilkanGagalMemuat(String judul, String deskripsi, Runnable onRetry) {
        pastikanEDT();
        daftarAntrean.clear();
        pesananTerpilih = null;
        dalamModeError = true;
        panelDaftarAntrean.tampilkanGagalMemuat(judul, deskripsi, onRetry);
        panelDetailPesanan.tampilkanBelumTersedia();
    }

    public void tampilkanMemuat() {
        pastikanEDT();
        panelDaftarAntrean.tampilkanMemuat();
        panelDetailPesanan.tampilkanMemuat();
    }

    private void terapkanDaftar(List<Pesanan> hasil) {
        if (hasil == null) {
            throw new IllegalStateException("AntreanService mengembalikan daftar antrean null.");
        }
        muatAntrean(hasil);
    }

    private void aturSedangMemproses(boolean sedangMemproses) {
        this.sedangMemproses = sedangMemproses;
        panelDetailPesanan.setOperasiBerlangsung(sedangMemproses);
    }

    private void tandaiWorkerSelesai() {
        CountDownLatch latch = workerLatch;
        if (latch != null) {
            latch.countDown();
        }
    }

    private Pesanan cariPesananById(int idPesanan) {
        for (Pesanan pesanan : daftarAntrean) {
            if (pesanan.getIdPesanan() == idPesanan) {
                return pesanan;
            }
        }
        return null;
    }

    private static boolean statusAntreanAktif(Pesanan pesanan) {
        return pesanan.getStatus() == StatusPesanan.DIPROSES
                || pesanan.getStatus() == StatusPesanan.SIAP;
    }

    static String nomorAntreanTampilan(Pesanan pesanan) {
        Integer nomorAntrean = pesanan.getNomorAntrean();
        return nomorAntrean == null
                ? "-"
                : String.format(java.util.Locale.ROOT, "%03d", nomorAntrean);
    }

    private static String pesanAkar(Exception exception) {
        Throwable cause = exception instanceof ExecutionException
                ? exception.getCause()
                : exception;
        return cause != null && cause.getMessage() != null
                ? cause.getMessage()
                : exception.getMessage();
    }

    private static void pastikanEDT() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Komponen UI Koki hanya boleh diperbarui pada EDT.");
        }
    }

    public List<Pesanan> getDaftarAntrean() {
        return Collections.unmodifiableList(daftarAntrean);
    }

    public Pesanan getPesananTerpilih() {
        return pesananTerpilih;
    }

    public PanelDaftarAntreanKokiUI getPanelDaftarAntrean() {
        return panelDaftarAntrean;
    }

    public PanelDetailPesananKokiUI getPanelDetailPesanan() {
        return panelDetailPesanan;
    }

    public boolean isDalamModeError() {
        return dalamModeError;
    }

    public boolean isSedangMemproses() {
        return sedangMemproses;
    }

    void tungguWorkerSelesai() throws InterruptedException {
        CountDownLatch latch = workerLatch;
        if (latch != null) {
            latch.await();
        }
    }

    static JPanel wrapScrollableWidth(java.awt.Component child) {
        JPanel wrapper = new ScrollableWidthPanel();
        wrapper.setOpaque(false);
        wrapper.add(child, BorderLayout.NORTH);
        return wrapper;
    }

    private static final class ScrollableWidthPanel extends JPanel implements javax.swing.Scrollable {

        private ScrollableWidthPanel() {
            super(new BorderLayout());
        }

        @Override
        public java.awt.Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(
                java.awt.Rectangle visibleRect,
                int orientation,
                int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(
                java.awt.Rectangle visibleRect,
                int orientation,
                int direction) {
            return 48;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
