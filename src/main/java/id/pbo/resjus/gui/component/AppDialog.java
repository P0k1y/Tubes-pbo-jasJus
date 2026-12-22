package id.pbo.resjus.gui.component;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Helper dialog modal bergaya kartu ResJus untuk konfirmasi dan pesan kesalahan.
 */
public final class AppDialog {

    private AppDialog() {
    }

    public static void showError(
            java.awt.Component parent,
            String title,
            String subtitle,
            String errorMessage,
            String detailMessage,
            String closeLabel) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(
                owner,
                title,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel root = buatKontenDasar(title, subtitle, errorMessage, AlertBanner.Type.ERROR, detailMessage);

        ActionButton btnTutup = new ActionButton(
                closeLabel == null || closeLabel.isBlank() ? "Kembali" : closeLabel,
                ActionButton.Variant.PRIMARY);
        btnTutup.addActionListener(e -> dialog.dispose());

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(btnTutup, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(btnTutup);
        dialog.setMinimumSize(new Dimension(420, 220));
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    public static boolean showConfirmDanger(
            java.awt.Component parent,
            String title,
            String subtitle,
            String bodyMessage,
            String cancelLabel,
            String confirmLabel) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(
                owner,
                title,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        AtomicBoolean confirmed = new AtomicBoolean(false);
        JPanel root = buatKontenDasar(title, subtitle, null, null, bodyMessage);

        ActionButton btnBatal = new ActionButton(
                cancelLabel == null || cancelLabel.isBlank() ? "Kembali" : cancelLabel,
                ActionButton.Variant.SECONDARY);
        btnBatal.addActionListener(e -> dialog.dispose());

        ActionButton btnKonfirmasi = new ActionButton(
                confirmLabel == null || confirmLabel.isBlank() ? "Lanjutkan" : confirmLabel,
                ActionButton.Variant.DANGER);
        btnKonfirmasi.addActionListener(e -> {
            confirmed.set(true);
            dialog.dispose();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, ResJusTheme.SPACE_8, 0));
        actions.setOpaque(false);
        actions.add(btnBatal);
        actions.add(btnKonfirmasi);
        root.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(btnBatal);
        dialog.setMinimumSize(new Dimension(420, 210));
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return confirmed.get();
    }

    private static JPanel buatKontenDasar(
            String title,
            String subtitle,
            String bannerMessage,
            AlertBanner.Type bannerType,
            String bodyMessage) {
        JPanel root = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_16));
        root.setBackground(ResJusTheme.SURFACE_WHITE);
        root.setBorder(ResJusTheme.padding(ResJusTheme.SPACE_24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ResJusTheme.BORDER_SUBTLE),
                ResJusTheme.padding(0, 0, ResJusTheme.SPACE_12, 0)));

        JLabel labelJudul = new JLabel(title == null ? "" : title);
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY + 2));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        header.add(labelJudul);

        if (subtitle != null && !subtitle.isBlank()) {
            header.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
            JLabel labelSub = new JLabel(subtitle);
            labelSub.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
            labelSub.setForeground(ResJusTheme.TEXT_SECONDARY);
            header.add(labelSub);
        }

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        if (bannerMessage != null && !bannerMessage.isBlank()) {
            AlertBanner banner = new AlertBanner(bannerMessage, bannerType);
            banner.setAlignmentX(JPanel.LEFT_ALIGNMENT);
            body.add(banner);
            body.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        }

        if (bodyMessage != null && !bodyMessage.isBlank()) {
            JLabel labelBody = new JLabel("<html><body style='width:340px'>" + escapeHtml(bodyMessage) + "</body></html>");
            labelBody.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
            labelBody.setForeground(ResJusTheme.TEXT_SECONDARY);
            labelBody.setAlignmentX(JPanel.LEFT_ALIGNMENT);
            body.add(labelBody);
        }

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        return root;
    }

    private static String escapeHtml(String text) {
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
