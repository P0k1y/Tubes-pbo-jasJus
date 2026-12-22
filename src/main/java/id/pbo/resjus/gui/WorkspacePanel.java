package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Container utama ruang kerja yang memadukan SidebarPanel, TopBarPanel, dan ContentPanel.
 */
public class WorkspacePanel extends JPanel {

    private final SidebarPanel sidebarPanel;
    private final TopBarPanel topBarPanel;
    private final ContentPanel contentPanel;

    private final JLabel labelEyebrow;
    private final JLabel labelJudul;
    private final JLabel labelSubjudul;
    private final JLabel labelFooterHint;

    private final Map<String, PageMetadata> metadataByKey;

    public WorkspacePanel() {
        this.metadataByKey = new LinkedHashMap<>();

        setLayout(new BorderLayout());
        setBackground(ResJusTheme.WORKSPACE_BG);

        sidebarPanel = new SidebarPanel();
        topBarPanel = new TopBarPanel();
        contentPanel = new ContentPanel();

        JPanel mainContent = new JPanel(new BorderLayout());
        mainContent.setBackground(ResJusTheme.WORKSPACE_BG);
        mainContent.add(topBarPanel, BorderLayout.NORTH);

        JPanel workspaceBody = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_16));
        workspaceBody.setBackground(ResJusTheme.WORKSPACE_BG);
        workspaceBody.setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_16,
                ResJusTheme.SPACE_24));

        labelEyebrow = new JLabel("RESJUS / POS DESKTOP");
        labelEyebrow.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        labelEyebrow.setForeground(ResJusTheme.PRIMARY_GREEN);
        labelEyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);

        labelJudul = new JLabel("Ruang Kerja");
        labelJudul.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_HERO));
        labelJudul.setForeground(ResJusTheme.TEXT_PRIMARY);
        labelJudul.setAlignmentX(Component.LEFT_ALIGNMENT);

        labelSubjudul = new JLabel("Pilih menu navigasi di sidebar.");
        labelSubjudul.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        labelSubjudul.setForeground(ResJusTheme.TEXT_SECONDARY);
        labelSubjudul.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel pageHeader = new JPanel();
        pageHeader.setOpaque(false);
        pageHeader.setLayout(new BoxLayout(pageHeader, BoxLayout.Y_AXIS));
        pageHeader.add(labelEyebrow);
        pageHeader.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        pageHeader.add(labelJudul);
        pageHeader.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        pageHeader.add(labelSubjudul);

        labelFooterHint = new JLabel(" ");
        labelFooterHint.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        labelFooterHint.setForeground(ResJusTheme.TEXT_SECONDARY);

        workspaceBody.add(pageHeader, BorderLayout.NORTH);
        workspaceBody.add(contentPanel, BorderLayout.CENTER);
        workspaceBody.add(labelFooterHint, BorderLayout.SOUTH);

        mainContent.add(workspaceBody, BorderLayout.CENTER);

        add(sidebarPanel, BorderLayout.WEST);
        add(mainContent, BorderLayout.CENTER);
    }

    public void registerPage(
            String key,
            String navLabel,
            String breadcrumb,
            String eyebrow,
            String title,
            String subtitle,
            String footerHint,
            JPanel panel) {
        PageMetadata metadata = new PageMetadata(
                key,
                navLabel,
                breadcrumb,
                eyebrow,
                title,
                subtitle,
                footerHint);
        metadataByKey.put(key, metadata);
        contentPanel.addPage(key, panel);
        sidebarPanel.addNavItem(key, navLabel, () -> showPage(key));

        if (metadataByKey.size() == 1 || key.equals(contentPanel.getActiveKey())) {
            showPage(key);
        }
    }

    public void showPage(String key) {
        PageMetadata metadata = metadataByKey.get(key);
        if (metadata == null) {
            throw new IllegalArgumentException("Halaman belum terdaftar: " + key);
        }

        contentPanel.showPage(key);
        sidebarPanel.setActiveKey(key);
        topBarPanel.setBreadcrumb(metadata.getBreadcrumb());

        labelEyebrow.setText(metadata.getEyebrow());
        labelJudul.setText(metadata.getTitle());
        labelSubjudul.setText(metadata.getSubtitle());
        labelFooterHint.setText(
                metadata.getFooterHint() == null || metadata.getFooterHint().isBlank()
                        ? " "
                        : metadata.getFooterHint());
    }

    public void clearPages() {
        metadataByKey.clear();
        sidebarPanel.clearNavItems();
        contentPanel.clearPages();
    }

    public void setUserDisplay(String userDisplay) {
        topBarPanel.setUserDisplay(userDisplay);
    }

    public void setLogoutAction(Runnable onLogout) {
        sidebarPanel.setLogoutAction(onLogout);
    }

    public SidebarPanel getSidebarPanel() {
        return sidebarPanel;
    }

    public TopBarPanel getTopBarPanel() {
        return topBarPanel;
    }

    public ContentPanel getContentPanel() {
        return contentPanel;
    }

    private static final class PageMetadata {

        private final String key;
        private final String navLabel;
        private final String breadcrumb;
        private final String eyebrow;
        private final String title;
        private final String subtitle;
        private final String footerHint;

        private PageMetadata(
                String key,
                String navLabel,
                String breadcrumb,
                String eyebrow,
                String title,
                String subtitle,
                String footerHint) {
            this.key = key;
            this.navLabel = navLabel;
            this.breadcrumb = breadcrumb;
            this.eyebrow = eyebrow;
            this.title = title;
            this.subtitle = subtitle;
            this.footerHint = footerHint;
        }

        public String getKey() {
            return key;
        }

        public String getNavLabel() {
            return navLabel;
        }

        public String getBreadcrumb() {
            return breadcrumb;
        }

        public String getEyebrow() {
            return eyebrow;
        }

        public String getTitle() {
            return title;
        }

        public String getSubtitle() {
            return subtitle;
        }

        public String getFooterHint() {
            return footerHint;
        }
    }
}
