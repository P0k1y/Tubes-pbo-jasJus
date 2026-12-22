package id.pbo.resjus.gui;

import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.swing.JFrame;
import javax.swing.JPanel;

import id.pbo.resjus.gui.theme.ResJusTheme;

/**
 * Jendela utama tunggal aplikasi ResJus menggunakan RootPanel (CardLayout) dan WorkspacePanel.
 */
public class MainFrame extends JFrame {

    public static final String ROOT_WORKSPACE = "WORKSPACE";

    private final CardLayout rootLayout;
    private final JPanel rootPanel;
    private final WorkspacePanel workspacePanel;
    private final Map<String, JPanel> rootViews;

    public MainFrame() {
        this("ResJus - POS Desktop");
    }

    public MainFrame(String title) {
        super(title == null || title.isBlank() ? "ResJus - POS Desktop" : title);

        this.rootLayout = new CardLayout();
        this.rootPanel = new JPanel(rootLayout);
        this.workspacePanel = new WorkspacePanel();
        this.rootViews = new LinkedHashMap<>();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(ResJusTheme.FRAME_MIN_SIZE);
        setSize(ResJusTheme.FRAME_DEFAULT_SIZE);
        setLocationRelativeTo(null);

        addRootView(ROOT_WORKSPACE, workspacePanel);
        showRootView(ROOT_WORKSPACE);
        setContentPane(rootPanel);
    }

    public void addRootView(String key, JPanel view) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Key root view tidak boleh kosong.");
        }
        Objects.requireNonNull(view, "View tidak boleh null.");

        if (rootViews.containsKey(key)) {
            rootPanel.remove(rootViews.get(key));
        }

        rootViews.put(key, view);
        rootPanel.add(view, key);
    }

    public void showRootView(String key) {
        if (!rootViews.containsKey(key)) {
            throw new IllegalArgumentException("Root view tidak ditemukan: " + key);
        }
        rootLayout.show(rootPanel, key);
        rootPanel.revalidate();
        rootPanel.repaint();
    }

    public void registerWorkspacePage(
            String key,
            String navLabel,
            String breadcrumb,
            String eyebrow,
            String title,
            String subtitle,
            String footerHint,
            JPanel panel) {
        workspacePanel.registerPage(
                key,
                navLabel,
                breadcrumb,
                eyebrow,
                title,
                subtitle,
                footerHint,
                panel);
    }

    public void showWorkspacePage(String key) {
        showRootView(ROOT_WORKSPACE);
        workspacePanel.showPage(key);
    }

    public void setUserDisplay(String userDisplay) {
        workspacePanel.setUserDisplay(userDisplay);
    }

    public JPanel getRootPanel() {
        return rootPanel;
    }

    public WorkspacePanel getWorkspacePanel() {
        return workspacePanel;
    }
}
