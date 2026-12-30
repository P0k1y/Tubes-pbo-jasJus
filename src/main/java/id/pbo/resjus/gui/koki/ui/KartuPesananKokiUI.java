package id.pbo.resjus.gui.koki.ui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StatusBadge;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.Pesanan;

/**
 * Kartu interaktif untuk menampilkan satu baris/pesanan pada daftar antrean Koki.
 */
public class KartuPesananKokiUI extends RoundedPanel {

    static final int[] LEBAR_KOLOM_DASAR = { 64, 54, 82, 44, 116 };
    static final double[] BOBOT_KOLOM = { 0.16, 0.14, 0.22, 0.12, 0.36 };

    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("HH:mm");

    private Pesanan pesanan;
    private final Runnable onSelect;

    private final JLabel labelNomorAntrean;
    private final JLabel labelWaktu;
    private final JLabel labelTipe;
    private final JLabel labelMeja;
    private final StatusBadge badgeStatus;

    private boolean selected;
    private boolean hovered;

    public KartuPesananKokiUI(Pesanan pesanan, Runnable onSelect) {
        super(
                ResJusTheme.SURFACE_WHITE,
                ResJusTheme.BORDER_SUBTLE,
                ResJusTheme.RADIUS_SM,
                0);
        this.pesanan = Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        this.onSelect = Objects.requireNonNull(onSelect, "Handler pilih pesanan tidak boleh null.");

        setLayout(new GridBagLayout());
        setAlignmentX(LEFT_ALIGNMENT);
        setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_16,
                ResJusTheme.SPACE_12,
                ResJusTheme.SPACE_16));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(true);
        setName("kartuPesanan_" + PanelAntreanKokiUI.nomorAntreanTampilan(this.pesanan));

        labelNomorAntrean = new JLabel(
                PanelAntreanKokiUI.nomorAntreanTampilan(this.pesanan),
                SwingConstants.LEFT);
        labelNomorAntrean.setName("labelNomorAntrean_" + PanelAntreanKokiUI.nomorAntreanTampilan(this.pesanan));
        labelNomorAntrean.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_BODY));
        labelNomorAntrean.setForeground(ResJusTheme.TEXT_PRIMARY);

        labelWaktu = new JLabel(this.pesanan.getWaktuPesan().format(FORMAT_WAKTU), SwingConstants.LEFT);
        labelWaktu.setName("labelWaktu_" + PanelAntreanKokiUI.nomorAntreanTampilan(this.pesanan));
        labelWaktu.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        labelWaktu.setForeground(ResJusTheme.TEXT_SECONDARY);

        labelTipe = new JLabel(this.pesanan.getTipe().name(), SwingConstants.LEFT);
        labelTipe.setName("labelTipe_" + PanelAntreanKokiUI.nomorAntreanTampilan(this.pesanan));
        labelTipe.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        labelTipe.setForeground(ResJusTheme.TEXT_SECONDARY);

        labelMeja = new JLabel(
                this.pesanan.getNomorMeja() == null ? "\u2014" : this.pesanan.getNomorMeja(),
                SwingConstants.LEFT);
        labelMeja.setName("labelMeja_" + PanelAntreanKokiUI.nomorAntreanTampilan(this.pesanan));
        labelMeja.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        labelMeja.setForeground(ResJusTheme.TEXT_SECONDARY);

        badgeStatus = new StatusBadge(this.pesanan.getStatus().name());
        badgeStatus.setName("badgeStatus_" + PanelAntreanKokiUI.nomorAntreanTampilan(this.pesanan));

        JPanel panelStatus = new JPanel(new GridBagLayout());
        panelStatus.setOpaque(false);
        GridBagConstraints gbcBadge = new GridBagConstraints();
        gbcBadge.gridx = 0;
        gbcBadge.gridy = 0;
        gbcBadge.weightx = 1.0;
        gbcBadge.anchor = GridBagConstraints.WEST;
        panelStatus.add(badgeStatus, gbcBadge);

        addKolom(wrapCell(labelNomorAntrean, LEBAR_KOLOM_DASAR[0]), 0);
        addKolom(wrapCell(labelWaktu, LEBAR_KOLOM_DASAR[1]), 1);
        addKolom(wrapCell(labelTipe, LEBAR_KOLOM_DASAR[2]), 2);
        addKolom(wrapCell(labelMeja, LEBAR_KOLOM_DASAR[3]), 3);
        addKolom(wrapCell(panelStatus, LEBAR_KOLOM_DASAR[4]), 4);

        pasangInteraksi();
        perbaruiTampilan();
    }

    static JPanel wrapCell(JComponent component, int baseWidth) {
        return new KolomCellPanel(component, baseWidth);
    }

    static GridBagConstraints buatConstraintKolom(int kolomIndex) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = kolomIndex;
        gbc.gridy = 0;
        gbc.weightx = BOBOT_KOLOM[kolomIndex];
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(
                0,
                0,
                0,
                kolomIndex < BOBOT_KOLOM.length - 1 ? ResJusTheme.SPACE_8 : 0);
        return gbc;
    }

    @Override
    public Dimension getMaximumSize() {
        Dimension pref = getPreferredSize();
        return new Dimension(Integer.MAX_VALUE, pref.height);
    }

    private void addKolom(JPanel cell, int kolomIndex) {
        add(cell, buatConstraintKolom(kolomIndex));
    }

    private void pasangInteraksi() {
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                requestFocusInWindow();
                onSelect.run();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                perbaruiWarnaState();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                perbaruiWarnaState();
            }
        };

        addMouseListener(mouseHandler);
        labelNomorAntrean.addMouseListener(mouseHandler);
        labelWaktu.addMouseListener(mouseHandler);
        labelTipe.addMouseListener(mouseHandler);
        labelMeja.addMouseListener(mouseHandler);
        badgeStatus.addMouseListener(mouseHandler);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
                    onSelect.run();
                }
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                perbaruiWarnaState();
            }

            @Override
            public void focusLost(FocusEvent e) {
                perbaruiWarnaState();
            }
        });
    }

    public void setPesanan(Pesanan pesanan) {
        this.pesanan = Objects.requireNonNull(pesanan, "Pesanan tidak boleh null.");
        perbaruiTampilan();
    }

    public Pesanan getPesanan() {
        return pesanan;
    }

    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            perbaruiWarnaState();
        }
    }

    public boolean isSelected() {
        return selected;
    }

    public void perbaruiTampilan() {
        labelNomorAntrean.setText(PanelAntreanKokiUI.nomorAntreanTampilan(pesanan));
        labelWaktu.setText(pesanan.getWaktuPesan().format(FORMAT_WAKTU));
        labelTipe.setText(pesanan.getTipe().name());
        labelMeja.setText(pesanan.getNomorMeja() == null ? "\u2014" : pesanan.getNomorMeja());
        badgeStatus.setStatus(pesanan.getStatus().name());
        perbaruiWarnaState();
    }

    private void perbaruiWarnaState() {
        if (selected) {
            setCardBackground(ResJusTheme.TABLE_SELECTION_BG);
            setBorderColor(isFocusOwner()
                    ? ResJusTheme.PRIMARY_GREEN
                    : ResJusTheme.SOFT_GREEN_BORDER);
        } else if (hovered) {
            setCardBackground(ResJusTheme.WORKSPACE_BG);
            setBorderColor(isFocusOwner()
                    ? ResJusTheme.PRIMARY_GREEN
                    : ResJusTheme.BORDER_STRONG);
        } else {
            setCardBackground(ResJusTheme.SURFACE_WHITE);
            setBorderColor(isFocusOwner()
                    ? ResJusTheme.PRIMARY_GREEN
                    : ResJusTheme.BORDER_SUBTLE);
        }
        setBorderThickness(isFocusOwner() ? ResJusTheme.FOCUS_BORDER_WIDTH : 1);
    }

    public JLabel getLabelNomorAntrean() {
        return labelNomorAntrean;
    }

    public JLabel getLabelWaktu() {
        return labelWaktu;
    }

    public JLabel getLabelTipe() {
        return labelTipe;
    }

    public JLabel getLabelMeja() {
        return labelMeja;
    }

    public StatusBadge getBadgeStatus() {
        return badgeStatus;
    }

    /**
     * Wrapper sel kolom yang menghitung tinggi preferred dan minimum secara dinamis
     * dari komponen di dalamnya agar label tidak pernah terpotong menjadi tinggi 0.
     */
    private static final class KolomCellPanel extends JPanel {

        private final int baseWidth;

        private KolomCellPanel(JComponent content, int baseWidth) {
            super(new BorderLayout());
            this.baseWidth = Math.max(32, baseWidth);
            setOpaque(false);
            add(content, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension inner = super.getPreferredSize();
            return new Dimension(baseWidth, Math.max(inner.height, ResJusTheme.FONT_SIZE_BODY + ResJusTheme.SPACE_8));
        }

        @Override
        public Dimension getMinimumSize() {
            Dimension pref = getPreferredSize();
            return new Dimension(Math.max(32, baseWidth - 20), pref.height);
        }
    }
}
