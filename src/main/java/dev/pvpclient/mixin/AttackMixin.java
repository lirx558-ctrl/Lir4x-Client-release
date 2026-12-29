package dev.pvpclient.mixin;

import dev.pvpclient.Config;
import dev.pvpclient.Module;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import dev.pvpclient.Stats;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

@Mixin(ClientPlayerInteractionManager.class)
public class AttackMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void pvpclient$attack(PlayerEntity player, Entity target, CallbackInfo ci) {
        Stats.onAttack(target);
    }

    // remove the crystal at once instead of waiting for the server, so the next one can be placed sooner
    @Inject(method = "attackEntity", at = @At("TAIL"))
    private void pvpclient$crystal(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (Config.on(Module.CRYSTAL_OPT) && target instanceof EndCrystalEntity
                && player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) > 0) {
            target.discard();
        }
    }
}
