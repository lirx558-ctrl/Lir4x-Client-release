package dev.pvpclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.HashMap;
import java.util.Map;

public final class Shields {
    /** ARGB for the shield being drawn right now, 0 = leave it alone */
    public static int drawing;
    /** entity id -> time until which the shield counts as broken */
    private static final Map<Integer, Long> BROKEN = new HashMap<>();

    public static void broke(int entityId) {
        BROKEN.put(entityId, System.currentTimeMillis() + 5000);
    }

    public static void begin(Entity entity, ItemStack stack) {
        drawing = 0;
        if (!Config.on(Module.SHIELD_COLOR) || !stack.isOf(Items.SHIELD) || !(entity instanceof PlayerEntity player)) return;
        Config c = Config.INSTANCE;
        boolean broken = player == MinecraftClient.getInstance().player
                ? player.getItemCooldownManager().isCoolingDown(stack)
                : BROKEN.getOrDefault(player.getId(), 0L) > System.currentTimeMillis();
        // "using" is true from the first tick, without the vanilla blocking delay
        boolean up = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
        drawing = 0xFF000000 | (broken ? c.shieldBroken : up ? c.shieldUp : c.shieldNormal);
    }

    public static int tint(int original) {
        return drawing == 0 ? original : drawing;
    }
}
