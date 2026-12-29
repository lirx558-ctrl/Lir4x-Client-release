package dev.pvpclient.mixin;

import dev.pvpclient.Team;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class OutlineEntityMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void pvpclient$teammate(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Team.isTeammate(entity)) cir.setReturnValue(true);
    }
}
