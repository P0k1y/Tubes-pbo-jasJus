package id.pbo.resjus.gui.component;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.border.Border;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Dropdown JComboBox dengan tinggi, font, dan border konsisten sesuai sistem desain ResJus.
 */
public class StyledComboBox<E> extends JComboBox<E> {

    public StyledComboBox() {
        super();
        konfigurasi();
    }

    public StyledComboBox(E[] items) {
        super(items);
        konfigurasi();
    }

    private void konfigurasi() {
        setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        setForeground(ResJusTheme.TEXT_PRIMARY);
        setBackground(ResJusTheme.SURFACE_WHITE);
        setFocusable(true);
        perbaruiBorder(false);

        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean isSelected,
                    boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                label.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
                label.setBorder(ResJusTheme.padding(
                        ResJusTheme.SPACE_4,
                        ResJusTheme.SPACE_8,
                        ResJusTheme.SPACE_4,
                        ResJusTheme.SPACE_8));
                if (isSelected) {
                    label.setBackground(ResJusTheme.SOFT_GREEN_BG);
                    label.setForeground(ResJusTheme.TEXT_PRIMARY);
                } else {
                    label.setBackground(ResJusTheme.SURFACE_WHITE);
                    label.setForeground(ResJusTheme.TEXT_PRIMARY);
                }
                return label;
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                perbaruiBorder(true);
            }

            @Override
            public void focusLost(FocusEvent e) {
                perbaruiBorder(false);
            }
        });
    }

    private void perbaruiBorder(boolean focused) {
        Color borderColor = focused ? ResJusTheme.PRIMARY_GREEN : ResJusTheme.BORDER_SUBTLE;
        int thickness = focused ? ResJusTheme.FOCUS_BORDER_WIDTH : 1;
        Border line = BorderFactory.createLineBorder(borderColor, thickness, true);
        setBorder(BorderFactory.createCompoundBorder(
                line,
                ResJusTheme.padding(0, ResJusTheme.SPACE_4, 0, ResJusTheme.SPACE_4)));
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension base = super.getPreferredSize();
        return new Dimension(
                base.width,
                Math.max(base.height, ResJusTheme.CONTROL_HEIGHT));
    }
}
