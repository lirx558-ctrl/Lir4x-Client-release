package dev.pvpclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class SkinScreen extends Screen {
    private String message = "Перетащи PNG 64x64 или папку (скинпак)";

    public SkinScreen() {
        super(Text.literal("Скин"));
    }

    private int page;

    @Override
    protected void init() {
        List<String> files = new java.util.ArrayList<>();
        files.add("");
        files.addAll(Skins.files());
        int per = Math.max(1, (height - 100) / 22);
        int pages = (files.size() + per - 1) / per;
        page = Math.floorMod(page, pages);
        for (int i = 0; i < per && page * per + i < files.size(); i++) {
            String f = files.get(page * per + i);
            String label = f.isEmpty() ? "обычный" : f.replace(".png", "");
            button((f.equals(Config.INSTANCE.skinFile) ? "§a▶ " : "") + label, 30 + i * 22, () -> select(f));
        }
        button("Страница " + (page + 1) + "/" + pages, height - 68, () -> {
            page++;
            clearAndInit();
        });
        button("Руки: " + (Config.INSTANCE.skinSlim ? "тонкие" : "обычные"), height - 46, () -> {
            Config.INSTANCE.skinSlim = !Config.INSTANCE.skinSlim;
            Config.save();
            clearAndInit();
        });
        button("Готово", height - 24, this::close);
    }

    private void button(String text, int y, Runnable run) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> run.run())
                .dimensions(width / 2 - 100, y, 200, 20).build());
    }

    private void select(String file) {
        Config.INSTANCE.skinFile = file;
        message = Skins.reload() ? "Готово. F5 - посмотреть на себя" : "Это не скин 64x64";
        Config.save();
        clearAndInit();
    }

    /** A dropped folder becomes a skin pack, single PNGs go to the root. */
    @Override
    public void onFilesDropped(List<Path> paths) {
        String last = null;
        try {
            for (Path path : paths) {
                boolean folder = Files.isDirectory(path);
                Path target = folder ? Skins.FOLDER.resolve(path.getFileName().toString()) : Skins.FOLDER;
                Files.createDirectories(target);
                List<Path> pngs;
                try (var stream = folder ? Files.list(path) : java.util.stream.Stream.of(path)) {
                    pngs = stream.filter(p -> p.toString().toLowerCase().endsWith(".png")).toList();
                }
                for (Path png : pngs) {
                    Path copy = target.resolve(png.getFileName().toString());
                    Files.copy(png, copy, StandardCopyOption.REPLACE_EXISTING);
                    last = Skins.FOLDER.relativize(copy).toString().replace('\\', '/');
                }
            }
        } catch (IOException e) {
            message = "Не получилось скопировать файл";
        }
        if (last != null) select(last);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, message, width / 2 - textRenderer.getWidth(message) / 2, 14, 0xFFFFFF55);
    }

    @Override
    public void close() {
        client.setScreen(new MenuScreen());
    }
}
