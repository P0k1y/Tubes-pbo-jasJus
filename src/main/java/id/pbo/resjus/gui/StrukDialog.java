
package id.pbo.resjus.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.util.Objects;

public class StrukDialog extends JDialog {

    private final JTextArea areaStruk;

    public StrukDialog(Frame parent, String teks) {
        super(parent, "Struk Pembayaran", true);

        Objects.requireNonNull(
                teks,
                "Teks struk tidak boleh null");

        setLayout(new BorderLayout(8, 8));

        // Area untuk menampilkan teks struk.
        areaStruk = new JTextArea(teks);
        areaStruk.setEditable(false);
        areaStruk.setFont(
                new Font(Font.MONOSPACED, Font.PLAIN, 13));
        areaStruk.setLineWrap(false);
        areaStruk.setMargin(new Insets(10, 10, 10, 10));
        areaStruk.setCaretPosition(0);

        add(
                new JScrollPane(areaStruk),
                BorderLayout.CENTER);

        // Tombol cetak dan tutup.
        JButton btnCetak = new JButton("Cetak");
        JButton btnTutup = new JButton("Tutup");

        btnCetak.addActionListener(e -> cetakStruk());
        btnTutup.addActionListener(e -> dispose());

        JPanel panelBawah = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 8));

        panelBawah.add(btnCetak);
        panelBawah.add(btnTutup);

        add(panelBawah, BorderLayout.SOUTH);

        setSize(400, 500);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(parent);
    }

    /**
     * Mencetak struk menggunakan printer yang tersedia.
     */
    private void cetakStruk() {

        try {
            boolean berhasil = areaStruk.print();

            if (berhasil) {
                JOptionPane.showMessageDialog(
                        this,
                        "Struk berhasil dicetak.",
                        "Cetak Struk",
                        JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(
                        this,
                        "Proses pencetakan dibatalkan.",
                        "Cetak Struk",
                        JOptionPane.INFORMATION_MESSAGE);
            }

        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal mencetak struk:\n" + e.getMessage(),
                    "Kesalahan Cetak",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
