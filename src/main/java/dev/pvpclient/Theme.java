package dev.pvpclient;

import net.minecraft.client.gui.DrawContext;

/** Menu looks in the spirit of popular clients. */
public record Theme(String name, int panel, int card, int hover, int on, int off, int onText, int accent, boolean list) {
    public static final Theme[] ALL = {
            new Theme("Лунный", 0xD0101820, 0xF01B2836, 0xF0263A4F, 0xFF2D7DD2, 0xFF2B3947, 0xFFFFFFFF, 0x3FA7FF, false),
            new Theme("Перо", 0xD00C0D10, 0xF0141619, 0xF02A2D33, 0xFF1F6B2A, 0xFF33363C, 0xFF7CFF8A, 0xE0353B, false),
            new Theme("Лаби (список)", 0xC0000000, 0xC0181818, 0xE0303030, 0xFF2E8B57, 0xFF5A2A2A, 0xFFFFFFFF, 0xF5A623, true),
    };

    public static Theme current() {
        return ALL[Math.floorMod(Config.INSTANCE.theme, ALL.length)];
    }

    /** Rectangle with soft corners. */
    public static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 3, y, x + w - 3, y + 1, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        ctx.fill(x, y + 3, x + w, y + h - 3, color);
        ctx.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }

    /** On/off switch, 24x12. */
    public static void toggle(DrawContext ctx, int x, int y, boolean on) {
        round(ctx, x, y, 24, 12, on ? current().on() : current().off());
        round(ctx, on ? x + 13 : x + 1, y + 1, 10, 10, 0xFFFFFFFF);
    }

    public static int accentColor() {
        int custom = Config.INSTANCE.accent;
        return 0xFF000000 | (custom < 0 ? current().accent() : custom);
    }
}
