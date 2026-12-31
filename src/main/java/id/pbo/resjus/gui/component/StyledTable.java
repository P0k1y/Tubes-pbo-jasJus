package id.pbo.resjus.gui.component;

import java.awt.Component;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Tabel standar ResJus dengan header lembut, row height konsisten, dan helper alignment.
 */
public class StyledTable extends JTable {

    public StyledTable(TableModel model) {
        super(model);
        konfigurasiTampilan();
    }

    private void konfigurasiTampilan() {
        setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        setForeground(ResJusTheme.TEXT_PRIMARY);
        setBackground(ResJusTheme.SURFACE_WHITE);
        setSelectionBackground(ResJusTheme.TABLE_SELECTION_BG);
        setSelectionForeground(ResJusTheme.TEXT_PRIMARY);
        setGridColor(ResJusTheme.TABLE_GRID);
        setShowHorizontalLines(true);
        setShowVerticalLines(false);
        setRowHeight(ResJusTheme.TABLE_ROW_HEIGHT);
        setIntercellSpacing(new Dimension(ResJusTheme.SPACE_8, 1));
        setFillsViewportHeight(true);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setAutoCreateRowSorter(true);

        JTableHeader header = getTableHeader();
        if (header != null) {
            header.setReorderingAllowed(false);
            header.setBackground(ResJusTheme.TABLE_HEADER_BG);
            header.setForeground(ResJusTheme.TEXT_SECONDARY);
            header.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
            header.setPreferredSize(new Dimension(
                    header.getPreferredSize().width,
                    ResJusTheme.TABLE_ROW_HEIGHT));
            header.setDefaultRenderer(new HeaderRenderer(header.getDefaultRenderer()));
        }

        setDefaultRenderer(Object.class, new PaddedCellRenderer(SwingConstants.LEFT));
    }

    public void alignRight(int columnIndex) {
        if (columnIndex < 0 || columnIndex >= getColumnModel().getColumnCount()) {
            return;
        }
        TableColumn column = getColumnModel().getColumn(columnIndex);
        column.setCellRenderer(new PaddedCellRenderer(SwingConstants.RIGHT));
    }

    public void useStatusBadgeRenderer(int columnIndex) {
        if (columnIndex < 0 || columnIndex >= getColumnModel().getColumnCount()) {
            return;
        }
        TableColumn column = getColumnModel().getColumn(columnIndex);
        column.setCellRenderer(StatusBadge.createTableCellRenderer());
    }

    public JScrollPane wrapInScrollPane() {
        JScrollPane scrollPane = new JScrollPane(this);
        scrollPane.setBorder(BorderFactory.createLineBorder(ResJusTheme.BORDER_SUBTLE));
        scrollPane.getViewport().setBackground(ResJusTheme.SURFACE_WHITE);
        return scrollPane;
    }

    private static final class HeaderRenderer implements javax.swing.table.TableCellRenderer {

        private final javax.swing.table.TableCellRenderer delegate;

        private HeaderRenderer(javax.swing.table.TableCellRenderer delegate) {
            this.delegate = delegate;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            Component comp = delegate.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            if (comp instanceof JLabel) {
                JLabel label = (JLabel) comp;
                label.setBackground(ResJusTheme.TABLE_HEADER_BG);
                label.setForeground(ResJusTheme.TEXT_SECONDARY);
                label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
                label.setOpaque(true);
                label.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, ResJusTheme.BORDER_SUBTLE),
                        ResJusTheme.padding(0, ResJusTheme.SPACE_12, 0, ResJusTheme.SPACE_12)));
            }
            return comp;
        }
    }

    private static final class PaddedCellRenderer extends DefaultTableCellRenderer {

        private final int alignment;

        private PaddedCellRenderer(int alignment) {
            this.alignment = alignment;
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            setHorizontalAlignment(alignment);
            setBorder(ResJusTheme.padding(
                    ResJusTheme.SPACE_4,
                    ResJusTheme.SPACE_12,
                    ResJusTheme.SPACE_4,
                    ResJusTheme.SPACE_12));
            setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
            setForeground(ResJusTheme.TEXT_PRIMARY);
            setBackground(isSelected
                    ? table.getSelectionBackground()
                    : table.getBackground());
            return this;
        }
    }
}
