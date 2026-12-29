package dev.pvpclient.mixin;

import dev.pvpclient.Config;
import dev.pvpclient.ExtraKeys;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Works like multi-key binding: the action is held while its own key OR any extra key is down. */
@Mixin(KeyBinding.class)
public class ExtraKeysMixin {
    @Inject(method = "setKeyPressed", at = @At("HEAD"))
    private static void pvpclient$held(InputUtil.Key key, boolean pressed, CallbackInfo ci) {
        if (pressed) ExtraKeys.HELD.add(key.getTranslationKey());
        else ExtraKeys.HELD.remove(key.getTranslationKey());
    }

    @Inject(method = "unpressAll", at = @At("HEAD"))
    private static void pvpclient$released(CallbackInfo ci) {
        ExtraKeys.HELD.clear();
    }

    @Inject(method = "isPressed", at = @At("RETURN"), cancellable = true)
    private void pvpclient$isPressed(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ExtraKeys.holds(((KeyBinding) (Object) this).getId())) cir.setReturnValue(true);
    }

    @Inject(method = "onKeyPressed", at = @At("HEAD"))
    private static void pvpclient$clicked(InputUtil.Key key, CallbackInfo ci) {
        String action = Config.INSTANCE.extraKeys.get(key.getTranslationKey());
        KeyBinding target = action == null ? null : KeyBinding.byId(action);
        if (target == null) return;
        KeyBindingAccessor access = (KeyBindingAccessor) target;
        access.pvpclient$setTimesPressed(access.pvpclient$timesPressed() + 1);
    }
}
