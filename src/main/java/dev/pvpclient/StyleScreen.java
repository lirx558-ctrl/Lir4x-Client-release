package dev.pvpclient;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class StyleScreen extends Screen {
    public StyleScreen() {
        super(Text.literal("Стиль и HUD"));
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        button("Стиль меню: " + Theme.current().name(), 10, () -> {
            c.theme = Math.floorMod(c.theme + 1, Theme.ALL.length);
            clearAndInit();
        });
        button("Цвет меню", 46, () -> client.setScreen(new ColorScreen(this, "Цвет меню",
                Theme.accentColor(), v -> c.accent = v)));
        button("Цвет текста HUD", 70, () -> client.setScreen(new ColorScreen(this, "Цвет HUD", c.hudColor, v -> {
            c.hudColor = v;
            c.hudColors.clear();
        })));
        addDrawableChild(new ValueSlider(width / 2 - 100, 108, 200, "Фон HUD, %", 0f, 100f, c.hudBackground,
                v -> c.hudBackground = Math.round(v)));
        button("Тень текста: " + (c.hudShadow ? "§aВКЛ" : "§cВЫКЛ"), 132, () -> {
            c.hudShadow = !c.hudShadow;
            clearAndInit();
        });
        button("Радужный HUD: " + (c.hudChroma ? "§aВКЛ" : "§cВЫКЛ"), 156, () -> {
            c.hudChroma = !c.hudChroma;
            clearAndInit();
        });
        button("Расставить элементы", 180, () -> client.setScreen(new HudEditScreen()));
        button("Готово", 204, this::close);
    }

    private void button(String text, int y, Runnable run) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> run.run())
                .dimensions(width / 2 - 100, y, 200, 20).build());
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(new MenuScreen());
    }
}
