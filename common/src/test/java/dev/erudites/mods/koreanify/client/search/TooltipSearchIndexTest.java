package dev.erudites.mods.koreanify.client.search;

import dev.erudites.mods.koreanify.client.config.KoreanifyConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class TooltipSearchIndexTest {

    private static final Map<String, List<String>> TOOLTIPS = Map.of(
        "diamond", List.of("다이아몬드", "귀한 광물"),
        "iron", List.of("철 주괴", "흔한 광물"),
        "apple", List.of("사과")
    );
    private static final List<String> ITEMS = List.of("diamond", "iron", "apple");

    private static TooltipSearchIndex<String> buildIndex() {
        TooltipSearchIndex<String> index = new TooltipSearchIndex<>();
        Function<String, Stream<String>> linesOf = item -> TOOLTIPS.get(item).stream();
        index.build(ITEMS, linesOf, (contents, capturing) -> {
            contents.forEach(item -> capturing.apply(item).forEach(_ -> {}));
            return null;
        });
        return index;
    }

    @Test
    @DisplayName("korean matches join the vanilla results in their original order")
    void mergesInOriginalOrder() {
        TooltipSearchIndex<String> index = buildIndex();

        List<String> results = index.search("ㅅㄱ", _ -> List.of("diamond"));

        assertEquals(List.of("diamond", "apple"), results);
    }

    @Test
    @DisplayName("repeating the same query reuses the previous results")
    void reusesResultsForSameQuery() {
        TooltipSearchIndex<String> index = buildIndex();
        AtomicInteger vanillaCalls = new AtomicInteger();
        Function<String, List<String>> vanilla = _ -> {
            vanillaCalls.incrementAndGet();
            return new ArrayList<>();
        };

        List<String> first = index.search("철", vanilla);
        List<String> second = index.search("철", vanilla);

        assertSame(first, second);
        assertEquals(1, vanillaCalls.get());
        assertEquals(List.of("iron"), second);
    }

    @Test
    @DisplayName("description lines are only searched when the option is on")
    void searchesDescriptionsOnlyWhenEnabled() {
        TooltipSearchIndex<String> index = buildIndex();
        KoreanifyConfig.SearchConfig config = KoreanifyConfig.get().search;
        boolean previous = config.tooltipLineSearch;
        try {
            config.tooltipLineSearch = false;
            assertEquals(List.of(), index.search("광물", _ -> List.of()));

            config.tooltipLineSearch = true;
            assertEquals(List.of("diamond", "iron"), index.search("광물", _ -> List.of()));
        } finally {
            config.tooltipLineSearch = previous;
        }
    }
}
