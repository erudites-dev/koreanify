package dev.erudites.mods.koreanify.mixin.screens;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.erudites.mods.koreanify.client.search.ComposedSearch;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.searchtree.SearchTree;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(RecipeBookComponent.class)
abstract class RecipeBookComponentMixin {

    @Shadow
    private @Nullable EditBox searchBox;

    @WrapOperation(
        method = "updateCollections",
        at = @At(
            value = "INVOKE",
            target = "Ljava/lang/String;isEmpty()Z",
            ordinal = 0
        )
    )
    private boolean koreanify$wrapIsEmpty(String instance, Operation<Boolean> original) {
        return original.call(instance) && !ComposedSearch.composing(this.searchBox);
    }

    @WrapOperation(
        method = "updateCollections",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/searchtree/SearchTree;search(Ljava/lang/String;)Ljava/util/List;"
        )
    )
    private List<RecipeCollection> koreanify$wrapSearch(
        final SearchTree<RecipeCollection> instance,
        final String searchTarget,
        Operation<List<RecipeCollection>> original
    ) {
        String composedTarget = ComposedSearch.query(this.searchBox);
        return original.call(instance, composedTarget.isEmpty() ? searchTarget : composedTarget);
    }
}
