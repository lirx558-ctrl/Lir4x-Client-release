package dev.pvpclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/** Settings of one module, opened with a right click in the menu. */
public class ModuleScreen extends Screen {
    private final Module module;
    private int y;

    public ModuleScreen(Module module) {
        super(Text.literal(module.title));
        this.module = module;
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        y = 34;
        button(Config.on(module) ? "§aВключено" : "§cВыключено", () -> Config.toggle(module));
        String id = module.name();
        if (Hud.ELEMENTS.containsKey(module)) {
            slider("Размер", 0.5f, 3f, c.hudScales.getOrDefault(id, 1f), v -> c.hudScales.put(id, v));
            color("Цвет текста", c.hudColors.getOrDefault(id, c.hudColor), v -> c.hudColors.put(id, v));
            button("Переместить", () -> client.setScreen(new HudEditScreen()));
        }
        switch (module) {
            case ZOOM -> slider("Приближение (меньше = сильнее)", 0.1f, 0.8f, c.zoomFactor, v -> c.zoomFactor = v);
            case HIT_COLOR -> {
                color("Цвет удара", c.hitColor, v -> c.hitColor = v);
                slider("Сила цвета, %", 0f, 100f, c.hitStrength, v -> c.hitStrength = Math.round(v));
            }
            case CROSSHAIR -> {
                color("Цвет прицела", c.crosshairColor, v -> c.crosshairColor = v);
                slider("Длина", 1f, 12f, c.crosshairSize, v -> c.crosshairSize = Math.round(v));
                slider("Зазор", 0f, 10f, c.crosshairGap, v -> c.crosshairGap = Math.round(v));
            }
            case BLOCK_OUTLINE -> color("Цвет обводки", c.outlineColor, v -> c.outlineColor = v);
            case SHIELD_COLOR -> {
                color("Обычный щит", c.shieldNormal, v -> c.shieldNormal = v);
                color("Щит поднят", c.shieldUp, v -> c.shieldUp = v);
                color("Щит сбит", c.shieldBroken, v -> c.shieldBroken = v);
            }
            case TEAMMATES -> color("Цвет тиммейта", c.friendColor, v -> c.friendColor = v);
            case ARMOR_ICON -> slider("Показывать ниже, %", 5f, 50f, c.armorIconPercent, v -> c.armorIconPercent = Math.round(v));
            case LOW_HP -> slider("Порог здоровья", 2f, 18f, c.lowHp, v -> c.lowHp = Math.round(v));
            case LOW_FIRE -> slider("Опустить огонь", 0f, 0.5f, c.fireHeight, v -> c.fireHeight = v);
            case LOW_HANDS -> slider("Опустить руки", 0f, 0.5f, c.handsHeight, v -> c.handsHeight = v);
            case ARMOR_TINT -> button("Красить и свою броню: " + (c.tintOwnArmor ? "§aДА" : "§cНЕТ"),
                    () -> c.tintOwnArmor = !c.tintOwnArmor);
            case HIGHLIGHTER -> {
                button("Выбрать предметы и цвета", () -> client.setScreen(new HighlightScreen()));
                slider("Яркость фона, %", 10f, 100f, c.highlightAlpha, v -> c.highlightAlpha = Math.round(v));
                button("Булава по чарам: " + (c.highlightMace ? "§aДА" : "§cНЕТ"),
                        () -> c.highlightMace = !c.highlightMace);
            }
            case VIEW_MODEL, STRETCH -> button("Ползунки", () -> client.setScreen(new ViewScreen()));
            case ITEM_SIZE -> button("Выбрать предметы", () -> client.setScreen(new ItemScreen()));
            case AUTO_TEXT -> button("Сообщения и кнопки", () -> client.setScreen(new AutoTextScreen()));
            default -> {}
        }
        button("Назад", this::close);
    }

    private void add(net.minecraft.client.gui.widget.ClickableWidget widget) {
        addDrawableChild(widget);
        y += 23;
    }

    private void button(String text, Runnable run) {
        add(ButtonWidget.builder(Text.literal(text), b -> {
            run.run();
            // the action may have opened another screen
            if (client.currentScreen == this) clearAndInit();
        }).dimensions(width / 2 - 100, y, 200, 20).build());
    }

    private void slider(String label, float min, float max, float value, Consumer<Float> setter) {
        add(new ValueSlider(width / 2 - 100, y, 200, label, min, max, value, setter));
    }

    private void color(String label, int current, Consumer<Integer> setter) {
        button(label + ": §l" + String.format("%06X", current),
                () -> client.setScreen(new ColorScreen(this, label, current, setter)));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Theme.round(ctx, width / 2 - 112, 6, 224, y - 2, Theme.current().panel());
        ctx.fill(width / 2 - 100, 28, width / 2 + 100, 29, Theme.accentColor());
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, module.title, width / 2 - textRenderer.getWidth(module.title) / 2, 15, 0xFFFFFFFF);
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
