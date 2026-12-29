package dev.pvpclient;

import net.minecraft.client.MinecraftClient;

/** Each mace look is a built-in resource pack; switching reloads resources at once. */
public final class MacePacks {
    public static final String[] STYLES = {"full", "handle", "head", "scythe"};
    public static final String[] NAMES = {"вся", "рукоять", "головка", "коса"};

    public static void apply(MinecraftClient mc) {
        var manager = mc.getResourcePackManager();
        String wanted = "mace_" + STYLES[Math.floorMod(Config.INSTANCE.maceStyle, STYLES.length)];
        for (String id : java.util.List.copyOf(manager.getIds())) {
            for (String style : STYLES) {
                if (!id.endsWith("mace_" + style)) continue;
                if (Config.on(Module.MACE_COLOR) && id.endsWith(wanted)) manager.enable(id);
                else manager.disable(id);
            }
        }
        mc.options.refreshResourcePacks(manager);
    }
}
