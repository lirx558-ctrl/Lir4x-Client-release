package dev.pvpclient.mixin;

import org.spongepowered.asm.mixin.Unique;
import dev.pvpclient.Config;
import dev.pvpclient.Highlighter;
import dev.pvpclient.Hud;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import dev.pvpclient.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderHotbarItem", at = @At("HEAD"))
    private void pvpclient$highlight(DrawContext context, int x, int y, RenderTickCounter tickCounter,
                                     PlayerEntity player, ItemStack stack, int seed, CallbackInfo ci) {
        Highlighter.draw(context, stack, x, y);
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void pvpclient$crosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (Config.on(Module.CROSSHAIR) && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
            Hud.crosshair(context);
            ci.cancel();
        }
    }


    @Unique
    private boolean pvpclient$moved;

    @Inject(method = SIDEBAR, at = @At("HEAD"), cancellable = true)
    private void pvpclient$sidebar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        pvpclient$moved = false;
        if (Config.on(Module.NO_SCOREBOARD)) {
            ci.cancel();
        } else if (Config.on(Module.SCOREBOARD_POSITION)) {
            Hud.Element e = Hud.ELEMENTS.get(Module.SCOREBOARD_POSITION);
            int defaultX = context.getScaledWindowWidth() - e.w() - 2;
            int defaultY = context.getScaledWindowHeight() / 2 - e.h() / 2;
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(Hud.x(e) - defaultX, Hud.y(e) - defaultY);
            pvpclient$moved = true;
        }
    }

    @Inject(method = SIDEBAR, at = @At("RETURN"))
    private void pvpclient$sidebarEnd(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (pvpclient$moved) context.getMatrices().popMatrix();
        pvpclient$moved = false;
    }

    @Unique
    private static final String SIDEBAR = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V";
}
