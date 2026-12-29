package dev.pvpclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pick an item, then click a colour for its background. */
public class HighlightScreen extends Screen {
    private static final int COLS = 12, ROWS = 6, CELL = 20, TOP = 34;
    private final List<Item> shown = new ArrayList<>();
    private Item selected;
    private int scroll;

    public HighlightScreen() {
        super(Text.literal("Хайлайтер"));
    }

    @Override
    protected void init() {
        TextFieldWidget search = new TextFieldWidget(textRenderer, width / 2 - 120, 8, 240, 20, Text.empty());
        search.setChangedListener(this::filter);
        addDrawableChild(search);
        filter("");
        int y = TOP + ROWS * CELL + 18;
        button("Убрать цвет", -154, y + 22, () -> paint(null));
        button("Свой цвет", -50, y + 22, () -> {
            if (selected == null) return;
            Item item = selected;
            Integer now = colorOf(item);
            client.setScreen(new ColorScreen(this, "Цвет фона", now == null ? 0x55FF55 : now, v ->
                    Config.INSTANCE.highlights.put(Registries.ITEM.getId(item).toString(), v)));
        });
        button("Готово", 54, y + 22, this::close);
    }

    private void button(String text, int dx, int y, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run())
                .dimensions(width / 2 + dx, y, 100, 20).build());
    }

    private void filter(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        shown.clear();
        for (Item item : Registries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (stack.isEmpty()) continue;
            if (Registries.ITEM.getId(item).getPath().contains(q)
                    || stack.getName().getString().toLowerCase(Locale.ROOT).contains(q)) shown.add(item);
        }
        scroll = 0;
    }

    private static final int[] PALETTE = {0xFF2222, 0xFF6622, 0xFFAA00, 0xFFEE22, 0x55EE33, 0x11AA88,
            0x22EEDD, 0x2299FF, 0x3344EE, 0x8822EE, 0xFF44FF, 0xFF99BB, 0xEEEEEE, 0x222222};

    private Integer colorOf(Item item) {
        return Config.INSTANCE.highlights.get(Registries.ITEM.getId(item).toString());
    }

    private void paint(Integer color) {
        if (selected == null) return;
        String id = Registries.ITEM.getId(selected).toString();
        if (color == null) Config.INSTANCE.highlights.remove(id);
        else Config.INSTANCE.highlights.put(id, color);
        Config.save();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int left = width / 2 - COLS * CELL / 2;
        for (int i = 0; i < COLS * ROWS && scroll * COLS + i < shown.size(); i++) {
            Item item = shown.get(scroll * COLS + i);
            int x = left + i % COLS * CELL, y = TOP + i / COLS * CELL;
            Integer color = colorOf(item);
            ctx.fill(x, y, x + 19, y + 19, item == selected ? 0xFFFFFFFF : 0x40FFFFFF);
            if (color != null) ctx.fill(x + 1, y + 1, x + 18, y + 18, 0xFF000000 | color);
            ctx.drawItem(new ItemStack(item), x + 1, y + 1);
        }
        String info = selected == null ? "Выбери предмет, потом цвет"
                : new ItemStack(selected).getName().getString();
        ctx.drawTextWithShadow(textRenderer, info, left, TOP + ROWS * CELL + 4, 0xFFFFFFFF);
        for (int i = 0; i < PALETTE.length; i++) {
            ctx.fill(left + i * 17, paletteY(), left + i * 17 + 15, paletteY() + 15, 0xFF000000 | PALETTE[i]);
        }
    }

    private static int paletteY() {
        return TOP + ROWS * CELL + 18;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int left = width / 2 - COLS * CELL / 2;
        if (click.y() >= paletteY() && click.y() < paletteY() + 15 && click.x() >= left) {
            int swatch = (int) (click.x() - left) / 17;
            if (swatch < PALETTE.length) {
                paint(PALETTE[swatch]);
                return true;
            }
        }
        int col = (int) Math.floor((click.x() - left) / CELL);
        int row = (int) Math.floor((click.y() - TOP) / CELL);
        int i = (scroll + row) * COLS + col;
        if (col >= 0 && col < COLS && row >= 0 && row < ROWS && i < shown.size()) {
            selected = shown.get(i);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int max = Math.max(0, (shown.size() + COLS - 1) / COLS - ROWS);
        scroll = Math.clamp(scroll - (int) Math.signum(vertical), 0, max);
        return true;
    }

    @Override
    public void close() {
        client.setScreen(new MenuScreen());
    }
}
