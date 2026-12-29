package dev.pvpclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** One window: categories on the left, modules in the middle, their settings on the right. */
public class MenuScreen extends Screen {
    private static final String[] TABS = {"Все", "HUD", "PvP", "Вид"};
    private static final Set<Module> PVP = EnumSet.of(Module.TOGGLE_SPRINT, Module.COMBO, Module.REACH,
            Module.COUNTERS, Module.HIT_COLOR, Module.TARGET_ARMOR, Module.ARMOR_WARN, Module.LOW_HP,
            Module.NO_TOTEM, Module.ATTACK_CHARGE, Module.MACE_FALL, Module.AUTO_TEXT, Module.ARMOR_ICON,
            Module.COOLDOWN, Module.EFFECT_ENDING, Module.HIT_SOUND, Module.CRYSTAL_OPT, Module.ANCHOR_OPT,
            Module.SHIELD_COLOR, Module.TEAMMATES, Module.ARMOR_TINT,
            Module.ATTACK_BAR, Module.SWAP);
    private static final Set<Module> VISUAL = EnumSet.of(Module.ZOOM, Module.FULLBRIGHT, Module.CROSSHAIR,
            Module.ITEM_SIZE, Module.NO_HURTCAM, Module.LOW_FIRE, Module.NO_SCOREBOARD, Module.NO_BOSSBAR,
            Module.NO_RAIN, Module.LOW_HANDS, Module.FREELOOK, Module.BLOCK_OUTLINE, Module.NO_FOG,
            Module.VIEW_MODEL, Module.STRETCH, Module.HIGHLIGHTER, Module.ARMOR_TINT, Module.SHIELD_COLOR,
            Module.SCOREBOARD_POSITION, Module.MACE_COLOR);

    private static final String[] TOOL_NAMES = {"Расставить HUD", "Цвета", "Стиль", "Меч и растяг",
            "Предметы", "Гардероб", "Кнопки", "Auto Text"};
    private static final List<Supplier<Screen>> TOOLS = List.of(HudEditScreen::new, SettingsScreen::new,
            StyleScreen::new, ViewScreen::new, ItemScreen::new, SkinScreen::new, KeysScreen::new, AutoTextScreen::new);
    private static final int BG = 0xF00E1016, CARD = 0xFF171A23, HOVER = 0xFF222736, DIM = 0xFF8B91A3;
    private static final int ROW = 20;

    /** A slider when set != null, otherwise a button. */
    private record Setting(Supplier<String> label, float min, float max, Supplier<Float> get,
                           Consumer<Float> set, Runnable click) {}

    private static int tab;
    private static Module selected = Module.FPS;
    private final List<Module> shown = new ArrayList<>();
    private final List<Setting> settings = new ArrayList<>();
    private Setting dragging;
    private int scroll, setScroll;

    public MenuScreen() {
        super(Text.literal("Lir Client Utilities"));
    }

    private int w() { return Math.min(width - 8, 460); }
    private int h() { return Math.min(height - 8, 280); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }
    private int listX() { return left() + 88; }
    private int listW() { return (w() - 96) / 2; }
    private int setX() { return listX() + listW() + 6; }
    private int setW() { return left() + w() - 6 - setX(); }
    private int rows() { return (h() - 30) / ROW; }

    @Override
    protected void init() {
        filter();
        build();
    }

    private void filter() {
        shown.clear();
        for (Module m : Module.values()) {
            boolean in = switch (tab) {
                case 1 -> Hud.ELEMENTS.containsKey(m);
                case 2 -> PVP.contains(m);
                case 3 -> VISUAL.contains(m);
                default -> true;
            };
            if (in) shown.add(m);
        }
        scroll = 0;
    }

    private void slider(String label, float min, float max, Supplier<Float> get, Consumer<Float> set) {
        settings.add(new Setting(() -> label, min, max, get, set, null));
    }

    private void button(Supplier<String> label, Runnable run) {
        settings.add(new Setting(label, 0, 0, null, null, run));
    }

    private void color(String label, Supplier<Integer> get, Consumer<Integer> set) {
        button(() -> label + ": " + String.format("%06X", get.get()),
                () -> client.setScreen(new ColorScreen(this, label, get.get(), set)));
    }

    private void build() {
        settings.clear();
        setScroll = 0;
        Config c = Config.INSTANCE;
        Module m = selected;
        String id = m.name();
        button(() -> Config.on(m) ? "Включено" : "Выключено", () -> toggle(m));
        if (Hud.ELEMENTS.containsKey(m)) {
            if (m != Module.SCOREBOARD_POSITION) {
                slider("Размер", 0.5f, 3f, () -> c.hudScales.getOrDefault(id, 1f), v -> c.hudScales.put(id, v));
                slider("Ширина", 0.5f, 3f, () -> c.hudStretchX.getOrDefault(id, 1f), v -> c.hudStretchX.put(id, v));
                slider("Высота", 0.5f, 3f, () -> c.hudStretchY.getOrDefault(id, 1f), v -> c.hudStretchY.put(id, v));
                color("Цвет", () -> c.hudColors.getOrDefault(id, c.hudColor), v -> c.hudColors.put(id, v));
            }
            button(() -> "Переместить", () -> client.setScreen(new HudEditScreen()));
        }
        switch (m) {
            case ATTACK_BAR -> slider("Непрозрачность %", 10, 100, () -> (float) c.attackBarAlpha, v -> c.attackBarAlpha = Math.round(v));
            case MACE_COLOR -> button(() -> "Вид: " + MacePacks.NAMES[Math.floorMod(c.maceStyle, 4)], () -> {
                c.maceStyle = (c.maceStyle + 1) % 4;
                MacePacks.apply(client);
            });
            case SWAP -> {
                button(() -> "Предмет: " + (c.swapItem.isEmpty() ? "не выбран" : c.swapItem.replace("minecraft:", "")), () -> {});
                button(() -> "Взять тот, что в руке", () -> {
                    if (client.player != null && !client.player.getMainHandStack().isEmpty()) {
                        c.swapItem = Registries.ITEM.getId(client.player.getMainHandStack().getItem()).toString();
                    }
                });
            }
            case ZOOM -> slider("Зум (меньше=сильнее)", 0.1f, 0.8f, () -> c.zoomFactor, v -> c.zoomFactor = v);
            case HIT_COLOR -> {
                color("Цвет удара", () -> c.hitColor, v -> c.hitColor = v);
                slider("Сила %", 0, 100, () -> (float) c.hitStrength, v -> c.hitStrength = Math.round(v));
            }
            case CROSSHAIR -> {
                color("Цвет прицела", () -> c.crosshairColor, v -> c.crosshairColor = v);
                slider("Длина", 1, 12, () -> (float) c.crosshairSize, v -> c.crosshairSize = Math.round(v));
                slider("Зазор", 0, 10, () -> (float) c.crosshairGap, v -> c.crosshairGap = Math.round(v));
            }
            case BLOCK_OUTLINE -> color("Обводка", () -> c.outlineColor, v -> c.outlineColor = v);
            case SHIELD_COLOR -> {
                color("Щит", () -> c.shieldNormal, v -> c.shieldNormal = v);
                color("Поднят", () -> c.shieldUp, v -> c.shieldUp = v);
                color("Сбит", () -> c.shieldBroken, v -> c.shieldBroken = v);
            }
            case TEAMMATES -> color("Тиммейт", () -> c.friendColor, v -> c.friendColor = v);
            case ARMOR_ICON -> slider("Ниже %", 5, 50, () -> (float) c.armorIconPercent, v -> c.armorIconPercent = Math.round(v));
            case LOW_HP -> slider("Порог HP", 2, 18, () -> (float) c.lowHp, v -> c.lowHp = Math.round(v));
            case LOW_FIRE -> slider("Огонь ниже", 0, 0.5f, () -> c.fireHeight, v -> c.fireHeight = v);
            case LOW_HANDS -> slider("Руки ниже", 0, 0.5f, () -> c.handsHeight, v -> c.handsHeight = v);
            case ARMOR_TINT -> button(() -> "Своя броня: " + (c.tintOwnArmor ? "да" : "нет"), () -> c.tintOwnArmor = !c.tintOwnArmor);
            case HIGHLIGHTER -> {
                button(() -> "Предметы и цвета", () -> client.setScreen(new HighlightScreen()));
                slider("Яркость %", 10, 100, () -> (float) c.highlightAlpha, v -> c.highlightAlpha = Math.round(v));
                button(() -> "Булава по чарам: " + (c.highlightMace ? "да" : "нет"), () -> c.highlightMace = !c.highlightMace);
            }
            case VIEW_MODEL, STRETCH -> button(() -> "Ползунки", () -> client.setScreen(new ViewScreen()));
            case ITEM_SIZE -> button(() -> "Выбрать предметы", () -> client.setScreen(new ItemScreen()));
            case AUTO_TEXT -> button(() -> "Сообщения", () -> client.setScreen(new AutoTextScreen()));
            default -> {}
        }
    }

    private void toggle(Module m) {
        Config.toggle(m);
        if (m == Module.MACE_COLOR) MacePacks.apply(client);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void label(DrawContext ctx, String s, int x, int y, int max, int color) {
        ctx.drawText(textRenderer, textRenderer.trimToWidth(s, max), x, y, color, false);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int x = left(), y = top(), accent = Theme.accentColor();
        Theme.round(ctx, x, y, w(), h(), BG);
        label(ctx, "LIR", x + 10, y + 9, 60, accent);
        label(ctx, "Client Utilities", x + 30, y + 9, 120, 0xFFFFFFFF);
        label(ctx, "✕", x + w() - 14, y + 9, 10, DIM);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 26 + i * 17;
            if (tab == i) Theme.round(ctx, x + 6, ty, 76, 15, accent);
            label(ctx, TABS[i], x + 12, ty + 4, 68, tab == i ? 0xFFFFFFFF : DIM);
        }
        for (int i = 0; i < TOOL_NAMES.length; i++) {
            int ty = y + 100 + i * toolStep();
            label(ctx, TOOL_NAMES[i], x + 10, ty, 74, inside(mx, my, x + 6, ty - 2, 76, toolStep()) ? accent : DIM);
        }
        for (int i = 0; i < rows() && scroll + i < shown.size(); i++) {
            Module m = shown.get(scroll + i);
            int ry = y + 26 + i * ROW;
            boolean hover = inside(mx, my, listX(), ry, listW(), ROW - 2);
            Theme.round(ctx, listX(), ry, listW(), ROW - 2, m == selected || hover ? HOVER : CARD);
            if (m == selected) ctx.fill(listX(), ry + 3, listX() + 2, ry + ROW - 5, accent);
            label(ctx, m.title, listX() + 7, ry + 5, listW() - 38, Config.on(m) ? 0xFFFFFFFF : DIM);
            Theme.toggle(ctx, listX() + listW() - 28, ry + 3, Config.on(m));
        }
        label(ctx, selected.title, setX(), y + 9, setW() - 20, 0xFFFFFFFF);
        for (int i = 0; i < rows() && setScroll + i < settings.size(); i++) {
            Setting s = settings.get(setScroll + i);
            int ry = y + 26 + i * ROW;
            Theme.round(ctx, setX(), ry, setW(), ROW - 2, inside(mx, my, setX(), ry, setW(), ROW - 2) ? HOVER : CARD);
            String text = s.label().get();
            if (s.set() != null) {
                float v = s.get().get();
                int fill = (int) (Math.clamp((v - s.min()) / (s.max() - s.min()), 0f, 1f) * (setW() - 8));
                ctx.fill(setX() + 4, ry + 14, setX() + setW() - 4, ry + 16, 0xFF343A4D);
                ctx.fill(setX() + 4, ry + 14, setX() + 4 + fill, ry + 16, accent);
                text += ": " + Math.round(v * 100) / 100f;
            }
            label(ctx, text, setX() + 6, ry + 4, setW() - 10, 0xFFFFFFFF);
        }
    }

    private int toolStep() {
        return Math.min(16, (h() - 104) / TOOL_NAMES.length);
    }

    private void drag(double mx) {
        float t = (float) Math.clamp((mx - setX() - 4) / (setW() - 8), 0, 1);
        dragging.set().accept(Math.round((dragging.min() + t * (dragging.max() - dragging.min())) * 100) / 100f);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        if (inside(mx, my, x + w() - 20, y + 4, 18, 18)) {
            close();
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 6, y + 26 + i * 17, 76, 15)) {
                tab = i;
                filter();
                return true;
            }
        }
        for (int i = 0; i < TOOL_NAMES.length; i++) {
            if (inside(mx, my, x + 6, y + 98 + i * toolStep(), 76, toolStep())) {
                client.setScreen(TOOLS.get(i).get());
                return true;
            }
        }
        for (int i = 0; i < rows(); i++) {
            int ry = y + 26 + i * ROW;
            if (scroll + i < shown.size() && inside(mx, my, listX(), ry, listW(), ROW - 2)) {
                Module m = shown.get(scroll + i);
                if (mx >= listX() + listW() - 30) toggle(m);
                selected = m;
                build();
                return true;
            }
            if (setScroll + i < settings.size() && inside(mx, my, setX(), ry, setW(), ROW - 2)) {
                Setting s = settings.get(setScroll + i);
                if (s.set() != null) {
                    dragging = s;
                    drag(mx);
                } else {
                    s.click().run();
                    Config.save();
                }
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(click, dx, dy);
        drag(click.x());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) Config.save();
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int step = -(int) Math.signum(vertical);
        if (mx >= setX()) setScroll = Math.clamp(setScroll + step, 0, Math.max(0, settings.size() - rows()));
        else scroll = Math.clamp(scroll + step, 0, Math.max(0, shown.size() - rows()));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
