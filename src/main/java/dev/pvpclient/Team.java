package dev.pvpclient;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 * Teammates. Both players have to add each other: only then the outline, the direction marker and the
 * supplies work. The two clients talk through private messages.
 */
public final class Team {
    private static final Pattern TOKEN = Pattern.compile("LIR4X:(HI|OK|S:[0-9,\\-]+)");
    private static final Set<String> MUTUAL = new HashSet<>();
    private record Info(long time, String text) {}
    private static final Map<String, Info> INFO = new LinkedHashMap<>();
    private static final Map<String, Long> ANSWERED = new HashMap<>();
    private static long lastShare;

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public static boolean isTeammate(Entity entity) {
        return Config.on(Module.TEAMMATES) && entity instanceof PlayerEntity p
                && p != MinecraftClient.getInstance().player && MUTUAL.contains(key(p.getName().getString()))
                && Config.INSTANCE.friends.contains(key(p.getName().getString()));
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            for (String root : new String[]{"Lir4xClient", "lir4xclient"}) {
                dispatcher.register(literal(root)
                        .then(literal("friend")
                                .then(literal("add").then(argument("nick", StringArgumentType.word())
                                        .executes(ctx -> add(StringArgumentType.getString(ctx, "nick")))))
                                .then(literal("remove").then(argument("nick", StringArgumentType.word())
                                        .executes(ctx -> remove(StringArgumentType.getString(ctx, "nick")))))
                                .then(literal("list").executes(ctx -> {
                                    say("Друзья: " + String.join(", ", Config.INSTANCE.friends)
                                            + " | подтверждены: " + String.join(", ", MUTUAL));
                                    return 1;
                                }))));
            }
        });
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) ->
                allow(message.getString(), sender == null ? null : sender.name()));
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> allow(message.getString(), null));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            MUTUAL.clear();
            INFO.clear();
        });
    }

    private static int add(String nick) {
        if (!nick.matches("[A-Za-z0-9_]{1,16}")) {
            say("Неверный ник");
            return 0;
        }
        if (!Config.INSTANCE.friends.contains(key(nick))) Config.INSTANCE.friends.add(key(nick));
        Config.save();
        whisper(nick, "LIR4X:HI");
        say(nick + " добавлен. Он должен тоже написать /Lir4xClient friend add " + myName());
        return 1;
    }

    private static int remove(String nick) {
        Config.INSTANCE.friends.remove(key(nick));
        MUTUAL.remove(key(nick));
        INFO.remove(key(nick));
        Config.save();
        say(nick + " удалён");
        return 1;
    }

    /** Returns false to hide our service messages from the chat. */
    private static boolean allow(String text, String sender) {
        Matcher m = TOKEN.matcher(text);
        if (!m.find()) return true;
        if (sender == null) sender = nameIn(text.substring(0, m.start()));
        if (sender == null || sender.equalsIgnoreCase(myName())) return false;
        if (!Config.INSTANCE.friends.contains(key(sender))) {
            if (m.group(1).equals("HI")) say(sender + " хочет в тиммейты: /Lir4xClient friend add " + sender);
            return false;
        }
        MUTUAL.add(key(sender));
        String body = m.group(1);
        long now = System.currentTimeMillis();
        if (body.equals("HI")) {
            if (now - ANSWERED.getOrDefault(key(sender), 0L) > 5000) {
                ANSWERED.put(key(sender), now);
                whisper(sender, "LIR4X:OK");
            }
            say(sender + " теперь твой тиммейт");
        } else if (body.equals("OK")) {
            say(sender + " теперь твой тиммейт");
        } else {
            String[] v = body.substring(2).split(",");
            if (v.length == 7) {
                INFO.put(key(sender), new Info(now, sender + ": тотемы " + v[0] + ", гэпплы " + v[1] + ", перлы " + v[2]
                        + ", броня " + v[3] + "/" + v[4] + "/" + v[5] + "/" + v[6] + "%"));
            }
        }
        return false;
    }

    /** Finds the sender of a plugin-formatted message; refuses if the line names several players. */
    private static String nameIn(String prefix) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler() == null) return null;
        String found = null;
        for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
            String name = entry.getProfile().name();
            if (name.equalsIgnoreCase(myName())) continue;
            if (Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(name) + "(?![A-Za-z0-9_])").matcher(prefix).find()) {
                if (found != null) return null;
                found = name;
            }
        }
        return found;
    }

    /** Sends my supplies to every confirmed teammate, at most once in five seconds. */
    public static void share(MinecraftClient mc) {
        if (!Config.on(Module.TEAMMATES) || System.currentTimeMillis() - lastShare < 5000) return;
        if (MUTUAL.isEmpty()) {
            say("Пока нет подтверждённых тиммейтов");
            return;
        }
        lastShare = System.currentTimeMillis();
        StringBuilder s = new StringBuilder("LIR4X:S:").append(count(mc, Items.TOTEM_OF_UNDYING)).append(',')
                .append(count(mc, Items.GOLDEN_APPLE)).append(',').append(count(mc, Items.ENDER_PEARL));
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = mc.player.getEquippedStack(slot);
            s.append(',').append(stack.isDamageable()
                    ? (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage() : 0);
        }
        for (String name : MUTUAL) whisper(name, s.toString());
        say("Запасы отправлены тиммейтам");
    }

    private static int count(MinecraftClient mc, Item item) {
        int total = 0;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isOf(item)) total += stack.getCount();
        }
        return total;
    }

    public static List<String> infoLines() {
        List<String> lines = new ArrayList<>();
        for (Info info : INFO.values()) {
            if (System.currentTimeMillis() - info.time() < 60_000) lines.add(info.text());
        }
        return lines;
    }

    /** A dot around the crosshair shows which way each visible teammate is. */
    public static void drawDirections(DrawContext ctx, MinecraftClient mc) {
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (!isTeammate(p)) continue;
            double dx = p.getX() - mc.player.getX(), dz = p.getZ() - mc.player.getZ();
            double angle = Math.atan2(-dx, dz) - Math.toRadians(mc.player.getYaw());
            int x = ctx.getScaledWindowWidth() / 2 + (int) (Math.sin(angle) * 70);
            int y = ctx.getScaledWindowHeight() / 2 - (int) (Math.cos(angle) * 70);
            int color = 0xFF000000 | Config.INSTANCE.friendColor;
            ctx.fill(x - 2, y - 2, x + 3, y + 3, color);
            String label = p.getName().getString() + " " + (int) Math.sqrt(dx * dx + dz * dz) + "м";
            ctx.drawTextWithShadow(mc.textRenderer, label, x - mc.textRenderer.getWidth(label) / 2, y + 5, color);
        }
    }

    private static void whisper(String name, String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.networkHandler.sendChatCommand("msg " + name + " " + text);
    }

    private static String myName() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player == null ? "" : mc.player.getName().getString();
    }

    private static void say(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§b[Lir] §f" + text), false);
    }
}
