package dev.erudites.mods.koreanify.client.search;

import dev.erudites.mods.koreanify.client.ime.PreeditComposer;
import dev.erudites.mods.koreanify.client.ime.PreeditState;
import net.minecraft.client.gui.components.EditBox;
import org.jspecify.annotations.Nullable;

public final class ComposedSearch {

    private ComposedSearch() {}

    public static boolean shouldRefresh(final boolean ignoreTextInput, final @Nullable EditBox searchBox) {
        return !ignoreTextInput && searchBox != null && searchBox.isVisible();
    }

    public static boolean composing(final @Nullable EditBox searchBox) {
        return !composition(searchBox).isEmpty();
    }

    public static String query(final @Nullable EditBox searchBox) {
        if (searchBox == null) {
            return "";
        }
        return PreeditComposer.mergedSearchQuery(
            searchBox.getValue(),
            searchBox.getCursorPosition(),
            composition(searchBox)
        );
    }

    private static String composition(final @Nullable EditBox searchBox) {
        return searchBox instanceof PreeditState state ? state.koreanify$composition() : "";
    }
}
