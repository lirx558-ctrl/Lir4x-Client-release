package dev.pvpclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

/** Coloured background behind chosen items in the hotbar and every container. */
public final class Highlighter {
    public static void draw(DrawContext ctx, ItemStack stack, int x, int y) {
        if (stack.isEmpty() || !Config.on(Module.HIGHLIGHTER)) return;
        Integer color = Config.INSTANCE.highlights.get(Registries.ITEM.getId(stack.getItem()).toString());
        if (color == null) return;
        if (Config.INSTANCE.highlightMace && stack.isOf(Items.MACE)) {
            for (var enchantment : stack.getEnchantments().getEnchantments()) {
                String id = enchantment.getIdAsString();
                if (id.equals("minecraft:wind_burst")) color = 0x55AAFF;
                else if (id.equals("minecraft:breach")) color = 0xFF4444;
            }
        }
        int alpha = Math.clamp(Config.INSTANCE.highlightAlpha, 10, 100) * 255 / 100;
        ctx.fill(x, y, x + 16, y + 16, (alpha << 24) | color);
    }
}
