package dev.pvpclient.mixin;

import dev.pvpclient.Highlighter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public class SlotMixin {
    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void pvpclient$highlight(DrawContext context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        Highlighter.draw(context, slot.getStack(), slot.x, slot.y);
    }
}
