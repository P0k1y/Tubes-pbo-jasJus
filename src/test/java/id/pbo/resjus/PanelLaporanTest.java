package id.pbo.resjus;

import id.pbo.resjus.gui.PanelLaporan;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.service.LaporanService;

import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PanelLaporanTest {

    private PanelLaporan buatPanel(
            RepositoryLaporanPalsu repository) throws Exception {

        AtomicReference<PanelLaporan> hasil = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> hasil.set(new PanelLaporan(
                new LaporanService(repository))));

        PanelLaporan panel = hasil.get();
        tungguPemuatan(panel);
        return panel;
    }

    @Test
    void panelLaporanBerhasilDibuat() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();

        PanelLaporan panel = buatPanel(repository);

        assertNotNull(panel);
        assertEquals(1, repository.jumlahCariTransaksi);
        assertEquals(1, repository.jumlahHitungPendapatan);
        assertEquals(1, repository.jumlahCariMenuTerlaris);
    }

    @Test
    void muatLaporanMemanggilRepositoryKembali() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();

        PanelLaporan panel = buatPanel(repository);

        SwingUtilities.invokeAndWait(panel::muatLaporan);
        tungguPemuatan(panel);

        assertEquals(2, repository.jumlahCariTransaksi);
        assertEquals(2, repository.jumlahHitungPendapatan);
        assertEquals(2, repository.jumlahCariMenuTerlaris);
    }

    @Test
    void pemuatanAwalRepositoryBerjalanDiLuarEdt() throws Exception {
        AtomicReference<Boolean> dipanggilDiEdt = new AtomicReference<>(true);
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu() {
            @Override
            public List<LaporanTransaksi> cariTransaksi(
                    LocalDate tanggalAwal,
                    LocalDate tanggalAkhir) {
                dipanggilDiEdt.set(SwingUtilities.isEventDispatchThread());
                return super.cariTransaksi(tanggalAwal, tanggalAkhir);
            }
        };

        buatPanel(repository);

        assertFalse(dipanggilDiEdt.get());
    }

    @Test
    void panelLaporanDapatMemprosesDataKosong() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();

        repository.transaksi = List.of();
        repository.menuTerlaris = List.of();
        repository.pendapatan = BigDecimal.ZERO;

        PanelLaporan panel = assertDoesNotThrow(() -> buatPanel(repository));

        SwingUtilities.invokeAndWait(() -> {
            ContentStatePanel stateTx = findByName(panel, "stateTransaksi", ContentStatePanel.class);
            ContentStatePanel stateMenu = findByName(panel, "stateMenuTerlaris", ContentStatePanel.class);
            JLabel labelPendapatan = findByName(panel, "labelPendapatan", JLabel.class);
            JLabel labelJumlahLunas = findByName(panel, "labelJumlahLunas", JLabel.class);

            assertEquals(ContentStatePanel.State.EMPTY, stateTx.getState());
            assertEquals(ContentStatePanel.State.EMPTY, stateMenu.getState());
            assertTrue(labelPendapatan.getText().contains("0"));
            assertEquals("0 transaksi LUNAS", labelJumlahLunas.getText());
        });
    }

    @Test
    void panelLaporanMenolakServiceNull() {
        assertThrows(
                NullPointerException.class,
                () -> new PanelLaporan(null));
    }

    @Test
    void strukturContainerPendapatanDanTabelSesuaiKontrakData() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();
        repository.transaksi = List.of(
                new LaporanTransaksi(
                        "P001",
                        LocalDateTime.of(2026, 12, 10, 10, 30),
                        new BigDecimal("50000"),
                        "LUNAS"),
                new LaporanTransaksi(
                        "P002",
                        LocalDateTime.of(2026, 12, 10, 11, 0),
                        new BigDecimal("25000"),
                        "GAGAL"));
        repository.menuTerlaris = List.of(
                new MenuTerlaris("Nasi Goreng", 10),
                new MenuTerlaris("Es Teh", 4));
        repository.pendapatan = new BigDecimal("50000");

        PanelLaporan panel = buatPanel(repository);

        SwingUtilities.invokeAndWait(() -> {
            assertNotNull(panel.getPanelFilterCard());
            assertNotNull(panel.getPanelPendapatanCard());
            assertInstanceOf(GridBagLayout.class, panel.getPanelLaporanGrid().getLayout());
            assertNotNull(panel.getPanelTransaksiCard());
            assertNotNull(panel.getPanelMenuCard());

            panel.setSize(new Dimension(1100, 700));
            layoutAnak(panel);
            assertTrue(panel.getPanelTransaksiCard().getWidth() > panel.getPanelMenuCard().getWidth());

            JLabel labelPendapatan = findByName(panel, "labelPendapatan", JLabel.class);
            JLabel labelJumlahLunas = findByName(panel, "labelJumlahLunas", JLabel.class);
            assertTrue(labelPendapatan.getText().contains("50.000"));
            assertEquals("1 transaksi LUNAS", labelJumlahLunas.getText());

            StyledTable tabelTx = panel.getTabelTransaksi();
            assertEquals(4, tabelTx.getColumnCount());
            assertEquals(2, tabelTx.getRowCount());
            assertEquals("P001", tabelTx.getValueAt(0, 0));
            assertEquals("LUNAS", tabelTx.getValueAt(0, 3));
            assertEquals("GAGAL", tabelTx.getValueAt(1, 3));

            StyledTable tabelMenu = panel.getTabelMenuTerlaris();
            assertEquals(3, tabelMenu.getColumnCount());
            assertEquals(2, tabelMenu.getRowCount());
            assertEquals("01", tabelMenu.getValueAt(0, 0));
            assertEquals("Nasi Goreng", tabelMenu.getValueAt(0, 1));
            assertEquals(10, tabelMenu.getValueAt(0, 2));
            assertEquals("02", tabelMenu.getValueAt(1, 0));
        });
    }

    @Test
    void filterTanggalMenolakRentangTerbalikDanMenampilkanBanner() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();
        PanelLaporan panel = buatPanel(repository);

        SwingUtilities.invokeAndWait(() -> {
            JSpinner spinnerAwal = findByName(panel, "spinnerTanggalAwal", JSpinner.class);
            JSpinner spinnerAkhir = findByName(panel, "spinnerTanggalAkhir", JSpinner.class);
            ActionButton btnFilter = findByName(panel, "btnTerapkanFilter", ActionButton.class);
            AlertBanner banner = findByName(panel, "bannerFilterLaporan", AlertBanner.class);

            LocalDate awal = LocalDate.of(2026, 12, 20);
            LocalDate akhir = LocalDate.of(2026, 12, 10);
            spinnerAwal.setValue(Date.from(awal.atStartOfDay(ZoneId.systemDefault()).toInstant()));
            spinnerAkhir.setValue(Date.from(akhir.atStartOfDay(ZoneId.systemDefault()).toInstant()));

            btnFilter.doClick();

            assertTrue(banner.isVisible());
            assertEquals(AlertBanner.Type.WARNING, banner.getType());
            assertEquals(1, repository.jumlahCariTransaksi);

            // Perbaiki rentang dan terapkan filter lagi
            spinnerAkhir.setValue(Date.from(LocalDate.of(2026, 12, 22)
                    .atStartOfDay(ZoneId.systemDefault()).toInstant()));
            btnFilter.doClick();

            assertFalse(banner.isVisible());
        });
        tungguPemuatan(panel);
        assertEquals(2, repository.jumlahCariTransaksi);
    }

    @Test
    void errorDatabaseMenampilkanContentStateError() throws Exception {
        RepositoryLaporanPalsu repository = new RepositoryLaporanPalsu();
        repository.lemparError = true;

        PanelLaporan panel = buatPanel(repository);

        SwingUtilities.invokeAndWait(() -> {
            AlertBanner banner = findByName(panel, "bannerFilterLaporan", AlertBanner.class);
            ContentStatePanel stateTx = findByName(panel, "stateTransaksi", ContentStatePanel.class);
            ContentStatePanel stateMenu = findByName(panel, "stateMenuTerlaris", ContentStatePanel.class);

            assertTrue(banner.isVisible());
            assertEquals(AlertBanner.Type.ERROR, banner.getType());
            assertEquals(ContentStatePanel.State.ERROR, stateTx.getState());
            assertEquals(ContentStatePanel.State.ERROR, stateMenu.getState());
        });
    }

    private static <T extends Component> T findByName(Container root, String name, Class<T> type) {
        T found = findByNameOrNull(root, name, type);
        if (found == null) {
            throw new AssertionError("Komponen tidak ditemukan: " + name);
        }
        return found;
    }

    private static <T extends Component> T findByNameOrNull(Container root, String name, Class<T> type) {
        if (name.equals(root.getName()) && type.isInstance(root)) {
            return type.cast(root);
        }
        for (Component child : root.getComponents()) {
            if (name.equals(child.getName()) && type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T found = findByNameOrNull((Container) child, name, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void layoutAnak(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container) {
                layoutAnak((Container) child);
            }
        }
    }

    private static void tungguPemuatan(PanelLaporan panel) throws Exception {
        long batasWaktu = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < batasWaktu) {
            AtomicReference<Boolean> sedangMemuat = new AtomicReference<>(true);
            SwingUtilities.invokeAndWait(() -> sedangMemuat.set(panel.isLoadingData()));
            if (!sedangMemuat.get()) {
                return;
            }
            Thread.sleep(10);
        }
        fail("Pemuatan laporan tidak selesai sebelum batas waktu.");
    }

    private static class RepositoryLaporanPalsu
            implements LaporanRepository {

        private List<LaporanTransaksi> transaksi = List.of(
                new LaporanTransaksi(
                        "P001",
                        LocalDateTime.of(2026, 12, 10, 10, 30),
                        new BigDecimal("50000"),
                        "LUNAS"));

        private List<MenuTerlaris> menuTerlaris = List.of(
                new MenuTerlaris("Nasi Goreng", 10));

        private BigDecimal pendapatan = new BigDecimal("50000");
        private boolean lemparError;

        private int jumlahCariTransaksi;
        private int jumlahHitungPendapatan;
        private int jumlahCariMenuTerlaris;

        @Override
        public List<LaporanTransaksi> cariTransaksi(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahCariTransaksi++;
            if (lemparError) {
                throw new IllegalStateException("Koneksi DB terputus");
            }
            return transaksi;
        }

        @Override
        public BigDecimal hitungPendapatanLunas(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahHitungPendapatan++;
            if (lemparError) {
                throw new IllegalStateException("Koneksi DB terputus");
            }
            return pendapatan;
        }

        @Override
        public List<MenuTerlaris> cariMenuTerlaris(
                LocalDate tanggalAwal,
                LocalDate tanggalAkhir) {

            jumlahCariMenuTerlaris++;
            if (lemparError) {
                throw new IllegalStateException("Koneksi DB terputus");
            }
            return menuTerlaris;
        }
    }
}
