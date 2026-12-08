package dev.erudites.mods.koreanify.mixin.screens;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.erudites.mods.koreanify.client.search.KoreanSearchMatcher;
import net.minecraft.client.gui.screens.debug.DebugEnvironmentAttributeOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(DebugEnvironmentAttributeOptionsScreen.class)
abstract class DebugEnvironmentAttributeOptionsScreenMixin {

    @WrapMethod(method = "matches")
    private static boolean koreanify$wrapMatches(
        final String text,
        final String filter,
        Operation<Boolean> original
    ) {
        return original.call(text, filter) || KoreanSearchMatcher.matches(text, filter);
    }
}
