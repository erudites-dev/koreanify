package dev.erudites.mods.koreanify.mixin.input;

import com.mojang.blaze3d.platform.TextInputManager;
import dev.erudites.mods.koreanify.client.debug.DebugLog;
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
    private boolean imeRequested;

    @Inject(method = "startTextInput", at = @At("HEAD"))
    private void koreanify$logStart(CallbackInfo ci) {
        DebugLog.textInputStarted(this.textInputEnabled, this.imeRequested);
    }

    @Inject(method = "stopTextInput", at = @At("HEAD"))
    private void koreanify$logStop(CallbackInfo ci) {
        DebugLog.textInputStopped(this.textInputEnabled);
    }
}
