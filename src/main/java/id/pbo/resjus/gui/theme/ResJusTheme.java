package id.pbo.resjus.gui.theme;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.border.Border;

/**
 * Token desain visual ResJus berdasarkan Sistem Desain dan DESIGN.md.
 */
public final class ResJusTheme {

    // Warna utama dan netral
    public static final Color DARK_GREEN = new Color(0x0E3B2B);
    public static final Color PRIMARY_GREEN = new Color(0x166B4D);
    public static final Color SECONDARY_GREEN = new Color(0x165B44);
    public static final Color ACCENT_YELLOW = new Color(0xF8DB67);
    public static final Color WORKSPACE_BG = new Color(0xF4F7F3);
    public static final Color DANGER_RED = new Color(0x8D273B);
    public static final Color DANGER_RED_HOVER = new Color(0x731E2F);

    public static final Color SURFACE_WHITE = Color.WHITE;
    public static final Color BORDER_SUBTLE = new Color(0xD9E2DC);
    public static final Color BORDER_STRONG = new Color(0xB8C7BE);
    public static final Color TEXT_PRIMARY = new Color(0x14261C);
    public static final Color TEXT_SECONDARY = new Color(0x5C6B63);
    public static final Color TEXT_ON_DARK = Color.WHITE;
    public static final Color TEXT_ON_DARK_MUTED = new Color(0x9BB8AA);
    public static final Color SIDEBAR_DIVIDER = new Color(0x235240);

    // Warna status, alert, dan tabel
    public static final Color SOFT_GREEN_BG = new Color(0xE3F1E8);
    public static final Color SOFT_GREEN_BORDER = new Color(0xBFE0CC);
    public static final Color SOFT_RED_BG = new Color(0xFBE9EC);
    public static final Color SOFT_RED_BORDER = new Color(0xE7BDC5);
    public static final Color SOFT_BLUE_BG = new Color(0xDCEAF7);
    public static final Color SOFT_BLUE_TEXT = new Color(0x1E4E79);
    public static final Color SOFT_YELLOW_BG = new Color(0xFDF0C4);
    public static final Color SOFT_YELLOW_TEXT = new Color(0x7A5901);
    public static final Color DISABLED_BG = new Color(0xECEFEF);
    public static final Color DISABLED_TEXT = new Color(0x8A9991);
    public static final Color TABLE_HEADER_BG = new Color(0xEEF3EF);
    public static final Color TABLE_GRID = new Color(0xE6ECE8);
    public static final Color TABLE_SELECTION_BG = new Color(0xE3F1E8);

    // Skala tipografi (12 / 14 / 20 / 32 px sesuai sistem desain)
    public static final int FONT_SIZE_SM = 12;
    public static final int FONT_SIZE_BODY = 14;
    public static final int FONT_SIZE_SECTION = 20;
    public static final int FONT_SIZE_HERO = 32;

    // Skala spasi (4 / 8 / 12 / 16 / 24 / 32 px)
    public static final int SPACE_4 = 4;
    public static final int SPACE_8 = 8;
    public static final int SPACE_12 = 12;
    public static final int SPACE_16 = 16;
    public static final int SPACE_24 = 24;
    public static final int SPACE_32 = 32;

    // Radius dan ketebalan fokus
    public static final int RADIUS_SM = 8;
    public static final int RADIUS_MD = 12;
    public static final int FOCUS_BORDER_WIDTH = 2;

    // Dimensi komponen shell dan kontrol
    public static final int SIDEBAR_WIDTH = 224;
    public static final int TOPBAR_HEIGHT = 56;
    public static final int CONTROL_HEIGHT = 38;
    public static final int TABLE_ROW_HEIGHT = 38;
    public static final Dimension FRAME_MIN_SIZE = new Dimension(1024, 680);
    public static final Dimension FRAME_DEFAULT_SIZE = new Dimension(1280, 800);

    private static final String FONT_FAMILY = resolveFontFamily();

    private ResJusTheme() {
    }

    private static String resolveFontFamily() {
        try {
            String[] families = GraphicsEnvironment
                    .getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames();
            for (String family : families) {
                if ("Inter".equalsIgnoreCase(family)) {
                    return family;
                }
            }
        } catch (RuntimeException ignored) {
            // Gunakan fallback sans-serif sistem bila environment font tidak tersedia
        }
        return Font.SANS_SERIF;
    }

    public static String getFontFamily() {
        return FONT_FAMILY;
    }

    public static Font fontRegular(int size) {
        return new Font(FONT_FAMILY, Font.PLAIN, size);
    }

    public static Font fontBold(int size) {
        return new Font(FONT_FAMILY, Font.BOLD, size);
    }

    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static Border padding(int all) {
        return BorderFactory.createEmptyBorder(all, all, all, all);
    }

    public static Insets controlInsets() {
        return new Insets(SPACE_8, SPACE_12, SPACE_8, SPACE_12);
    }
}
