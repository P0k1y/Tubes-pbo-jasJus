package id.pbo.resjus.gui.koki.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import id.pbo.resjus.gui.WorkspacePanel;
import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Entry point sementara untuk meninjau state UI Koki secara mandiri
 * tanpa mengubah MainFrame atau LoginWorkspaceController.
 */
public final class KokiPrototypeDemo {

    private KokiPrototypeDemo() {
    }

    public static JFrame buatFrameDemo() {
        JFrame frame = new JFrame("ResJus \u2014 Prototype UI Koki");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(ResJusTheme.FRAME_MIN_SIZE);
        frame.setSize(ResJusTheme.FRAME_DEFAULT_SIZE);

        PanelAntreanKokiUI panelKoki = new PanelAntreanKokiUI();

        WorkspacePanel workspace = new WorkspacePanel();
        workspace.setUserDisplay("Dewi \u00B7 Koki");
        workspace.registerPage(
                "antrean",
                "Antrean",
                "Ruang kerja / Antrean",
                "KOKI / POS DESKTOP",
                "Antrean dapur",
                "Siapkan pesanan yang masuk, lalu tandai siap.",
                "Akses Koki \u00B7 Hanya dapat menandai pesanan DIPROSES menjadi SIAP.",
                panelKoki);

        JPanel toolbarSimulasi = buatToolbarSimulasi(panelKoki);

        JPanel container = new JPanel(new BorderLayout());
        container.add(workspace, BorderLayout.CENTER);
        container.add(toolbarSimulasi, BorderLayout.SOUTH);

        frame.setContentPane(container);
        frame.setLocationRelativeTo(null);
        return frame;
    }

    private static JPanel buatToolbarSimulasi(PanelAntreanKokiUI panelKoki) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, ResJusTheme.SPACE_8, ResJusTheme.SPACE_8));
        bar.setBackground(ResJusTheme.SURFACE_WHITE);
        bar.setBorder(javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, ResJusTheme.BORDER_SUBTLE));

        JLabel labelSimulasi = new JLabel("Simulasi State UI:");
        labelSimulasi.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        labelSimulasi.setForeground(ResJusTheme.TEXT_SECONDARY);

        ActionButton btnKosong = new ActionButton("Simulasi Kosong", ActionButton.Variant.SECONDARY);
        btnKosong.addActionListener(e -> panelKoki.tampilkanAntreanKosong());

        ActionButton btnMemuat = new ActionButton("Simulasi Memuat", ActionButton.Variant.SECONDARY);
        btnMemuat.addActionListener(e -> panelKoki.tampilkanMemuat());

        ActionButton btnGagal = new ActionButton("Simulasi Gagal Memuat", ActionButton.Variant.DANGER);
        btnGagal.addActionListener(e -> panelKoki.tampilkanGagalMemuat());

        bar.add(labelSimulasi);
        bar.add(btnKosong);
        bar.add(btnMemuat);
        bar.add(btnGagal);
        return bar;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Gunakan Look and Feel default jika sistem L&F tidak tersedia
            }
            JFrame frame = buatFrameDemo();
            frame.setVisible(true);
        });
    }
}
