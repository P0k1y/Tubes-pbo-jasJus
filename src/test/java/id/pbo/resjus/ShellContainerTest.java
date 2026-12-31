package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.ContentPanel;
import id.pbo.resjus.gui.MainFrame;
import id.pbo.resjus.gui.PanelLaporan;
import id.pbo.resjus.gui.PanelMenu;
import id.pbo.resjus.gui.SidebarPanel;
import id.pbo.resjus.gui.TopBarPanel;
import id.pbo.resjus.gui.WorkspacePanel;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.LaporanTransaksi;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.model.MenuTerlaris;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.LaporanRepository;
import id.pbo.resjus.repository.MenuRepositoryMemori;
import id.pbo.resjus.service.LaporanService;

class ShellContainerTest {

    @Test
    void themeTokenSesuaiAcuan() {
        assertEquals(0x0E3B2B, ResJusTheme.DARK_GREEN.getRGB() & 0xFFFFFF);
        assertEquals(0x166B4D, ResJusTheme.PRIMARY_GREEN.getRGB() & 0xFFFFFF);
        assertEquals(0xF8DB67, ResJusTheme.ACCENT_YELLOW.getRGB() & 0xFFFFFF);
        assertEquals(0xF4F7F3, ResJusTheme.WORKSPACE_BG.getRGB() & 0xFFFFFF);
        assertEquals(0x8D273B, ResJusTheme.DANGER_RED.getRGB() & 0xFFFFFF);
        assertNotNull(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
    }

    @Test
    void komponenDasarBerfungsiDenganBenar() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            RoundedPanel card = RoundedPanel.createCard(new BorderLayout());
            assertEquals(ResJusTheme.SURFACE_WHITE, card.getCardBackground());

            ActionButton primary = new ActionButton("Bayar", ActionButton.Variant.PRIMARY);
            ActionButton secondary = new ActionButton("Kembali", ActionButton.Variant.SECONDARY);
            ActionButton danger = new ActionButton("Hapus", ActionButton.Variant.DANGER);
            assertEquals(ActionButton.Variant.PRIMARY, primary.getVariant());
            assertEquals(ActionButton.Variant.SECONDARY, secondary.getVariant());
            assertEquals(ActionButton.Variant.DANGER, danger.getVariant());

            primary.setEnabled(false);
            assertFalse(primary.isEnabled());

            StyledTextField field = new StyledTextField(15, "Cari menu");
            assertFalse(field.isInvalid());
            field.setInvalid(true);
            assertTrue(field.isInvalid());

            StatusBadge diproses = new StatusBadge("DIPROSES");
            StatusBadge siap = new StatusBadge("SIAP");
            StatusBadge lunas = new StatusBadge("LUNAS");
            StatusBadge dibatalkan = new StatusBadge("DIBATALKAN");
            StatusBadge habis = new StatusBadge("HABIS");
            assertEquals(StatusBadge.Tone.INFO, diproses.getTone());
            assertEquals(StatusBadge.Tone.WARNING, siap.getTone());
            assertEquals(StatusBadge.Tone.SUCCESS, lunas.getTone());
            assertEquals(StatusBadge.Tone.DANGER, dibatalkan.getTone());
            assertEquals(StatusBadge.Tone.NEUTRAL, habis.getTone());

            DefaultTableModel model = new DefaultTableModel(
                    new String[] { "Menu", "Harga", "Status" }, 1);
            StyledTable table = new StyledTable(model);
            table.alignRight(1);
            table.useStatusBadgeRenderer(2);
            JScrollPane scroll = table.wrapInScrollPane();
            assertNotNull(scroll);

            AlertBanner banner = new AlertBanner("Gagal bayar", AlertBanner.Type.ERROR);
            assertEquals(AlertBanner.Type.ERROR, banner.getType());

            AtomicBoolean retried = new AtomicBoolean(false);
            ContentStatePanel statePanel = new ContentStatePanel();
            statePanel.showLoading(null, null);
            assertEquals(ContentStatePanel.State.LOADING, statePanel.getState());
            statePanel.showError("Gagal memuat", "Periksa koneksi", () -> retried.set(true));
            assertEquals(ContentStatePanel.State.ERROR, statePanel.getState());
        });
    }

    @Test
    void workspaceDanContentPanelMengintegrasikanPanelMenuDanLaporan() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            KategoriRepositoryMemori kategoriRepo = new KategoriRepositoryMemori();
            KategoriMenu makanan = kategoriRepo.simpan("Makanan");
            MenuRepositoryMemori menuRepo = new MenuRepositoryMemori();
            menuRepo.simpan(new MenuItem(
                    1, "M001", "Nasi Goreng", makanan,
                    new BigDecimal("25000"), 10, true));

            PanelMenu panelMenu = new PanelMenu(menuRepo, kategoriRepo);
            PanelLaporan panelLaporan = new PanelLaporan(
                    new LaporanService(new LaporanRepositoryPalsu()));

            WorkspacePanel workspace = new WorkspacePanel();
            workspace.setUserDisplay("Sari · Admin");
            workspace.registerPage(
                    "menu", "Menu", "Ruang kerja / Menu",
                    "ADMIN / POS DESKTOP", "Kelola menu",
                    "Kelola data menu.", "Validasi aktif",
                    panelMenu);
            workspace.registerPage(
                    "laporan", "Laporan", "Ruang kerja / Laporan",
                    "ADMIN / POS DESKTOP", "Laporan penjualan",
                    "Ringkasan penjualan.", "Hanya LUNAS",
                    panelLaporan);

            ContentPanel content = workspace.getContentPanel();
            SidebarPanel sidebar = workspace.getSidebarPanel();
            TopBarPanel topBar = workspace.getTopBarPanel();

            assertInstanceOf(CardLayout.class, content.getLayout());
            assertEquals(2, content.getPageCount());
            assertEquals("menu", content.getActiveKey());
            assertEquals("menu", sidebar.getActiveKey());
            assertEquals("Ruang kerja / Menu", topBar.getBreadcrumb());
            assertEquals("Sari · Admin", topBar.getUserDisplay());
            assertTrue(panelMenu.isVisible());

            workspace.showPage("laporan");
            assertEquals("laporan", content.getActiveKey());
            assertEquals("laporan", sidebar.getActiveKey());
            assertEquals("Ruang kerja / Laporan", topBar.getBreadcrumb());
            assertTrue(panelLaporan.isVisible());
            assertFalse(panelMenu.isVisible());

            // Uji layout pada dua ukuran desktop tanpa koordinat absolut
            layoutRekursif(workspace, new Dimension(1024, 680));
            assertTrue(sidebar.getWidth() >= ResJusTheme.SIDEBAR_WIDTH);
            assertTrue(content.getWidth() > 0 && content.getHeight() > 0);

            layoutRekursif(workspace, new Dimension(1440, 900));
            assertTrue(content.getWidth() > 700 && content.getHeight() > 400);
        });
    }

    @Test
    void contentPanelMenolakKeyTidakDikenal() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ContentPanel content = new ContentPanel();
            content.addPage("menu", new JPanel());

            assertThrows(
                    IllegalArgumentException.class,
                    () -> content.showPage("tidak_ada"));
        });
    }

    @Test
    void mainFrameMenggunakanRootCardLayoutDanWorkspace() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        AtomicReference<MainFrame> frameRef = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                MainFrame frame = new MainFrame("ResJus Test");
                frameRef.set(frame);
                frame.pack();

                assertInstanceOf(CardLayout.class, frame.getRootPanel().getLayout());
                assertEquals(ResJusTheme.FRAME_MIN_SIZE, frame.getMinimumSize());

                assertEquals(MainFrame.ROOT_LOGIN, frame.getCurrentRootKey());
                assertFalse(frame.isWorkspaceAccessGranted());
                assertThrows(
                        IllegalStateException.class,
                        () -> frame.showRootView(MainFrame.ROOT_WORKSPACE));

                JPanel customView = new JPanel();
                frame.addRootView("CUSTOM", customView);
                frame.showRootView("CUSTOM");
                assertTrue(customView.isVisible());

                frame.setWorkspaceAccessGranted(true);
                frame.showRootView(MainFrame.ROOT_WORKSPACE);
                assertTrue(frame.getWorkspacePanel().isVisible());

                frame.setSize(new Dimension(1100, 720));
                frame.validate();
                assertTrue(frame.getWorkspacePanel().getWidth() > 0);
                assertTrue(frame.getWorkspacePanel().getHeight() > 0);
            });
        } finally {
            MainFrame frame = frameRef.get();
            if (frame != null) {
                SwingUtilities.invokeAndWait(frame::dispose);
            }
        }
    }

    private static void layoutRekursif(java.awt.Container root, Dimension size) {
        root.setSize(size);
        layoutAnak(root);
    }

    private static void layoutAnak(java.awt.Container container) {
        container.doLayout();
        for (java.awt.Component child : container.getComponents()) {
            if (child instanceof java.awt.Container) {
                layoutAnak((java.awt.Container) child);
            }
        }
    }

    private static final class LaporanRepositoryPalsu implements LaporanRepository {

        @Override
        public List<LaporanTransaksi> cariTransaksi(LocalDate tanggalAwal, LocalDate tanggalAkhir) {
            return List.of(new LaporanTransaksi(
                    "001",
                    LocalDateTime.of(2026, 12, 17, 14, 0),
                    new BigDecimal("25000"),
                    "LUNAS"));
        }

        @Override
        public BigDecimal hitungPendapatanLunas(LocalDate tanggalAwal, LocalDate tanggalAkhir) {
            return new BigDecimal("25000");
        }

        @Override
        public List<MenuTerlaris> cariMenuTerlaris(LocalDate tanggalAwal, LocalDate tanggalAkhir) {
            return List.of(new MenuTerlaris("Nasi Goreng", 1));
        }
    }
}
