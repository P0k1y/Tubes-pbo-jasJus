package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.DialogKategori;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.ContentStatePanel;
import id.pbo.resjus.gui.component.StyledTable;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.model.KategoriMenu;
import id.pbo.resjus.repository.KategoriRepository;
import id.pbo.resjus.repository.KategoriRepositoryMemori;
import id.pbo.resjus.repository.MenuRepositoryMemori;
import id.pbo.resjus.service.KategoriService;

class DialogKategoriTest {

    private KategoriRepositoryMemori kategoriRepo;
    private MenuRepositoryMemori menuRepo;
    private KategoriService service;

    @BeforeEach
    void setUp() {
        kategoriRepo = new KategoriRepositoryMemori();
        kategoriRepo.simpan("Makanan");
        kategoriRepo.simpan("Minuman");
        menuRepo = new MenuRepositoryMemori();
        service = new KategoriService(kategoriRepo, menuRepo);
    }

    @Test
    void dialogMemuatKategoriTambahUbahValidasiDanReset() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        AtomicReference<DialogKategori> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                DialogKategori dialog = new DialogKategori(null, service);
                ref.set(dialog);

                StyledTable table = dialog.getTabelKategori();
                StyledTextField txtNama = findByName(dialog, "txtNama", StyledTextField.class);
                ActionButton btnTambah = findByName(dialog, "btnTambah", ActionButton.class);
                ActionButton btnSimpan = findByName(dialog, "btnSimpan", ActionButton.class);
                ActionButton btnHapus = findByName(dialog, "btnHapus", ActionButton.class);
                ActionButton btnReset = findByName(dialog, "btnReset", ActionButton.class);
                AlertBanner banner = findByName(dialog, "bannerKategori", AlertBanner.class);
                JLabel summary = findByName(dialog, "labelRingkasanKategori", JLabel.class);

                assertEquals(2, table.getRowCount());
                assertTrue(summary.getText().contains("2 kategori"));
                assertTrue(btnTambah.isEnabled());
                assertFalse(btnSimpan.isEnabled());
                assertFalse(btnHapus.isEnabled());

                // Validasi input kosong
                txtNama.setText("   ");
                btnTambah.doClick();
                assertTrue(txtNama.isInvalid());
                assertTrue(banner.isVisible());
                assertEquals(AlertBanner.Type.ERROR, banner.getType());

                // Tambah kategori baru
                txtNama.setText("Camilan");
                btnTambah.doClick();
                assertFalse(txtNama.isInvalid());
                assertEquals(AlertBanner.Type.SUCCESS, banner.getType());
                assertEquals(3, table.getRowCount());
                assertNotNull(kategoriRepo.cariNama("Camilan"));

                // Pilih baris -> mode edit -> simpan perubahan
                table.setRowSelectionInterval(0, 0);
                assertEquals("Makanan", txtNama.getText());
                assertFalse(btnTambah.isEnabled());
                assertTrue(btnSimpan.isEnabled());
                assertTrue(btnHapus.isEnabled());

                txtNama.setText("Makanan Berat");
                btnSimpan.doClick();
                assertEquals(AlertBanner.Type.SUCCESS, banner.getType());
                assertNotNull(kategoriRepo.cariNama("Makanan Berat"));
                assertTrue(btnTambah.isEnabled());
                assertFalse(btnSimpan.isEnabled());

                // Pilih lalu Reset
                table.setRowSelectionInterval(1, 1);
                assertTrue(btnSimpan.isEnabled());
                btnReset.doClick();
                assertEquals("", txtNama.getText());
                assertTrue(btnTambah.isEnabled());
                assertFalse(btnSimpan.isEnabled());
                assertFalse(btnHapus.isEnabled());
            });
        } finally {
            DialogKategori dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    @Test
    void gagalMemuatKategoriMenampilkanContentStateError() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        KategoriRepository repoGagal = new KategoriRepository() {
            @Override
            public List<KategoriMenu> semuaKategori() {
                throw new IllegalStateException("Koneksi DB bermasalah");
            }

            @Override
            public KategoriMenu cariId(int id) {
                return null;
            }

            @Override
            public KategoriMenu cariNama(String nama) {
                return null;
            }

            @Override
            public KategoriMenu simpan(String nama) {
                return null;
            }

            @Override
            public void perbarui(KategoriMenu kategori) {
            }

            @Override
            public void hapus(int id) {
            }
        };

        AtomicReference<DialogKategori> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                DialogKategori dialog = new DialogKategori(
                        null,
                        new KategoriService(repoGagal, menuRepo));
                ref.set(dialog);

                ContentStatePanel statePanel = findByName(
                        dialog, "statePanelKategori", ContentStatePanel.class);
                assertEquals(ContentStatePanel.State.ERROR, statePanel.getState());
            });
        } finally {
            DialogKategori dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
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
}
