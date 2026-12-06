package dev.erudites.mods.koreanify.client.search;

import dev.erudites.mods.koreanify.client.config.KoreanifyConfig;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

public final class TooltipSearchIndex<T> {

    private static final KoreanSearchMatcher.Target[] NO_TARGETS = new KoreanSearchMatcher.Target[0];

    private List<T> elements = List.of();
    private KoreanSearchMatcher.Target[] names = NO_TARGETS;
    private String[][] descriptionLines = new String[0][];
    private volatile KoreanSearchMatcher.Target @Nullable [][] descriptions;
    private volatile @Nullable LastSearch<T> lastSearch;

    public <R> R build(
        final List<T> contents,
        final Function<T, Stream<String>> linesOf,
        final BiFunction<List<T>, Function<T, Stream<String>>, R> builder
    ) {
        List<String[]> captured = new ArrayList<>(contents.size());
        R tree = builder.apply(contents, element -> {
            String[] lines = linesOf.apply(element).toArray(String[]::new);
            captured.add(lines);
            return Arrays.stream(lines);
        });
        if (captured.size() != contents.size()) {
            captured.clear();
            for (T element : contents) {
                captured.add(linesOf.apply(element).toArray(String[]::new));
            }
        }
        this.elements = List.copyOf(contents);
        this.names = captured.stream()
            .map(lines -> KoreanSearchMatcher.prepare(lines.length > 0 ? lines[0] : null))
            .toArray(KoreanSearchMatcher.Target[]::new);
        this.descriptionLines = captured.stream()
            .map(lines -> lines.length > 1 ? Arrays.copyOfRange(lines, 1, lines.length) : new String[0])
            .toArray(String[][]::new);
        if (KoreanifyConfig.get().search.tooltipLineSearch) {
            this.descriptions();
        }
        return tree;
    }

    public List<T> search(final String query, final Function<String, List<T>> vanillaSearch) {
        if (query.isEmpty() || this.elements.isEmpty()) {
            return vanillaSearch.apply(query);
        }
        KoreanifyConfig.SearchConfig config = KoreanifyConfig.get().search;
        SearchKey key = new SearchKey(query, config.tooltipLineSearch, config.latinAsHangulSearch, config.hangulAsLatinSearch);
        LastSearch<T> last = this.lastSearch;
        if (last != null && last.key().equals(key)) {
            return last.results();
        }
        List<T> results = this.merge(vanillaSearch.apply(query), query, key.tooltipLineSearch());
        this.lastSearch = new LastSearch<>(key, results);
        return results;
    }

    private List<T> merge(final List<T> vanillaResults, final String query, final boolean searchDescriptions) {
        KoreanSearchMatcher.Target[][] descriptions = searchDescriptions ? this.descriptions() : null;
        Set<T> vanillaMatched = new ReferenceOpenHashSet<>(vanillaResults);
        List<T> merged = new ArrayList<>(vanillaResults.size());
        boolean addedAny = false;
        for (int i = 0; i < this.names.length; i++) {
            T element = this.elements.get(i);
            if (vanillaMatched.contains(element)) {
                merged.add(element);
            } else if (KoreanSearchMatcher.matches(this.names[i], query)
                || (descriptions != null && matchesAny(descriptions[i], query))) {
                merged.add(element);
                addedAny = true;
            }
        }
        return List.copyOf(addedAny ? merged : vanillaResults);
    }

    private KoreanSearchMatcher.Target[][] descriptions() {
        KoreanSearchMatcher.Target[][] prepared = this.descriptions;
        if (prepared == null) {
            prepared = Arrays.stream(this.descriptionLines)
                .map(lines -> Arrays.stream(lines).map(KoreanSearchMatcher::prepare).toArray(KoreanSearchMatcher.Target[]::new))
                .toArray(KoreanSearchMatcher.Target[][]::new);
            this.descriptions = prepared;
        }
        return prepared;
    }

    private static boolean matchesAny(final KoreanSearchMatcher.Target[] lines, final String query) {
        for (KoreanSearchMatcher.Target line : lines) {
            if (KoreanSearchMatcher.matches(line, query)) {
                return true;
            }
        }
        return false;
    }

    private record SearchKey(String query, boolean tooltipLineSearch, boolean latinAsHangul, boolean hangulAsLatin) {}

    private record LastSearch<T>(SearchKey key, List<T> results) {}
}
