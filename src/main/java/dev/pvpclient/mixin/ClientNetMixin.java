package dev.pvpclient.mixin;

import dev.pvpclient.Shields;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server never says whose shield broke, but it plays the break sound at that player. */
@Mixin(ClientPlayNetworkHandler.class)
public class ClientNetMixin {
    @Inject(method = "onPlaySound", at = @At("TAIL"))
    private void pvpclient$shieldBreak(PlaySoundS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || !packet.getSound().getIdAsString().equals("minecraft:item.shield.break")) return;
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player.squaredDistanceTo(packet.getX(), packet.getY(), packet.getZ()) < 2.25) Shields.broke(player.getId());
        }
    }
}
