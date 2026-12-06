package dev.erudites.mods.koreanify.mixin.screens;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.erudites.mods.koreanify.client.search.ComposedSearch;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.searchtree.SearchTree;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(RecipeBookComponent.class)
abstract class RecipeBookComponentMixin {

    @Shadow
    private @Nullable EditBox searchBox;
    @Shadow
    private String lastSearch;
    @Shadow
    private boolean ignoreTextInput;
    @Shadow
    protected abstract void checkSearchStringUpdate();
    @Shadow
    protected abstract void pirateSpeechForThePeople(String text);
    @Shadow
    protected abstract boolean isFiltering();
    @Shadow
    protected abstract void updateCollections(boolean resetPage, boolean isFiltering);

    @Inject(method = "preeditUpdated", at = @At("RETURN"))
    private void koreanify$preeditUpdated(final @Nullable PreeditEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (ComposedSearch.shouldRefresh(this.ignoreTextInput, this.searchBox)) {
            this.checkSearchStringUpdate();
        }
    }

    @WrapMethod(method = "checkSearchStringUpdate")
    private void koreanify$wrapCheckSearchStringUpdate(Operation<Void> original) {
        if (this.searchBox == null) {
            original.call();
            return;
        }
        String searchText = ComposedSearch.query(this.searchBox);
        this.pirateSpeechForThePeople(searchText);
        if (!searchText.equals(this.lastSearch)) {
            this.updateCollections(false, this.isFiltering());
            this.lastSearch = searchText;
        }
    }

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
