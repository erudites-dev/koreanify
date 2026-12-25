package dev.erudites.mods.koreanify.mixin.input;

import dev.erudites.mods.koreanify.client.debug.DebugLog;
import dev.erudites.mods.koreanify.client.ime.WindowsImeShapeEnforcer;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.PreeditEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {

    @Unique
    private boolean composing;

    @Inject(method = "textInput", at = @At("HEAD"))
    private void koreanify$logTextInput(final long handle, final String text, CallbackInfo ci) {
        DebugLog.textInput(text);
    }

    @Inject(method = "textEditing", at = @At("HEAD"))
    private void koreanify$logTextEditing(final long handle, final @Nullable PreeditEvent event, CallbackInfo ci) {
        DebugLog.textEditing(event);
    }

    // Catches a full-width char committed outside composition (e.g. a full-width space).
    @Inject(method = "charTyped", at = @At("TAIL"))
    private void koreanify$enforceHalfwidthOnFullwidthChar(final long handle, final CharacterEvent event, CallbackInfo ci) {
        int codepoint = event.codepoint();
        if (codepoint == 0x3000 || (codepoint >= 0xFF01 && codepoint <= 0xFF5E)) {
            WindowsImeShapeEnforcer.forceHalfwidthIfEnabled(Minecraft.getInstance().getWindow());
        }
    }

    // Clears a stuck FULLSHAPE mode once per composition, so the first committed char is already half-width.
    @Inject(method = "textEditing", at = @At("TAIL"))
    private void koreanify$enforceHalfwidthWhileComposing(final long handle, final @Nullable PreeditEvent event, CallbackInfo ci) {
        boolean composing = event != null;
        if (composing && !this.composing) {
            WindowsImeShapeEnforcer.forceHalfwidthIfEnabled(Minecraft.getInstance().getWindow());
        }
        this.composing = composing;
    }
}
