package dev.pvpclient.mixin;

import dev.pvpclient.Shields;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemFeatureRenderer.class)
public class HeldFeatureMixin {
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void pvpclient$begin(ArmedEntityRenderState state, ItemRenderState item, ItemStack stack, Arm arm,
                                 MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (state instanceof PlayerEntityRenderState player && mc.world != null) {
            Shields.begin(mc.world.getEntityById(player.id), stack);
        }
    }

    @Inject(method = "renderItem", at = @At("RETURN"))
    private void pvpclient$end(ArmedEntityRenderState state, ItemRenderState item, ItemStack stack, Arm arm,
                               MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        Shields.drawing = 0;
    }
}
