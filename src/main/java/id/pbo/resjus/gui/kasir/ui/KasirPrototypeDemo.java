package id.pbo.resjus.gui.kasir.ui;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Entry point sementara untuk menjalankan dan meninjau UI Prototype Modul Kasir secara mandiri.
 */
public final class KasirPrototypeDemo {

    private KasirPrototypeDemo() {
    }

    public static JFrame buatFrameDemo() {
        JFrame frame = new JFrame("ResJus — Prototype UI Modul Kasir");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(ResJusTheme.FRAME_MIN_SIZE);
        frame.setSize(ResJusTheme.FRAME_DEFAULT_SIZE);
        frame.setContentPane(new KasirPrototypePanel());
        frame.setLocationRelativeTo(null);
        return frame;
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

