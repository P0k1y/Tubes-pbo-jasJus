package id.pbo.resjus.gui.kasir.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Dimension;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.kasir.ui.KasirMockData.MockReceiptSnapshot;

class KasirPrototypePanelTest {

    private KasirPrototypePanel buatPanel() throws Exception {
        AtomicReference<KasirPrototypePanel> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            KasirPrototypePanel panel = new KasirPrototypePanel();
            panel.setSize(new Dimension(1280, 800));
            panel.doLayout();
            ref.set(panel);
        });
        return ref.get();
    }

    @Test
    void pencarianDanFilterKategoriMenyaringMenu() throws Exception {
        KasirPrototypePanel panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            PanelDaftarMenuUI menuPanel = panel.getPanelDaftarMenu();
            int jumlahAwal = menuPanel.getTabelMenu().getRowCount();
            assertEquals(11, jumlahAwal);

            menuPanel.getTxtCari().setText("Alpukat");
            assertEquals(1, menuPanel.getTabelMenu().getRowCount());
            assertEquals("J001", menuPanel.getTabelMenu().getValueAt(0, 0));

            menuPanel.getTxtCari().setText("");
            assertEquals(11, menuPanel.getTabelMenu().getRowCount());

            menuPanel.getCmbKategori().setSelectedItem("Jus");
            assertEquals(5, menuPanel.getTabelMenu().getRowCount());

            menuPanel.getCmbKategori().setSelectedIndex(0);
            assertEquals(11, menuPanel.getTabelMenu().getRowCount());
        });
    }

    @Test
    void menuHabisAtauTidakTersediaTidakDapatDitambahkan() throws Exception {
        KasirPrototypePanel panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            PanelDaftarMenuUI menuPanel = panel.getPanelDaftarMenu();

            // J005 = Jus Sirsak (stok 0 -> HABIS)
            menuPanel.getTxtCari().setText("J005");
            assertEquals(1, menuPanel.getTabelMenu().getRowCount());
            menuPanel.getTabelMenu().setRowSelectionInterval(0, 0);
            assertFalse(menuPanel.getBtnTambah().isEnabled());
            panel.tambahKeKeranjang(menuPanel.getMenuTerpilih());
            assertEquals(0, panel.getKeranjang().size());

            // D002 = Teh Tarik Dingin (tersedia=false -> TIDAK TERSEDIA)
            menuPanel.getTxtCari().setText("D002");
            assertEquals(1, menuPanel.getTabelMenu().getRowCount());
            menuPanel.getTabelMenu().setRowSelectionInterval(0, 0);
            assertFalse(menuPanel.getBtnTambah().isEnabled());
            panel.tambahKeKeranjang(menuPanel.getMenuTerpilih());
            assertEquals(0, panel.getKeranjang().size());
        });
    }

    @Test
    void interaksiKeranjangTambahKurangHapusDanKosongkanBerjalanLokal() throws Exception {
        KasirPrototypePanel panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            PanelDaftarMenuUI menuPanel = panel.getPanelDaftarMenu();
            PanelKeranjangUI keranjangPanel = panel.getPanelKeranjang();
            PanelRingkasanUI ringkasanPanel = panel.getPanelRingkasan();

            // Pilih J001 (Jus Alpukat, Rp15.000) dan klik Tambah
            menuPanel.getTxtCari().setText("J001");
            menuPanel.getTabelMenu().setRowSelectionInterval(0, 0);
            assertTrue(menuPanel.getBtnTambah().isEnabled());
            menuPanel.getBtnTambah().doClick();

            assertEquals(1, panel.getKeranjang().size());
            assertEquals(1, panel.getKeranjang().get(0).getJumlah());
            assertEquals(new BigDecimal("15000"), ringkasanPanel.getSubtotalSaatIni());

            // Tambah jumlah via tombol + Tambah di keranjang
            keranjangPanel.getBtnTambah().doClick();
            assertEquals(2, panel.getKeranjang().get(0).getJumlah());
            assertEquals(new BigDecimal("30000"), ringkasanPanel.getSubtotalSaatIni());

            // Kurangi jumlah via tombol - Kurangi di keranjang
            keranjangPanel.getBtnKurang().doClick();
            assertEquals(1, panel.getKeranjang().get(0).getJumlah());
            assertEquals(new BigDecimal("15000"), ringkasanPanel.getSubtotalSaatIni());

            // Kurangi lagi hingga 0 -> item terhapus
            keranjangPanel.getBtnKurang().doClick();
            assertTrue(panel.getKeranjang().isEmpty());
            assertEquals(BigDecimal.ZERO, ringkasanPanel.getSubtotalSaatIni());

            // Tambah dua menu berbeda lalu hapus satu dan kosongkan
            menuPanel.getTxtCari().setText("J001");
            menuPanel.getTabelMenu().setRowSelectionInterval(0, 0);
            menuPanel.getBtnTambah().doClick();

            menuPanel.getTxtCari().setText("J002");
            menuPanel.getTabelMenu().setRowSelectionInterval(0, 0);
            menuPanel.getBtnTambah().doClick();
            assertEquals(2, panel.getKeranjang().size());

            keranjangPanel.getBtnHapusItem().doClick();
            assertEquals(1, panel.getKeranjang().size());

            keranjangPanel.getBtnKosongkan().doClick();
            assertTrue(panel.getKeranjang().isEmpty());
            assertFalse(ringkasanPanel.getBtnBayarTunai().isEnabled());
        });
    }

    @Test
    void tipePesananDiskonDanRingkasanMenghitungDenganBenar() throws Exception {
        KasirPrototypePanel panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            PanelDaftarMenuUI menuPanel = panel.getPanelDaftarMenu();
            PanelRingkasanUI ringkasanPanel = panel.getPanelRingkasan();

            // Tambah J001 (Rp15.000) x 2 = Rp30.000
            menuPanel.getTxtCari().setText("J001");
            menuPanel.getTabelMenu().setRowSelectionInterval(0, 0);
            menuPanel.getBtnTambah().doClick();
            menuPanel.getBtnTambah().doClick();

            // Default Dine In -> nomor meja aktif
            assertTrue(ringkasanPanel.getRbDineIn().isSelected());
            assertTrue(ringkasanPanel.getTxtNomorMeja().isEnabled());
            ringkasanPanel.getTxtNomorMeja().setText("12");
            assertEquals("12", ringkasanPanel.getNomorMeja());

            // Ubah ke Takeaway -> nomor meja nonaktif dan dikosongkan
            ringkasanPanel.getRbTakeaway().doClick();
            assertFalse(ringkasanPanel.getTxtNomorMeja().isEnabled());
            assertEquals("", ringkasanPanel.getNomorMeja());

            // Diskon 10% dari Rp30.000 = Rp3.000, Total = Rp27.000
            ringkasanPanel.getTxtDiskon().setText("10");
            assertTrue(ringkasanPanel.isDiskonValid());
            assertEquals(new BigDecimal("3000"), ringkasanPanel.getNominalDiskonSaatIni());
            assertEquals(new BigDecimal("27000"), ringkasanPanel.getTotalSaatIni());

            // Diskon tidak valid menonaktifkan tombol Bayar & Preview
            ringkasanPanel.getTxtDiskon().setText("150");
            assertFalse(ringkasanPanel.isDiskonValid());
            assertFalse(ringkasanPanel.getBtnBayarTunai().isEnabled());
            assertFalse(ringkasanPanel.getBtnPreviewStruk().isEnabled());

            // Kembalikan diskon valid
            ringkasanPanel.getTxtDiskon().setText("0");
            assertTrue(ringkasanPanel.isDiskonValid());
            assertEquals(new BigDecimal("30000"), ringkasanPanel.getTotalSaatIni());
            assertTrue(ringkasanPanel.getBtnBayarTunai().isEnabled());
        });
    }

    @Test
    void dialogPembayaranValidasiUangKurangDanKonfirmasiHitungKembalian() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            DialogPembayaranUI dialog = new DialogPembayaranUI(null, new BigDecimal("27000"));

            // Input kurang -> ditolak saat konfirmasi
            dialog.getTxtUangDiterima().setText("20000");
            assertTrue(dialog.getLabelKembalian().getText().contains("Kurang"));
            dialog.getBtnKonfirmasi().doClick();
            assertFalse(dialog.isDikonfirmasi());
            assertTrue(dialog.getBannerValidasi().isVisible());

            // Input tidak valid -> ditolak
            dialog.getTxtUangDiterima().setText("abc");
            dialog.getBtnKonfirmasi().doClick();
            assertFalse(dialog.isDikonfirmasi());
            assertTrue(dialog.getTxtUangDiterima().isInvalid());

            // Input cukup -> kembalian Rp23.000 dan konfirmasi berhasil
            dialog.getTxtUangDiterima().setText("50000");
            assertFalse(dialog.getTxtUangDiterima().isInvalid());
            assertTrue(dialog.getLabelKembalian().getText().contains("23.000"));
            dialog.getBtnKonfirmasi().doClick();
            assertTrue(dialog.isDikonfirmasi());
            assertEquals(new BigDecimal("50000"), dialog.getUangDiterimaValid());
            assertEquals(new BigDecimal("23000"), dialog.getKembalianValid());
            dialog.dispose();
        });
    }

    @Test
    void dialogPreviewStrukMenampilkanSnapshotSimulasiDanFrameDemoSiap() throws Exception {
        KasirPrototypePanel panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            panel.getPanelDaftarMenu().getTxtCari().setText("J001");
            panel.getPanelDaftarMenu().getTabelMenu().setRowSelectionInterval(0, 0);
            panel.getPanelDaftarMenu().getBtnTambah().doClick();
            panel.getPanelRingkasan().getTxtNomorMeja().setText("5");

            MockReceiptSnapshot snapshot = panel.buatSnapshotSimulasi(
                    new BigDecimal("20000"),
                    new BigDecimal("5000"),
                    true);
            DialogPreviewStrukUI preview = new DialogPreviewStrukUI(null, snapshot);
            assertEquals("SIMULASI-CONTOH", preview.getLabelNomorContoh().getText());
            assertTrue(preview.getLabelInfoTipe().getText().contains("Dine In"));
            assertTrue(preview.getLabelInfoTipe().getText().contains("Meja 5"));
            assertTrue(preview.getLabelTotalStruk().getText().contains("15.000"));
            preview.dispose();

            JFrame frameDemo = KasirPrototypeDemo.buatFrameDemo();
            assertNotNull(frameDemo.getContentPane());
            assertInstanceOf(KasirPrototypePanel.class, frameDemo.getContentPane());
            frameDemo.dispose();
        });
    }

    @Test
    void validasiJumlahKeranjangDanSubtotalMenolakNilaiNegatif() throws Exception {
        KasirMockData.MockMenuItem menu = KasirMockData.buatDaftarMenuContoh().get(0);

        KasirMockData.MockCartItem item = new KasirMockData.MockCartItem(menu, 1);

        assertThrows(
                IllegalArgumentException.class,
                () -> item.setJumlah(0));

        assertThrows(
                IllegalArgumentException.class,
                () -> new KasirMockData.MockCartItem(menu, 0));

        KasirPrototypePanel panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> panel.getPanelRingkasan()
                            .setSubtotal(new BigDecimal("-1000")));
        });
    }

    @Test
    void validasiPembayaranMenolakFormatNominalDanTotalNegatif() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new DialogPembayaranUI(
                            null,
                            new BigDecimal("-1000")));

            DialogPembayaranUI dialog = new DialogPembayaranUI(null, new BigDecimal("27000"));

            // Format pemisah ribuan yang salah harus ditolak.
            dialog.getTxtUangDiterima().setText("1.2.3");

            assertTrue(dialog.getTxtUangDiterima().isInvalid());

            dialog.getBtnKonfirmasi().doClick();

            assertFalse(dialog.isDikonfirmasi());

            // Format angka biasa tetap diterima.
            dialog.getTxtUangDiterima().setText("50000");

            assertFalse(dialog.getTxtUangDiterima().isInvalid());
            assertTrue(dialog.getLabelKembalian().getText().contains("23.000"));

            dialog.dispose();
        });
    }

    @Test
    void snapshotStrukTidakBerubahKetikaItemAsliDiubah() throws Exception {
        KasirPrototypePanel panel = buatPanel();

        SwingUtilities.invokeAndWait(() -> {
            PanelDaftarMenuUI menuPanel = panel.getPanelDaftarMenu();

            menuPanel.getTxtCari().setText("J001");
            menuPanel.getTabelMenu().setRowSelectionInterval(0, 0);
            menuPanel.getBtnTambah().doClick();

            MockReceiptSnapshot snapshot = panel.buatSnapshotSimulasi(
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    true);

            int jumlahSnapshotAwal = snapshot.getItems().get(0).getJumlah();

            // Ubah item pada keranjang asli.
            panel.getKeranjang().get(0).setJumlah(5);

            // Snapshot harus tetap menyimpan jumlah sebelumnya.
            assertEquals(
                    jumlahSnapshotAwal,
                    snapshot.getItems().get(0).getJumlah());

            // Ubah objek hasil getter snapshot.
            snapshot.getItems().get(0).setJumlah(99);

            // Perubahan objek hasil getter tidak boleh memengaruhi snapshot.
            assertEquals(
                    jumlahSnapshotAwal,
                    snapshot.getItems().get(0).getJumlah());
        });
    }

}
