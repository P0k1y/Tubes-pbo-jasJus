package id.pbo.resjus.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.Border;

import id.pbo.resjus.gui.component.ActionButton;
import id.pbo.resjus.gui.component.AlertBanner;
import id.pbo.resjus.gui.component.RoundedPanel;
import id.pbo.resjus.gui.component.StyledTextField;
import id.pbo.resjus.gui.theme.ResJusTheme;
import id.pbo.resjus.model.Pengguna;
import id.pbo.resjus.repository.PenggunaRepository;

/**
 * Layar login ResJus. Autentikasi berjalan di latar belakang dan hasil sukses
 * diserahkan kepada pemilik layar melalui callback.
 */
public class LoginPanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(LoginPanel.class.getName());
    private static final String INVALID_CREDENTIALS_MESSAGE = "Username atau kata sandi salah.";
    private static final String SERVICE_ERROR_MESSAGE =
            "Login tidak dapat diproses saat ini. Periksa koneksi lalu coba lagi.";

    public enum State {
        NORMAL,
        INPUT_INVALID,
        PROCESSING,
        INVALID_CREDENTIALS,
        SERVICE_ERROR
    }

    private final PenggunaRepository penggunaRepository;
    private final Consumer<Pengguna> onAuthenticated;

    private final StyledTextField usernameField;
    private final JPasswordField passwordField;
    private final ActionButton loginButton;
    private final AlertBanner feedbackBanner;
    private final JPanel processIndicator;
    private final JLabel processLabel;
    private final JProgressBar progressBar;

    private State state;
    private boolean passwordInvalid;
    private SwingWorker<Pengguna, Void> loginWorker;

    public LoginPanel(
            PenggunaRepository penggunaRepository,
            Consumer<Pengguna> onAuthenticated) {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("LoginPanel harus dibuat pada Event Dispatch Thread.");
        }

        this.penggunaRepository = Objects.requireNonNull(
                penggunaRepository,
                "PenggunaRepository tidak boleh null.");
        this.onAuthenticated = Objects.requireNonNull(
                onAuthenticated,
                "Callback autentikasi tidak boleh null.");

        usernameField = new StyledTextField(20, "Masukkan username");
        usernameField.setName("txtUsernameLogin");
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, ResJusTheme.CONTROL_HEIGHT));

        passwordField = new JPasswordField(20);
        passwordField.setName("txtPasswordLogin");
        passwordField.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        passwordField.setForeground(ResJusTheme.TEXT_PRIMARY);
        passwordField.setCaretColor(ResJusTheme.PRIMARY_GREEN);
        passwordField.setOpaque(true);
        passwordField.setPreferredSize(new Dimension(0, ResJusTheme.CONTROL_HEIGHT));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, ResJusTheme.CONTROL_HEIGHT));
        updatePasswordAppearance();

        loginButton = new ActionButton("Masuk", ActionButton.Variant.PRIMARY);
        loginButton.setName("btnLogin");
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        feedbackBanner = new AlertBanner();
        feedbackBanner.setName("bannerLogin");
        feedbackBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        feedbackBanner.setVisible(false);

        processLabel = new JLabel("Memeriksa akun...");
        processLabel.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        processLabel.setForeground(ResJusTheme.TEXT_SECONDARY);

        progressBar = new JProgressBar();
        progressBar.setName("progressLogin");
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(96, 8));
        progressBar.setBorderPainted(false);
        progressBar.setForeground(ResJusTheme.PRIMARY_GREEN);
        progressBar.setBackground(ResJusTheme.SOFT_GREEN_BG);

        processIndicator = new JPanel(new BorderLayout(ResJusTheme.SPACE_8, 0));
        processIndicator.setName("indikatorProsesLogin");
        processIndicator.setOpaque(false);
        processIndicator.add(progressBar, BorderLayout.WEST);
        processIndicator.add(processLabel, BorderLayout.CENTER);
        processIndicator.setVisible(false);

        setName("loginPanel");
        setLayout(new GridBagLayout());
        setBackground(ResJusTheme.WORKSPACE_BG);
        add(buatPanelBrand(), batasPanel(true));
        add(buatPanelForm(), batasPanel(false));

        loginButton.addActionListener(event -> mulaiLogin());
        passwordField.addActionListener(event -> mulaiLogin());
        passwordField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                updatePasswordAppearance();
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                updatePasswordAppearance();
            }
        });

        state = State.NORMAL;
    }

    private GridBagConstraints batasPanel(boolean brand) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.weighty = 1.0;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.gridx = brand ? 0 : 1;
        constraints.weightx = brand ? 0.42 : 0.58;
        return constraints;
    }

    private JPanel buatPanelBrand() {
        JPanel brand = new JPanel(new BorderLayout(0, ResJusTheme.SPACE_24));
        brand.setBackground(ResJusTheme.DARK_GREEN);
        brand.setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_32,
                ResJusTheme.SPACE_32,
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_32));

        JLabel wordmark = new JLabel("ResJus");
        wordmark.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SECTION));
        wordmark.setForeground(ResJusTheme.TEXT_ON_DARK);
        JLabel tagline = new JLabel("JAS JUS / POS");
        tagline.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        tagline.setForeground(ResJusTheme.TEXT_ON_DARK_MUTED);

        JPanel brandHeader = new JPanel();
        brandHeader.setOpaque(false);
        brandHeader.setLayout(new BoxLayout(brandHeader, BoxLayout.Y_AXIS));
        brandHeader.add(wordmark);
        brandHeader.add(tagline);

        JPanel headline = new JPanel();
        headline.setOpaque(false);
        headline.setLayout(new BoxLayout(headline, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("SISTEM KASIR RESTORAN");
        eyebrow.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        eyebrow.setForeground(ResJusTheme.ACCENT_YELLOW);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        headline.add(eyebrow);
        headline.add(Box.createVerticalStrut(ResJusTheme.SPACE_16));

        for (String line : new String[] { "Pesan.", "Bayar.", "Siapkan." }) {
            JLabel titleLine = new JLabel(line);
            titleLine.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_HERO + 16));
            titleLine.setForeground(ResJusTheme.TEXT_ON_DARK);
            titleLine.setAlignmentX(Component.LEFT_ALIGNMENT);
            headline.add(titleLine);
        }

        JLabel description = new JLabel("Satu alur dari kasir ke dapur.");
        description.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY + 2));
        description.setForeground(ResJusTheme.TEXT_ON_DARK_MUTED);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        headline.add(Box.createVerticalStrut(ResJusTheme.SPACE_16));
        headline.add(description);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footer.setOpaque(false);
        JLabel footerText = new JLabel("RESJUS  /  JAS JUS");
        footerText.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        footerText.setForeground(ResJusTheme.TEXT_ON_DARK_MUTED);
        footer.add(footerText);

        brand.add(brandHeader, BorderLayout.NORTH);
        brand.add(headline, BorderLayout.CENTER);
        brand.add(footer, BorderLayout.SOUTH);
        return brand;
    }

    private JPanel buatPanelForm() {
        JPanel areaForm = new JPanel(new GridBagLayout());
        areaForm.setBackground(ResJusTheme.WORKSPACE_BG);
        areaForm.setBorder(ResJusTheme.padding(
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_32,
                ResJusTheme.SPACE_24,
                ResJusTheme.SPACE_32));

        RoundedPanel card = RoundedPanel.createCard(new BorderLayout(0, ResJusTheme.SPACE_16));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ResJusTheme.BORDER_SUBTLE),
                ResJusTheme.padding(ResJusTheme.SPACE_24)));
        card.setPreferredSize(new Dimension(500, 440));

        JPanel contents = new JPanel();
        contents.setOpaque(false);
        contents.setLayout(new BoxLayout(contents, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("AKSES KARYAWAN");
        eyebrow.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        eyebrow.setForeground(ResJusTheme.PRIMARY_GREEN);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("Masuk ke ResJus");
        title.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_HERO));
        title.setForeground(ResJusTheme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Gunakan akun yang telah diberikan untuk mengakses aplikasi.");
        subtitle.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_BODY));
        subtitle.setForeground(ResJusTheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        contents.add(eyebrow);
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_8));
        contents.add(title);
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        contents.add(subtitle);
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_24));
        contents.add(buatLabelField("Username"));
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        contents.add(usernameField);
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        contents.add(buatLabelField("Kata sandi"));
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_4));
        contents.add(passwordField);
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_16));
        contents.add(feedbackBanner);
        contents.add(processIndicator);
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));
        contents.add(loginButton);
        contents.add(Box.createVerticalStrut(ResJusTheme.SPACE_12));

        JLabel accessHint = new JLabel("Hak akses mengikuti peran akun.");
        accessHint.setFont(ResJusTheme.fontRegular(ResJusTheme.FONT_SIZE_SM));
        accessHint.setForeground(ResJusTheme.TEXT_SECONDARY);
        accessHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        contents.add(accessHint);

        card.add(contents, BorderLayout.CENTER);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, 0, 0);
        areaForm.add(card, constraints);
        return areaForm;
    }

    private JLabel buatLabelField(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ResJusTheme.fontBold(ResJusTheme.FONT_SIZE_SM));
        label.setForeground(ResJusTheme.TEXT_SECONDARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void mulaiLogin() {
        if (loginWorker != null) {
            return;
        }

        resetFeedback();
        String username = usernameField.getText();
        char[] password = passwordField.getPassword();
        boolean usernameEmpty = username.isBlank();
        boolean passwordEmpty = password.length == 0;

        if (usernameEmpty || passwordEmpty) {
            Arrays.fill(password, '\0');
            if (usernameEmpty) {
                usernameField.setInvalid(true);
            }
            if (passwordEmpty) {
                passwordInvalid = true;
                updatePasswordAppearance();
            }
            tampilkanFeedback(
                    "Username dan kata sandi wajib diisi.",
                    AlertBanner.Type.WARNING,
                    State.INPUT_INVALID);
            if (usernameEmpty) {
                usernameField.requestFocusInWindow();
            } else {
                passwordField.requestFocusInWindow();
            }
            return;
        }

        aturSedangMemproses(true);
        loginWorker = new SwingWorker<>() {
            @Override
            protected Pengguna doInBackground() {
                try {
                    Pengguna pengguna = penggunaRepository.cariByUsername(username);
                    if (pengguna != null
                            && pengguna.cekLogin(pengguna.getUsername(), new String(password))) {
                        return pengguna;
                    }
                    return null;
                } finally {
                    Arrays.fill(password, '\0');
                }
            }

            @Override
            protected void done() {
                passwordField.setText("");
                loginWorker = null;
                aturSedangMemproses(false);

                try {
                    Pengguna pengguna = get();
                    if (pengguna == null) {
                        tampilkanFeedback(
                                INVALID_CREDENTIALS_MESSAGE,
                                AlertBanner.Type.ERROR,
                                LoginPanel.State.INVALID_CREDENTIALS);
                        return;
                    }
                    state = LoginPanel.State.NORMAL;
                    onAuthenticated.accept(pengguna);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    LOGGER.log(Level.WARNING, "Menunggu hasil autentikasi terinterupsi.", exception);
                    tampilkanFeedback(
                            SERVICE_ERROR_MESSAGE,
                            AlertBanner.Type.ERROR,
                            LoginPanel.State.SERVICE_ERROR);
                } catch (ExecutionException exception) {
                    LOGGER.log(Level.SEVERE, "Autentikasi pengguna gagal dijalankan.", exception.getCause());
                    tampilkanFeedback(
                            SERVICE_ERROR_MESSAGE,
                            AlertBanner.Type.ERROR,
                            LoginPanel.State.SERVICE_ERROR);
                }
            }
        };
        loginWorker.execute();
    }

    private void aturSedangMemproses(boolean processing) {
        usernameField.setEnabled(!processing);
        passwordField.setEnabled(!processing);
        loginButton.setEnabled(!processing);
        updatePasswordAppearance();
        processIndicator.setVisible(processing);
        if (processing) {
            state = State.PROCESSING;
        } else {
            processIndicator.setVisible(false);
        }
        revalidate();
        repaint();
    }

    private void resetFeedback() {
        usernameField.setInvalid(false);
        passwordInvalid = false;
        updatePasswordAppearance();
        feedbackBanner.setVisible(false);
        state = State.NORMAL;
    }

    private void tampilkanFeedback(String message, AlertBanner.Type type, State newState) {
        feedbackBanner.setAlert(message, type);
        feedbackBanner.setVisible(true);
        state = newState;
        revalidate();
        repaint();
    }

    private void updatePasswordAppearance() {
        Color background = passwordInvalid
                ? ResJusTheme.SOFT_RED_BG
                : (passwordField.isEnabled()
                        ? ResJusTheme.SURFACE_WHITE
                        : ResJusTheme.DISABLED_BG);
        Color borderColor = passwordInvalid
                ? ResJusTheme.DANGER_RED
                : (passwordField.isFocusOwner()
                        ? ResJusTheme.PRIMARY_GREEN
                        : ResJusTheme.BORDER_SUBTLE);
        int borderWidth = passwordInvalid || passwordField.isFocusOwner()
                ? ResJusTheme.FOCUS_BORDER_WIDTH
                : 1;
        Border line = BorderFactory.createLineBorder(borderColor, borderWidth, true);

        passwordField.setBackground(background);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                line,
                ResJusTheme.padding(
                        ResJusTheme.SPACE_8,
                        ResJusTheme.SPACE_12,
                        ResJusTheme.SPACE_8,
                        ResJusTheme.SPACE_12)));
    }

    public State getState() {
        return state;
    }

    public void reset() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("LoginPanel harus direset pada Event Dispatch Thread.");
        }
        if (loginWorker != null) {
            throw new IllegalStateException("Login tidak dapat direset saat autentikasi sedang berlangsung.");
        }

        usernameField.setText("");
        usernameField.setInvalid(false);
        passwordField.setText("");
        passwordInvalid = false;
        updatePasswordAppearance();
        feedbackBanner.setVisible(false);
        processIndicator.setVisible(false);
        usernameField.setEnabled(true);
        passwordField.setEnabled(true);
        loginButton.setEnabled(true);
        state = State.NORMAL;
        revalidate();
        repaint();
    }
}
