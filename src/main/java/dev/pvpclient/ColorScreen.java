package dev.pvpclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.awt.Color;
import java.util.function.Consumer;

/** Palette: a saturation/brightness square, a hue bar and a hex field. */
public class ColorScreen extends Screen {
    private static final int SIZE = 128, CELL = 4, TOP = 24;
    private final Screen parent;
    private final Consumer<Integer> setter;
    private final float[] hsb = new float[3];
    private TextFieldWidget hex;
    private int rgb;
    private int dragging; // 0 none, 1 square, 2 hue bar
    private boolean syncing;

    public ColorScreen(Screen parent, String title, int initial, Consumer<Integer> setter) {
        super(Text.literal(title));
        this.parent = parent;
        this.setter = setter;
        this.rgb = initial & 0xFFFFFF;
        Color.RGBtoHSB(rgb >> 16, (rgb >> 8) & 255, rgb & 255, hsb);
    }

    @Override
    protected void init() {
        hex = new TextFieldWidget(textRenderer, width / 2 - 64, TOP + SIZE + 22, 80, 20, Text.empty());
        hex.setMaxLength(6);
        hex.setText(String.format("%06X", rgb));
        hex.setChangedListener(s -> {
            if (syncing || !s.matches("[0-9a-fA-F]{6}")) return;
            rgb = Integer.parseInt(s, 16);
            Color.RGBtoHSB(rgb >> 16, (rgb >> 8) & 255, rgb & 255, hsb);
            setter.accept(rgb);
        });
        addDrawableChild(hex);
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(width / 2 - 64, TOP + SIZE + 46, SIZE, 20).build());
    }

    private int left() {
        return width / 2 - SIZE / 2;
    }

    private void pick(double mx, double my) {
        float fx = Math.clamp((float) (mx - left()) / SIZE, 0f, 1f);
        if (dragging == 1) {
            hsb[1] = fx;
            hsb[2] = 1f - Math.clamp((float) (my - TOP) / SIZE, 0f, 1f);
        } else if (dragging == 2) {
            hsb[0] = fx * 0.999f;
        }
        rgb = Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
        setter.accept(rgb);
        syncing = true;
        hex.setText(String.format("%06X", rgb));
        syncing = false;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        boolean inX = click.x() >= left() && click.x() < left() + SIZE;
        if (inX && click.y() >= TOP && click.y() < TOP + SIZE) dragging = 1;
        else if (inX && click.y() >= TOP + SIZE + 6 && click.y() < TOP + SIZE + 18) dragging = 2;
        else return super.mouseClicked(click, doubled);
        pick(click.x(), click.y());
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging == 0) return super.mouseDragged(click, dx, dy);
        pick(click.x(), click.y());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = 0;
        return super.mouseReleased(click);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = left();
        Theme.round(ctx, x - 8, 6, SIZE + 16, TOP + SIZE + 66, Theme.current().panel());
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, getTitle(), width / 2 - textRenderer.getWidth(getTitle().getString()) / 2, 12, 0xFFFFFFFF);
        for (int i = 0; i < SIZE; i += CELL) {
            for (int k = 0; k < SIZE; k += CELL) {
                ctx.fill(x + i, TOP + k, x + i + CELL, TOP + k + CELL,
                        0xFF000000 | Color.HSBtoRGB(hsb[0], (float) i / SIZE, 1f - (float) k / SIZE));
            }
            ctx.fill(x + i, TOP + SIZE + 6, x + i + CELL, TOP + SIZE + 18, 0xFF000000 | Color.HSBtoRGB((float) i / SIZE, 1f, 1f));
        }
        int px = x + (int) (hsb[1] * (SIZE - 1)), py = TOP + (int) ((1f - hsb[2]) * (SIZE - 1));
        ctx.fill(px - 3, py - 3, px + 4, py + 4, 0xFF000000);
        ctx.fill(px - 2, py - 2, px + 3, py + 3, 0xFFFFFFFF);
        ctx.fill(px - 1, py - 1, px + 2, py + 2, 0xFF000000 | rgb);
        int hx = x + (int) (hsb[0] * SIZE);
        ctx.fill(hx - 1, TOP + SIZE + 4, hx + 2, TOP + SIZE + 20, 0xFFFFFFFF);
        ctx.fill(width / 2 + 24, TOP + SIZE + 22, width / 2 + 64, TOP + SIZE + 42, 0xFF000000 | rgb);
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
