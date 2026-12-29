package dev.pvpclient.mixin;

import dev.pvpclient.Config;
import dev.pvpclient.Module;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Removes a charged anchor on the client as soon as it is set off. */
@Mixin(ClientPlayerInteractionManager.class)
public class AnchorMixin {
    @Unique
    private boolean pvpclient$exploding;

    @Inject(method = "interactBlock", at = @At("HEAD"))
    private void pvpclient$before(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
                                  CallbackInfoReturnable<ActionResult> cir) {
        World world = player.getEntityWorld();
        BlockState state = world.getBlockState(hit.getBlockPos());
        pvpclient$exploding = Config.on(Module.ANCHOR_OPT)
                && state.isOf(Blocks.RESPAWN_ANCHOR) && state.get(RespawnAnchorBlock.CHARGES) > 0
                && world.getRegistryKey() != World.NETHER
                && !player.getStackInHand(hand).isOf(Items.GLOWSTONE)
                && !(player.isSneaking() && !player.getStackInHand(hand).isEmpty());
    }

    @Inject(method = "interactBlock", at = @At("RETURN"))
    private void pvpclient$after(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
                                 CallbackInfoReturnable<ActionResult> cir) {
        if (pvpclient$exploding && cir.getReturnValue().isAccepted()) {
            player.getEntityWorld().removeBlock(hit.getBlockPos(), false);
        }
        pvpclient$exploding = false;
    }
}
