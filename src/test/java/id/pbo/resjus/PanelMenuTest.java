package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.PanelMenu;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.StyledComboBox;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.model.MenuItem;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepository;
import id.pbo.resjus.repository.MenuRepositoryMemori;

class PanelMenuTest {

    private KategoriRepositoryMemori kategoriRepo;
    private MenuRepositoryMemori menuRepo;
    private KategoriMenu makanan;
    private KategoriMenu minuman;

    @BeforeEach
    void setUp() {
        kategoriRepo = new KategoriRepositoryMemori();
        makanan = kategoriRepo.simpan("Makanan");
        minuman = kategoriRepo.simpan("Minuman");

        menuRepo = new MenuRepositoryMemori();
        menuRepo.simpan(new MenuItem(
                1, "M001", "Nasi Goreng", makanan,
                new BigDecimal("25000"), 15, true));
        menuRepo.simpan(new MenuItem(
                2, "D001", "Es Teh", minuman,
                new BigDecimal("8000"), 0, true));
    }

    private PanelMenu buatPanel() throws Exception {
        AtomicReference<PanelMenu> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelMenu(menuRepo, kategoriRepo)));
        return ref.get();
    }

    @Test
    void strukturContainerDanDataAwalTerbentuk() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            assertNotNull(panel.getMainMenuContainer());
            assertInstanceOf(GridBagLayout.class, panel.getMainMenuContainer().getLayout());
            assertNotNull(panel.getMenuListPanel());
            assertNotNull(panel.getMenuFormPanel());

            StyledTable table = panel.getTabelMenu();
            assertEquals(6, table.getColumnCount());
            assertEquals(2, table.getRowCount());
            assertEquals("M001", table.getValueAt(0, 0));
            assertEquals("TERSEDIA", table.getValueAt(0, 5));
            assertEquals("HABIS", table.getValueAt(1, 5));

            JLabel summary = findByName(panel, "labelRingkasanMenu", JLabel.class);
            assertTrue(summary.getText().contains("2 menu"));
            assertTrue(summary.getText().contains("1 menu habis"));

            panel.setSize(new Dimension(1024, 640));
            layoutAnak(panel);
            assertTrue(panel.getMenuListPanel().getWidth() > panel.getMenuFormPanel().getWidth());
        });
    }

    @Test
    void pencarianDanFilterKategoriMenyaringTabel() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            StyledTextField txtCari = findByName(panel, "txtCari", StyledTextField.class);
            @SuppressWarnings("unchecked")
            StyledComboBox<Object> cmbFilter = findByName(panel, "cmbFilterKategori", StyledComboBox.class);
            StyledTable table = panel.getTabelMenu();

            txtCari.setText("Nasi");
            txtCari.postActionEvent();
            assertEquals(1, table.getRowCount());
            assertEquals("M001", table.getValueAt(0, 0));

            txtCari.setText("");
            txtCari.postActionEvent();
            assertEquals(2, table.getRowCount());

            cmbFilter.setSelectedItem(minuman);
            assertEquals(1, table.getRowCount());
            assertEquals("D001", table.getValueAt(0, 0));

            cmbFilter.setSelectedIndex(0);
            assertEquals(2, table.getRowCount());
        });
    }

    @Test
    void pilihBarisEditDanResetFormBerjalanSesuaiMode() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            StyledTable table = panel.getTabelMenu();
            StyledTextField txtKode = findByName(panel, "txtKode", StyledTextField.class);
            StyledTextField txtNama = findByName(panel, "txtNama", StyledTextField.class);
            StyledTextField txtHarga = findByName(panel, "txtHarga", StyledTextField.class);
            StyledTextField txtStok = findByName(panel, "txtStok", StyledTextField.class);
            ActionButton btnTambah = findByName(panel, "btnTambah", ActionButton.class);
            ActionButton btnSimpan = findByName(panel, "btnSimpan", ActionButton.class);
            ActionButton btnHapus = findByName(panel, "btnHapus", ActionButton.class);
            ActionButton btnReset = findByName(panel, "btnReset", ActionButton.class);

            assertTrue(txtKode.isEditable());
            assertTrue(btnTambah.isEnabled());
            assertFalse(btnSimpan.isEnabled());
            assertFalse(btnHapus.isEnabled());

            table.setRowSelectionInterval(0, 0);

            assertEquals("M001", txtKode.getText());
            assertEquals("Nasi Goreng", txtNama.getText());
            assertFalse(txtKode.isEditable());
            assertFalse(btnTambah.isEnabled());
            assertTrue(btnSimpan.isEnabled());
            assertTrue(btnHapus.isEnabled());

            txtNama.setText("Nasi Goreng Spesial");
            txtHarga.setText("28.000");
            txtStok.setText("12");
            btnSimpan.doClick();

            MenuItem updated = menuRepo.cariKode("M001");
            assertNotNull(updated);
            assertEquals("Nasi Goreng Spesial", updated.getNama());
            assertEquals(new BigDecimal("28000"), updated.getHarga());
            assertEquals(12, updated.getStok());

            // Setelah simpan form kembali ke mode tambah
            assertTrue(txtKode.isEditable());
            assertTrue(btnTambah.isEnabled());
            assertFalse(btnSimpan.isEnabled());

            // Uji pilih baris lalu reset
            table.setRowSelectionInterval(0, 0);
            assertFalse(txtKode.isEditable());
            btnReset.doClick();
            assertEquals("", txtKode.getText());
            assertTrue(txtKode.isEditable());
            assertTrue(btnTambah.isEnabled());
            assertFalse(btnSimpan.isEnabled());
        });
    }

    @Test
    void tambahMenuDanValidasiInputMenampilkanFeedbackKonsisten() throws Exception {
        PanelMenu panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            StyledTextField txtKode = findByName(panel, "txtKode", StyledTextField.class);
            StyledTextField txtNama = findByName(panel, "txtNama", StyledTextField.class);
            StyledTextField txtHarga = findByName(panel, "txtHarga", StyledTextField.class);
            StyledTextField txtStok = findByName(panel, "txtStok", StyledTextField.class);
            ActionButton btnTambah = findByName(panel, "btnTambah", ActionButton.class);
            AlertBanner banner = findByName(panel, "formBanner", AlertBanner.class);

            // Uji input harga tidak valid -> inline error & invalid state
            txtKode.setText("D002");
            txtNama.setText("Es Jeruk");
            txtHarga.setText("abc");
            txtStok.setText("10");
            btnTambah.doClick();

            assertTrue(txtHarga.isInvalid());
            assertTrue(banner.isVisible());
            assertEquals(AlertBanner.Type.ERROR, banner.getType());
            assertNull(menuRepo.cariKode("D002"));

            // Perbaiki input dan tambah berhasil
            txtHarga.setText("12000");
            btnTambah.doClick();

            assertFalse(txtHarga.isInvalid());
            assertTrue(banner.isVisible());
            assertEquals(AlertBanner.Type.SUCCESS, banner.getType());
            assertNotNull(menuRepo.cariKode("D002"));
            assertEquals(3, panel.getTabelMenu().getRowCount());
        });
    }

    @Test
    void gagalMemuatMenuMenampilkanContentStateError() throws Exception {
        MenuRepository repoGagal = new MenuRepository() {
            @Override
            public List<MenuItem> semuaMenu() {
                throw new IllegalStateException("Koneksi DB terputus");
            }

            @Override
            public MenuItem cariKode(String kode) {
                return null;
            }

            @Override
            public List<MenuItem> cari(String kataKunci) {
                throw new IllegalStateException("Koneksi DB terputus");
            }

            @Override
            public void simpan(MenuItem menu) {
            }

            @Override
            public void perbarui(MenuItem menu) {
            }

            @Override
            public boolean digunakanDalamPesanan(int idMenu) {
                return false;
            }

            @Override
            public void hapus(String kode) {
            }
        };

        AtomicReference<PanelMenu> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new PanelMenu(repoGagal, kategoriRepo)));

        SwingUtilities.invokeAndWait(() -> {
            ContentStatePanel statePanel = findByName(ref.get(), "statePanel", ContentStatePanel.class);
            assertEquals(ContentStatePanel.State.ERROR, statePanel.getState());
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
}
