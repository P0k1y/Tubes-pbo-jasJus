package id.pbo.resjus.gui;

import javax.swing.*;
import java.awt.*;

public class StrukDialog extends JDialog {
    private JTextArea areaStruk;

    public StrukDialog (Frame parent, String teks) {
        super(parent, "Struk Pembayaran", true);

        areaStruk = new JTextArea(teks);
        areaStruk.setEditable(false);
        areaStruk.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        add(new JScrollPane(areaStruk), BorderLayout.CENTER);

        JButton btnTutup = new JButton("Tutup");
        btnTutup.addActionListener(e -> dispose());

        JPanel panelBawah = new JPanel();
        panelBawah.add(btnTutup);
        add(panelBawah, BorderLayout.SOUTH);

        setSize(300, 400);
        setLocationRelativeTo(parent);
    }
}
