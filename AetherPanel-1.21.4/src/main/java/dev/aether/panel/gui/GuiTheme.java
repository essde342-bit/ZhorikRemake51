package dev.aether.panel.gui;

import dev.aether.panel.PanelConfig;

public final class GuiTheme {
    public static final int PANEL = 0xE6131317;
    // Glass: translucent cool tint, brighter at the top, light rim along the edge.
    public static final int GLASS_TOP = 0x9E1C2433;
    public static final int GLASS_BOTTOM = 0xC20A0E15;
    public static final int GLASS_SHEEN = 0x2EFFFFFF;
    public static final int GLASS_EDGE_TOP = 0x66FFFFFF;
    public static final int GLASS_EDGE_BOTTOM = 0x14FFFFFF;
    public static final int TRACK_OFF = 0x33FFFFFF;
    public static final int GLASS = 0xFF101014;
    public static final int HEADER = 0x33000000;
    public static final int SHADOW = 0x99000000;
    public static final int OVERLAY = 0x40000000;
    public static final int ROW = 0x0FFFFFFF;
    public static final int ROW_HOVER = 0x1CFFFFFF;
    public static final int TRACK = 0x24FFFFFF;
    public static final int TEXT = 0xFFEDEDF0;
    public static final int TEXT_DIM = 0xFF8E8E99;
    public static final int TITLE = 0xFFB4B4BE;

    private static final int[] ACCENTS = {
            0xFFE5484D, 0xFF3E8CF5, 0xFF8E5CF7,
            0xFF3DBE7A, 0xFFF0883E, 0xFFEC5FA8
    };
    private static final String[] ACCENT_NAMES = {
            "RED", "BLUE", "PURPLE", "GREEN", "ORANGE", "PINK"
    };

    private GuiTheme() {
    }

    public static int accent() {
        int index = Math.max(0, Math.min(ACCENTS.length - 1, PanelConfig.accentIndex));
        return ACCENTS[index];
    }

    static int accent(int index) {
        return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, index))];
    }

    static String accentName(int index) {
        return ACCENT_NAMES[Math.max(0, Math.min(ACCENT_NAMES.length - 1, index))];
    }

    static int accentCount() {
        return ACCENTS.length;
    }

    public static int alpha(int color, float alpha) {
        int a = Math.round((color >>> 24) * Math.max(0.0f, Math.min(1.0f, alpha)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    static int mix(int from, int to, float t) {
        float amount = Math.max(0.0f, Math.min(1.0f, t));
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = (from >>> shift) & 0xFF;
            int b = (to >>> shift) & 0xFF;
            result |= Math.round(a + (b - a) * amount) << shift;
        }
        return result;
    }
}
