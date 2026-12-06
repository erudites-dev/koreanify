package dev.erudites.mods.koreanify.mixin.components;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.erudites.mods.koreanify.client.ime.PreeditComposer;
import dev.erudites.mods.koreanify.client.ime.PreeditDispatcher;
import dev.erudites.mods.koreanify.client.ime.PreeditOverlayState;
import dev.erudites.mods.koreanify.client.ime.PreeditState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import net.minecraft.client.input.PreeditEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(EditBox.class)
abstract class EditBoxMixin implements PreeditState {

    @Shadow
    private String value;
    @Shadow
    private int maxLength;
    @Shadow
    private int displayPos;
    @Shadow
    private int cursorPos;
    @Shadow
    private int highlightPos;
    @Shadow
    private int textX;
    @Shadow
    private @Nullable IMEPreeditOverlay preeditOverlay;
    @Shadow
    private @Nullable Consumer<String> responder;
    @Shadow
    protected abstract void scrollTo(int pos);
    @Shadow
    protected abstract void updateTextPosition();
    @Shadow
    public abstract void insertText(String input);

    @Unique
    private final PreeditDispatcher preeditDispatcher = new PreeditDispatcher();

    @Override
    public String koreanify$composition() {
        return this.preeditDispatcher.composition();
    }

    @WrapMethod(method = "setValue")
    private void koreanify$wrapSetValue(final String value, Operation<Void> original) {
        if (this.preeditDispatcher.composition().isEmpty()) {
            original.call(value);
            return;
        }
        if (value.equals(this.preeditDispatcher.merge(this.value, this.cursorPos).text())) {
            return;
        }
        this.preeditDispatcher.cancel();
        original.call(value);
    }

    @Inject(method = "preeditUpdated", at = @At("RETURN"))
    private void koreanify$preeditUpdated(final @Nullable PreeditEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (this.preeditOverlay != null) {
            ((PreeditOverlayState) this.preeditOverlay).koreanify$markInlined();
        }
        this.preeditDispatcher.apply(
            event,
            this.value,
            this.cursorPos,
            this.highlightPos,
            mergedText -> mergedText.length() <= this.maxLength,
            this::insertText,
            this.responder
        );
    }

    @WrapMethod(method = "extractWidgetRenderState")
    private void koreanify$wrapExtractWidgetRenderState(
        final GuiGraphicsExtractor graphics,
        final int mouseX,
        final int mouseY,
        final float delta,
        Operation<Void> original
    ) {
        if (this.preeditDispatcher.composition().isEmpty()) {
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        String previousValue = this.value;
        int previousCursor = this.cursorPos;
        int previousHighlight = this.highlightPos;
        int previousDisplay = this.displayPos;
        int previousTextX = this.textX;
        PreeditComposer.MergeResult result = this.preeditDispatcher.merge(this.value, this.cursorPos);
        this.value = result.text();
        this.cursorPos = result.cursor();
        this.highlightPos = result.cursor();
        this.scrollTo(this.cursorPos);
        this.updateTextPosition();
        try {
            original.call(graphics, mouseX, mouseY, delta);
        } finally {
            this.value = previousValue;
            this.cursorPos = previousCursor;
            this.highlightPos = previousHighlight;
            this.displayPos = previousDisplay;
            this.textX = previousTextX;
        }
    }
}
