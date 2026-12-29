package dev.pvpclient;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/** Mod menu: header with tool buttons, category pills, search and a grid of cards. */
public class MenuScreen extends Screen {
    private static final String[] TABS = {"Все", "HUD", "PvP", "Вид"};
    private static final Set<Module> PVP = EnumSet.of(Module.TOGGLE_SPRINT, Module.COMBO, Module.REACH,
            Module.COUNTERS, Module.HIT_COLOR, Module.TARGET_ARMOR, Module.ARMOR_WARN, Module.LOW_HP,
            Module.NO_TOTEM, Module.ATTACK_CHARGE, Module.MACE_FALL, Module.AUTO_TEXT, Module.ARMOR_ICON,
            Module.COOLDOWN, Module.EFFECT_ENDING, Module.HIT_SOUND, Module.CRYSTAL_OPT, Module.ANCHOR_OPT,
            Module.SHIELD_COLOR, Module.TEAMMATES, Module.ARMOR_TINT);
    private static final Set<Module> VISUAL = EnumSet.of(Module.ZOOM, Module.FULLBRIGHT, Module.CROSSHAIR,
            Module.ITEM_SIZE, Module.NO_HURTCAM, Module.LOW_FIRE, Module.NO_SCOREBOARD, Module.NO_BOSSBAR,
            Module.NO_RAIN, Module.LOW_HANDS, Module.FREELOOK, Module.BLOCK_OUTLINE, Module.NO_FOG,
            Module.VIEW_MODEL, Module.STRETCH, Module.HIGHLIGHTER, Module.ARMOR_TINT, Module.SHIELD_COLOR,
            Module.SCOREBOARD_POSITION);

    private record Tool(String name, Item icon, Supplier<Screen> open) {}
    private static final List<Tool> TOOLS = List.of(
            new Tool("Расставить HUD", Items.ITEM_FRAME, HudEditScreen::new),
            new Tool("Цвета", Items.ORANGE_DYE, SettingsScreen::new),
            new Tool("Стиль меню и HUD", Items.PAINTING, StyleScreen::new),
            new Tool("Меч и растяг", Items.DIAMOND_SWORD, ViewScreen::new),
            new Tool("Размер предметов", Items.CHEST, ItemScreen::new),
            new Tool("Мой скин", Items.PLAYER_HEAD, SkinScreen::new),
            new Tool("Доп. кнопки", Items.LEVER, KeysScreen::new),
            new Tool("Auto Text", Items.PAPER, AutoTextScreen::new));

    private static int tab;
    private final List<Module> shown = new ArrayList<>();
    private String query = "";
    private int scroll;

    public MenuScreen() {
        super(Text.literal("Lir Utilits Client"));
    }

    // ---- layout
    private int panelW() {
        return Math.min(width - 12, 420);
    }

    private int left() {
        return (width - panelW()) / 2;
    }

    private int cols() {
        return Theme.current().list() ? 1 : Math.clamp((panelW() - 12) / 96, 2, 4);
    }

    private int cardW() {
        return (panelW() - 12 - (cols() - 1) * 5) / cols();
    }

    private int cardH() {
        return Theme.current().list() ? 22 : 66;
    }

    private int rows() {
        return Math.max(1, (height - 60 - 8) / (cardH() + 5));
    }

    private int cardX(int i) {
        return left() + 6 + i % cols() * (cardW() + 5);
    }

    private int cardY(int i) {
        return 57 + i / cols() * (cardH() + 5);
    }

    @Override
    protected void init() {
        int searchW = Math.min(120, panelW() - 176);
        TextFieldWidget search = new TextFieldWidget(textRenderer, left() + panelW() - searchW - 4, 41, searchW - 6, 12, Text.empty());
        search.setDrawsBackground(false);
        search.setText(query);
        search.setPlaceholder(Text.literal("Поиск..."));
        search.setChangedListener(s -> {
            query = s;
            filter();
        });
        addDrawableChild(search);
        filter();
    }

    private void filter() {
        shown.clear();
        String q = query.toLowerCase(Locale.ROOT).trim();
        for (Module m : Module.values()) {
            boolean inTab = switch (tab) {
                case 1 -> Hud.ELEMENTS.containsKey(m);
                case 2 -> PVP.contains(m);
                case 3 -> VISUAL.contains(m);
                default -> true;
            };
            if (inTab && m.title.toLowerCase(Locale.ROOT).contains(q)) shown.add(m);
        }
        scroll = 0;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void centered(DrawContext ctx, String s, int cx, int y, int color) {
        ctx.drawText(textRenderer, s, cx - textRenderer.getWidth(s) / 2, y, color, false);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Theme theme = Theme.current();
        int x0 = left(), w0 = panelW(), accent = Theme.accentColor();

        // header: red title pill, square tool buttons, close button
        Theme.round(ctx, x0, 6, 70, 22, accent);
        centered(ctx, "LIR MENU", x0 + 35, 13, 0xFFFFFFFF);
        String hint = null;
        for (int i = 0; i < TOOLS.size(); i++) {
            int x = x0 + 74 + i * 24;
            boolean hover = inside(mouseX, mouseY, x, 6, 22, 22);
            Theme.round(ctx, x, 6, 22, 22, hover ? theme.hover() : theme.card());
            ctx.drawItem(new ItemStack(TOOLS.get(i).icon()), x + 3, 9);
            if (hover) hint = TOOLS.get(i).name();
        }
        Theme.round(ctx, x0 + w0 - 22, 6, 22, 22, theme.card());
        centered(ctx, "X", x0 + w0 - 11, 13, accent);

        // body
        Theme.round(ctx, x0, 32, w0, height - 36, theme.panel());
        for (int i = 0; i < TABS.length; i++) {
            int x = x0 + 6 + i * 40;
            Theme.round(ctx, x, 37, 37, 16, tab == i ? accent : theme.card());
            centered(ctx, TABS[i], x + 18, 41, 0xFFFFFFFF);
        }
        int searchW = Math.min(120, w0 - 176);
        Theme.round(ctx, x0 + w0 - searchW - 8, 37, searchW + 2, 16, theme.card());

        for (int i = 0; i < cols() * rows() && scroll * cols() + i < shown.size(); i++) {
            Module m = shown.get(scroll * cols() + i);
            int x = cardX(i), y = cardY(i), w = cardW(), h = cardH();
            boolean on = Config.on(m);
            Theme.round(ctx, x, y, w, h, inside(mouseX, mouseY, x, y, w, h) ? theme.hover() : theme.card());
            int titleColor = on ? 0xFFFFFFFF : 0xFF8A8A8A;
            if (theme.list()) {
                ctx.drawItem(new ItemStack(icon(m)), x + 4, y + 3);
                ctx.drawText(textRenderer, m.title, x + 26, y + 7, titleColor, false);
                Theme.toggle(ctx, x + w - 30, y + 5, on);
                continue;
            }
            String title = textRenderer.getWidth(m.title) > w - 10
                    ? textRenderer.trimToWidth(m.title, w - 16) + ".." : m.title;
            ctx.drawText(textRenderer, title, x + 6, y + 6, titleColor, false);
            // big icon in the middle
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(x + w / 2f - 12, y + 18);
            ctx.getMatrices().scale(1.5f, 1.5f);
            ctx.drawItem(new ItemStack(icon(m)), 0, 0);
            ctx.getMatrices().popMatrix();
            // gear and state button
            Theme.round(ctx, x + 5, y + h - 19, 14, 14, 0xFF26282D);
            centered(ctx, "⚙", x + 12, y + h - 16, 0xFFFFFFFF);
            Theme.round(ctx, x + 22, y + h - 19, w - 27, 14, on ? theme.on() : theme.off());
            centered(ctx, on ? "Включено" : "Выключено", x + 22 + (w - 27) / 2, y + h - 16,
                    on ? theme.onText() : 0xFFAAAAAA);
        }
        super.render(ctx, mouseX, mouseY, delta);
        if (hint != null) {
            int w = textRenderer.getWidth(hint) + 8;
            Theme.round(ctx, mouseX + 6, mouseY + 6, w, 14, 0xF0000000);
            ctx.drawText(textRenderer, hint, mouseX + 10, mouseY + 9, 0xFFFFFFFF, false);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x0 = left(), w0 = panelW();
        if (inside(mx, my, x0 + w0 - 22, 6, 22, 22)) {
            close();
            return true;
        }
        for (int i = 0; i < TOOLS.size(); i++) {
            if (inside(mx, my, x0 + 74 + i * 24, 6, 22, 22)) {
                client.setScreen(TOOLS.get(i).open().get());
                return true;
            }
        }
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x0 + 6 + i * 40, 37, 37, 16)) {
                tab = i;
                filter();
                return true;
            }
        }
        for (int i = 0; i < cols() * rows() && scroll * cols() + i < shown.size(); i++) {
            int x = cardX(i), y = cardY(i);
            if (!inside(mx, my, x, y, cardW(), cardH())) continue;
            Module module = shown.get(scroll * cols() + i);
            boolean gear = !Theme.current().list() && inside(mx, my, x + 5, y + cardH() - 19, 14, 14);
            if (click.button() == 1 || gear) client.setScreen(new ModuleScreen(module));
            else Config.toggle(module);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int max = Math.max(0, (shown.size() + cols() - 1) / cols() - rows());
        scroll = Math.clamp(scroll - (int) Math.signum(vertical), 0, max);
        return true;
    }

    private static Item icon(Module m) {
        return switch (m) {
            case FPS, MEMORY -> Items.REDSTONE;
            case CLOCK, SESSION, DAY -> Items.CLOCK;
            case COORDS, DIRECTION -> Items.COMPASS;
            case SPEED, TOGGLE_SPRINT -> Items.FEATHER;
            case ARMOR, TARGET_ARMOR, ARMOR_WARN -> Items.DIAMOND_CHESTPLATE;
            case ARMOR_TINT -> Items.NETHERITE_CHESTPLATE;
            case ARMOR_ICON -> Items.BARRIER;
            case EFFECTS -> Items.POTION;
            case EFFECT_ENDING -> Items.GLASS_BOTTLE;
            case ZOOM, FREELOOK -> Items.SPYGLASS;
            case FULLBRIGHT, LIGHT -> Items.TORCH;
            case CPS, KEYSTROKES, COMBO, REACH, ATTACK_CHARGE, HIT_COLOR -> Items.DIAMOND_SWORD;
            case HIT_SOUND -> Items.NOTE_BLOCK;
            case MACE_FALL -> Items.MACE;
            case VIEW_MODEL -> Items.NETHERITE_SWORD;
            case STRETCH -> Items.PAINTING;
            case HIGHLIGHTER -> Items.YELLOW_DYE;
            case COOLDOWN, SHIELD_COLOR -> Items.SHIELD;
            case CRYSTAL_OPT -> Items.END_CRYSTAL;
            case ANCHOR_OPT -> Items.RESPAWN_ANCHOR;
            case TEAMMATES, TEAM_INFO -> Items.PLAYER_HEAD;
            case NO_TOTEM -> Items.TOTEM_OF_UNDYING;
            case LOW_HP -> Items.GOLDEN_APPLE;
            case LOW_FIRE -> Items.FLINT_AND_STEEL;
            case NO_RAIN, NO_FOG -> Items.WATER_BUCKET;
            case BLOCK_INFO, BLOCK_OUTLINE -> Items.GRASS_BLOCK;
            case SCOREBOARD_POSITION, NO_SCOREBOARD -> Items.OAK_SIGN;
            case AUTO_TEXT, SERVER, PING -> Items.PAPER;
            default -> Items.NETHER_STAR;
        };
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
