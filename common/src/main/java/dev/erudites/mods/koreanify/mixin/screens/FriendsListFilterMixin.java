package dev.erudites.mods.koreanify.mixin.screens;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.erudites.mods.koreanify.client.search.KoreanSearchMatcher;
import net.minecraft.client.gui.screens.friends.FriendsListFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(FriendsListFilter.class)
abstract class FriendsListFilterMixin {

    @Shadow
    private String filter;

    @WrapMethod(method = "matchesFilter")
    private boolean koreanify$wrapMatchesFilter(final String playerName, Operation<Boolean> original) {
        return original.call(playerName) || KoreanSearchMatcher.matches(playerName, this.filter);
    }
}
