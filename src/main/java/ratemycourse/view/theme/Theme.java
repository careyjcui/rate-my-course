package ratemycourse.view.theme;

import java.awt.Color;
import java.awt.Font;

/** Local presentation tokens. Logical fonts follow the platform's installed font mappings. */
public final class Theme {
    public static final Color NAVY = new Color(0x142D52);
    public static final Color BLUE = new Color(0x245AD3);
    public static final Color CANVAS = new Color(0xF1F5F9);
    public static final Color PAPER = Color.WHITE;
    public static final Color INK = new Color(0x0F172A);
    public static final Color MUTED = new Color(0x526379);
    public static final Color LINE = new Color(0xD8E1EB);
    public static final Color FIELD_EDGE = new Color(0x8596AC);
    public static final Color TINT = new Color(0xEBF2FF);
    public static final Color SUCCESS = new Color(0x166534);
    public static final Color WARNING = new Color(0x92400E);
    public static final Color ERROR = new Color(0xB91C1C);

    public static final int XS = 4;
    public static final int SM = 8;
    public static final int MD = 12;
    public static final int LG = 16;
    public static final int XL = 24;
    public static final int CONTROL = 36;
    public static final int RADIUS = 14;

    public static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    public static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
    public static final Font LABEL = SMALL.deriveFont(Font.BOLD);
    public static final Font ACTION = BODY.deriveFont(Font.BOLD, 14f);
    public static final Font SECTION = BODY.deriveFont(Font.BOLD, 18f);
    public static final Font TITLE = new Font(Font.SERIF, Font.BOLD, 32);

    private Theme() {
    }
}
