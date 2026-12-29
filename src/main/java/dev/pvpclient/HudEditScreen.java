package dev.pvpclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class HudEditScreen extends Screen {
    private final Set<Hud.Element> selected = new LinkedHashSet<>();
    private boolean moving, banding;
    private double lastX, lastY, startX, startY;

    public HudEditScreen() {
        super(Text.literal("HUD"));
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Выделить всё"), b -> selected.addAll(visible()))
                .dimensions(width / 2 - 154, height - 24, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет"), b -> pickColor())
                .dimensions(width / 2 - 50, height - 24, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(width / 2 + 54, height - 24, 100, 20).build());
    }

    private static List<Hud.Element> visible() {
        List<Hud.Element> list = new ArrayList<>();
        for (Hud.Element e : Hud.ELEMENTS.values()) if (Config.on(e.module())) list.add(e);
        return list;
    }

    private static int w(Hud.Element e) {
        return Math.round(e.w() * Hud.scale(e) * Hud.stretchX(e));
    }

    private static int h(Hud.Element e) {
        return Math.round(e.h() * Hud.scale(e) * Hud.stretchY(e));
    }

    private Hud.Element at(double mx, double my) {
        Hud.Element found = null;
        for (Hud.Element e : visible()) {
            int x = Hud.x(e), y = Hud.y(e);
            if (mx >= x && mx < x + w(e) && my >= y && my < y + h(e)) found = e;
        }
        return found;
    }

    private void pickColor() {
        if (selected.isEmpty()) return;
        String first = selected.iterator().next().module().name();
        int current = Config.INSTANCE.hudColors.getOrDefault(first, Config.INSTANCE.hudColor);
        List<Hud.Element> targets = new ArrayList<>(selected);
        client.setScreen(new ColorScreen(this, "Цвет HUD", current, rgb -> {
            for (Hud.Element e : targets) Config.INSTANCE.hudColors.put(e.module().name(), rgb);
        }));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        Hud.Element e = at(click.x(), click.y());
        boolean add = click.hasShift() || click.hasCtrlOrCmd();
        lastX = startX = click.x();
        lastY = startY = click.y();
        if (e == null) {
            if (!add) selected.clear();
            banding = true;
            return true;
        }
        if (add) {
            if (!selected.remove(e)) selected.add(e);
            return true;
        }
        if (!selected.contains(e)) {
            selected.clear();
            selected.add(e);
        }
        if (click.button() == 1) pickColor();
        else if (click.button() == 2) {
            for (Hud.Element s : selected) {
                Config.INSTANCE.hudColors.remove(s.module().name());
                Config.INSTANCE.hudScales.remove(s.module().name());
                Config.INSTANCE.positions.remove(s.module().name());
            }
        } else moving = true;
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (moving) {
            int mx = (int) (click.x() - lastX), my = (int) (click.y() - lastY);
            lastX += mx;
            lastY += my;
            // the whole group stops at the screen edge and keeps its shape
            for (Hud.Element e : selected) {
                mx = Math.max(-Hud.x(e), Math.min(mx, Math.max(0, width - w(e) - Hud.x(e))));
                my = Math.max(-Hud.y(e), Math.min(my, Math.max(0, height - h(e) - Hud.y(e))));
            }
            for (Hud.Element e : selected) {
                Config.INSTANCE.positions.put(e.module().name(), new int[]{Hud.x(e) + mx, Hud.y(e) + my});
            }
            return true;
        }
        if (banding) {
            lastX = click.x();
            lastY = click.y();
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (banding) {
            double x1 = Math.min(startX, lastX), x2 = Math.max(startX, lastX);
            double y1 = Math.min(startY, lastY), y2 = Math.max(startY, lastY);
            for (Hud.Element e : visible()) {
                if (Hud.x(e) < x2 && Hud.x(e) + w(e) > x1 && Hud.y(e) < y2 && Hud.y(e) + h(e) > y1) selected.add(e);
            }
        }
        moving = banding = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Hud.Element hovered = at(mouseX, mouseY);
        if (hovered == null) return false;
        for (Hud.Element e : selected.contains(hovered) ? selected : Set.of(hovered)) {
            if (e.module() == Module.SCOREBOARD_POSITION) continue; // the scoreboard can only be moved
            float s = Math.clamp(Hud.scale(e) + (float) Math.signum(vertical) * 0.1f, 0.5f, 3f);
            Config.INSTANCE.hudScales.put(e.module().name(), Math.round(s * 10) / 10f);
        }
        return true;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        for (Hud.Element e : visible()) {
            int x = Hud.x(e), y = Hud.y(e), w = w(e), h = h(e);
            boolean on = selected.contains(e);
            ctx.fill(x, y, x + w, y + h, 0x90000000);
            int edge = on ? Theme.accentColor() : 0x60FFFFFF;
            ctx.fill(x, y, x + w, y + 1, edge);
            ctx.fill(x, y + h - 1, x + w, y + h, edge);
            ctx.fill(x, y, x + 1, y + h, edge);
            ctx.fill(x + w - 1, y, x + w, y + h, edge);
            ctx.drawTextWithShadow(textRenderer, e.module().title, x + 3, y + 2, 0xFFFFFFFF);
        }
        if (banding) {
            ctx.fill((int) Math.min(startX, lastX), (int) Math.min(startY, lastY),
                    (int) Math.max(startX, lastX), (int) Math.max(startY, lastY), 0x3055AAFF);
        }
        String help = "Рамкой или Shift+клик - выделить несколько | колёсико - размер | ПКМ - цвет | СКМ - сброс";
        ctx.drawTextWithShadow(textRenderer, help, width / 2 - textRenderer.getWidth(help) / 2, height - 36, 0xFFFFFF55);
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(new MenuScreen());
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
