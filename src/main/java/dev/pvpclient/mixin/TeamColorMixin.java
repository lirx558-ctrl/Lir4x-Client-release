package dev.pvpclient.mixin;

import dev.pvpclient.Config;
import dev.pvpclient.Team;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class TeamColorMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void pvpclient$color(CallbackInfoReturnable<Integer> cir) {
        if (Team.isTeammate((Entity) (Object) this)) cir.setReturnValue(Config.INSTANCE.friendColor);
    }
}
