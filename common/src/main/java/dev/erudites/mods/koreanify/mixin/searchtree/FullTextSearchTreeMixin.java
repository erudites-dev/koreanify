package dev.erudites.mods.koreanify.mixin.searchtree;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.erudites.mods.koreanify.client.search.TooltipSearchIndex;
import net.minecraft.client.searchtree.FullTextSearchTree;
import net.minecraft.client.searchtree.SearchTree;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

@Mixin(FullTextSearchTree.class)
abstract class FullTextSearchTreeMixin<T> {

    @Unique
    private final TooltipSearchIndex<T> tooltipSearchIndex = new TooltipSearchIndex<>();

    @WrapOperation(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/searchtree/SearchTree;plainText(Ljava/util/List;Ljava/util/function/Function;)Lnet/minecraft/client/searchtree/SearchTree;"
        )
    )
    private SearchTree<T> koreanify$captureTooltipLines(
        final List<T> contents,
        final Function<T, Stream<String>> nameGetter,
        Operation<SearchTree<T>> original
    ) {
        return this.tooltipSearchIndex.build(contents, nameGetter, original::call);
    }

    @WrapMethod(method = "searchPlainText")
    private List<T> koreanify$wrapSearchPlainText(final String text, Operation<List<T>> original) {
        return this.tooltipSearchIndex.search(text, original::call);
    }
}
