package dev.pvpclient;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

public class SettingsScreen extends Screen {
    public SettingsScreen() {
        super(Text.literal("Цвета"));
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        color("Цвет удара", 30, c.hitColor, v -> c.hitColor = v);
        color("Цвет прицела", 54, c.crosshairColor, v -> c.crosshairColor = v);
        color("Цвет обводки блока", 78, c.outlineColor, v -> c.outlineColor = v);
        addDrawableChild(new ValueSlider(width / 2 - 100, 102, 200, "Сила цвета удара, %", 0f, 100f, c.hitStrength,
                v -> c.hitStrength = Math.round(v)));
        button("Готово", 134, this::close);
    }

    private void color(String label, int y, int current, Consumer<Integer> setter) {
        button(label + ": " + String.format("%06X", current), y,
                () -> client.setScreen(new ColorScreen(this, label, current, setter)));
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
