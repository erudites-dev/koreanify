package dev.erudites.mods.koreanify.mixin.input;

import com.mojang.blaze3d.platform.TextInputManager;
import dev.erudites.mods.koreanify.client.debug.DebugLog;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextInputManager.class)
abstract class TextInputManagerMixin {

    @Shadow
    private boolean textInputEnabled;
    @Shadow
    private @Nullable Object owner;

    @Inject(method = "startTextInput", at = @At("HEAD"))
    private void koreanify$logStart(final Object owner, CallbackInfo ci) {
        DebugLog.textInputStarted(owner, this.textInputEnabled);
    }

    @Inject(method = "stopTextInput()V", at = @At("HEAD"))
    private void koreanify$logStop(CallbackInfo ci) {
        DebugLog.textInputStopped(this.owner, this.textInputEnabled);
    }
}
