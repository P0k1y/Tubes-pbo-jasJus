package id.pbo.resjus;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import id.pbo.resjus.gui.StrukDialog;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.model.Kasir;
import id.pbo.resjus.service.StrukFormatter;

class StrukDialogTest {

    @Test
    void constructorTeksLamaTetapKompatibelDanMenolakNull() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        assertThrows(
                NullPointerException.class,
                () -> new StrukDialog((Frame) null, (String) null));

        String teksStruk = new StrukFormatter().format(buatDataTunai());
        AtomicReference<StrukDialog> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                StrukDialog dialog = new StrukDialog((Frame) null, teksStruk);
                ref.set(dialog);

                JLabel judul = findByName(dialog, "labelJudulStruk", JLabel.class);
                JLabel antrean = findByName(dialog, "labelAntreanStruk", JLabel.class);
                StatusBadge badge = findByName(dialog, "badgeStatusStruk", StatusBadge.class);
                ActionButton btnCetak = findByName(dialog, "btnCetakStruk", ActionButton.class);
                ActionButton btnTutup = findByName(dialog, "btnTutupStruk", ActionButton.class);

                assertEquals("STRUK PEMBAYARAN", judul.getText());
                assertEquals("007", antrean.getText());
                assertEquals("LUNAS", badge.getText());
                assertEquals(teksStruk, dialog.getTeksCetak());
                assertNotNull(btnCetak);
                assertNotNull(btnTutup);
            });
        } finally {
            StrukDialog dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    @Test
    void constructorDataTerstrukturMenampilkanSemuaInformasiDanTeksCetak() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        StrukFormatter.Data data = buatDataTunai();
        AtomicReference<StrukDialog> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                StrukDialog dialog = new StrukDialog((java.awt.Window) null, data);
                ref.set(dialog);

                JLabel judul = findByName(dialog, "labelJudulStruk", JLabel.class);
                JLabel antrean = findByName(dialog, "labelAntreanStruk", JLabel.class);
                StatusBadge badge = findByName(dialog, "badgeStatusStruk", StatusBadge.class);
                JLabel metaWaktuKasir = findByName(dialog, "labelMetaWaktuKasir", JLabel.class);
                JLabel metaTipe = findByName(dialog, "labelMetaTipe", JLabel.class);
                JLabel terimaKasih = findByName(dialog, "labelTerimaKasihStruk", JLabel.class);

                assertEquals("STRUK PEMBAYARAN", judul.getText());
                assertEquals("007", antrean.getText());
                assertEquals("LUNAS", badge.getText());
                assertTrue(metaWaktuKasir.getText().contains("Kasir Budi"));
                assertTrue(metaTipe.getText().contains("DINE_IN"));
                assertTrue(metaTipe.getText().contains("Meja 12"));
                assertTrue(terimaKasih.getText().contains("Terima kasih"));

                String teksCetak = dialog.getTeksCetak();
                assertTrue(teksCetak.contains("007"));
                assertTrue(teksCetak.contains("Nasi Goreng"));
                assertTrue(teksCetak.contains("TUNAI"));
                assertTrue(teksCetak.contains("LUNAS"));
                assertTrue(teksCetak.contains("100.000"));
                assertTrue(teksCetak.contains("34.000"));
            });
        } finally {
            StrukDialog dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    @Test
    void constructorDataNonTunaiTanpaStatusTidakMengarangBadgeAtauKembalian() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        StrukFormatter.Data dataNonTunai = new StrukFormatter.Data(
                "008",
                LocalDateTime.of(2026, 12, 17, 15, 0),
                new Kasir("K001", "Budi"),
                "TAKEAWAY",
                null,
                List.of(new StrukFormatter.Item(
                        "D001", "Es Teh", 1, new BigDecimal("8000"), null)),
                new BigDecimal("8000"),
                BigDecimal.ZERO,
                new BigDecimal("8000"),
                "QRIS",
                null,
                null);

        AtomicReference<StrukDialog> ref = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                StrukDialog dialog = new StrukDialog((java.awt.Window) null, dataNonTunai);
                ref.set(dialog);

                assertNull(findByNameOrNull(dialog, "badgeStatusStruk", StatusBadge.class));
                assertFalse(dialog.getTeksCetak().contains("Kembalian"));
                assertTrue(dialog.getTeksCetak().contains("QRIS"));
            });
        } finally {
            StrukDialog dialog = ref.get();
            if (dialog != null) {
                SwingUtilities.invokeAndWait(dialog::dispose);
            }
        }
    }

    private static StrukFormatter.Data buatDataTunai() {
        return new StrukFormatter.Data(
                "007",
                LocalDateTime.of(2026, 12, 17, 14, 8),
                new Kasir("K001", "Budi"),
                "DINE_IN",
                "12",
                List.of(
                        new StrukFormatter.Item(
                                "M001", "Nasi Goreng", 2, new BigDecimal("25000"), "Tanpa sambal"),
                        new StrukFormatter.Item(
                                "D001", "Es Teh", 2, new BigDecimal("8000"), null)),
                new BigDecimal("66000"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("66000"),
                "TUNAI",
                new BigDecimal("100000"),
                new BigDecimal("34000"),
                null,
                LocalDateTime.of(2026, 12, 17, 14, 8),
                "LUNAS");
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
