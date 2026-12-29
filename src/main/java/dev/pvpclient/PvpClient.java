package dev.pvpclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class PvpClient implements ClientModInitializer {
    public static KeyBinding zoomKey, freelookKey, shareKey, swapKey;
    private static KeyBinding menuKey;
    private static boolean sprintForced;

    @Override
    public void onInitializeClient() {
        Config.load();
        FabricLoader.getInstance().getModContainer("pvpclient").ifPresent(mod -> {
            for (String style : MacePacks.STYLES) {
                ResourceLoader.registerBuiltinPack(Identifier.of("pvpclient", "mace_" + style), mod,
                        Text.literal("Булава: " + style), PackActivationType.NORMAL);
            }
        });
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("pvpclient", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvpclient.menu",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvpclient.zoom",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            Skins.reload();
            MacePacks.apply(mc);
        });
        swapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvpclient.swap",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, category));
        freelookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvpclient.freelook",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));
        shareKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.pvpclient.share",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
        Team.register();
        HudElementRegistry.addLast(Identifier.of("pvpclient", "hud"), (ctx, tick) -> Hud.render(ctx));
        ClientTickEvents.END_CLIENT_TICK.register(PvpClient::tick);
    }

    private static void tick(MinecraftClient mc) {
        while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
        HitColor.refresh();
        if (mc.player == null) return;
        Stats.tick(mc);
        while (shareKey.wasPressed()) Team.share(mc);
        Freelook.tick(mc);
        while (swapKey.wasPressed()) swap(mc);
        attackIndicator(mc);
        AutoText.tick(mc);

        boolean sprint = Config.on(Module.TOGGLE_SPRINT) && mc.options.forwardKey.isPressed();
        if (sprint) mc.options.sprintKey.setPressed(true);
        else if (sprintForced) mc.options.sprintKey.setPressed(false);
        sprintForced = sprint;

        StatusEffectInstance current = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (Config.on(Module.FULLBRIGHT)) {
            if (current == null) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,
                        StatusEffectInstance.INFINITE, 0, false, false, false));
            }
        } else if (current != null && isOwnFullbright(current)) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    /** One press = one move: the chosen item goes from the inventory to an empty hotbar slot. */
    private static void swap(MinecraftClient mc) {
        if (!Config.on(Module.SWAP) || mc.currentScreen != null) return;
        var inv = mc.player.getInventory();
        for (int empty = 0; empty < 9; empty++) {
            if (!inv.getStack(empty).isEmpty()) continue;
            for (int i = 9; i < 36; i++) {
                if (!Registries.ITEM.getId(inv.getStack(i).getItem()).toString().equals(Config.INSTANCE.swapItem)
                        || inv.getStack(i).isEmpty()) continue;
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, i, empty,
                        SlotActionType.SWAP, mc.player);
                return;
            }
            return;
        }
    }

    /** Hides the vanilla indicator while our movable bar is on, restores it afterwards. */
    private static void attackIndicator(MinecraftClient mc) {
        var option = mc.options.getAttackIndicator();
        Config c = Config.INSTANCE;
        if (Config.on(Module.ATTACK_BAR)) {
            if (option.getValue() != AttackIndicator.OFF) {
                c.savedIndicator = option.getValue().name();
                option.setValue(AttackIndicator.OFF);
                Config.save();
            }
        } else if (c.savedIndicator != null) {
            option.setValue(AttackIndicator.valueOf(c.savedIndicator));
            c.savedIndicator = null;
            Config.save();
        }
    }

    public static boolean isOwnFullbright(StatusEffectInstance effect) {
        return effect.getEffectType().equals(StatusEffects.NIGHT_VISION)
                && effect.isInfinite() && !effect.shouldShowParticles();
    }
}
