package dev.erudites.mods.koreanify.client.search;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KoreanSearchMatcherTest {

    @Test
    @DisplayName("choseong queries match the syllables they start")
    void matchesChoseong() {
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", "ㄷㅇㅇ"));
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", "ㅇㅁㄷ"));
        assertFalse(KoreanSearchMatcher.matches("다이아몬드", "ㄷㅁ"));
    }

    @Test
    @DisplayName("partly typed syllables match, including a trailing consonant")
    void matchesPartialSyllable() {
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", "다이아"));
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", "몬드"));
        assertTrue(KoreanSearchMatcher.matches("금 사과", "금ㅅ"));
    }

    @Test
    @DisplayName("latin queries typed with the ime off still match")
    void matchesKeyboardLayoutFallback() {
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", "ekdldkahsem"));
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", "ekdl"));
        assertTrue(KoreanSearchMatcher.matches("과일", "rhk"));
        assertTrue(KoreanSearchMatcher.matches("앉다", "dkswek"));
        assertFalse(KoreanSearchMatcher.matches("다이아몬드", "rksk"));
        assertFalse(KoreanSearchMatcher.matches("Diamond Sword", "ekdl"));
    }

    @Test
    @DisplayName("hangul queries typed with the ime on still match latin names")
    void matchesReverseKeyboardLayoutFallback() {
        assertTrue(KoreanSearchMatcher.matches("keepInventory", "ㅏㄷ데"));
        assertTrue(KoreanSearchMatcher.matches("Diamond Sword", "야므"));
        assertTrue(KoreanSearchMatcher.matches("showDeathMessages", "놰"));
        assertFalse(KoreanSearchMatcher.matches("keepInventory", "ㅎㄱ"));
    }

    @Test
    @DisplayName("a compound jamo left on its own still stands for both of its keys")
    void matchesCompoundJamoQuery() {
        assertTrue(KoreanSearchMatcher.matches("showDeathMessages", "ㅙ"));
    }

    @Test
    @DisplayName("hangul names keep matching hangul, the latin reading is not tried")
    void skipsReverseLayoutForHangulNames() {
        assertFalse(KoreanSearchMatcher.matches("다이아몬드", "ㅏㄷ데"));
    }

    @Test
    @DisplayName("hangul detection covers jamo and syllables, not other scripts")
    void detectsHangul() {
        assertTrue(KoreanSearchMatcher.containsHangul("다이아"));
        assertTrue(KoreanSearchMatcher.containsHangul("tnt ㅍ"));
        assertFalse(KoreanSearchMatcher.containsHangul("diamond"));
        assertFalse(KoreanSearchMatcher.containsHangul("ダイヤ"));
        assertFalse(KoreanSearchMatcher.containsHangul("鑽石"));
        assertFalse(KoreanSearchMatcher.containsHangul(null));
    }

    @Test
    @DisplayName("plain latin queries keep matching latin names")
    void matchesLatinNames() {
        assertTrue(KoreanSearchMatcher.matches("Diamond Sword", "diamond"));
        assertTrue(KoreanSearchMatcher.matches("Diamond Sword", "DIAMOND"));
        assertFalse(KoreanSearchMatcher.matches("Diamond Sword", "emerald"));
    }

    @Test
    @DisplayName("spaces are ignored on both sides")
    void ignoresSpaces() {
        assertTrue(KoreanSearchMatcher.matches("금 사과", "금사과"));
        assertTrue(KoreanSearchMatcher.matches("금사과", "금 사과"));
    }

    @Test
    @DisplayName("empty query matches, empty target does not")
    void handlesEmptyInput() {
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", ""));
        assertTrue(KoreanSearchMatcher.matches("다이아몬드", null));
        assertFalse(KoreanSearchMatcher.matches("", "다"));
        assertFalse(KoreanSearchMatcher.matches((String) null, "다"));
    }

    @Test
    @DisplayName("a target of only spaces matches only a query of only spaces")
    void handlesBlankTarget() {
        assertTrue(KoreanSearchMatcher.matches("  ", " "));
        assertFalse(KoreanSearchMatcher.matches("  ", "다"));
        assertFalse(KoreanSearchMatcher.matches("", " "));
    }

    @Test
    @DisplayName("queries made only of complete syllables or latin match exactly")
    void matchesExactQueries() {
        assertTrue(KoreanSearchMatcher.matches("철 곡괭이", "철곡"));
        assertFalse(KoreanSearchMatcher.matches("철 곡괭이", "철국"));
        assertTrue(KoreanSearchMatcher.matches("Iron Pickaxe", "npick"));
        assertFalse(KoreanSearchMatcher.matches("한그릇", "한글"));
    }

    @Test
    @DisplayName("a prepared target answers every kind of query like the plain one")
    void preparedTargetMatchesLikePlain() {
        KoreanSearchMatcher.Target diamond = KoreanSearchMatcher.prepare("다이아몬드");
        KoreanSearchMatcher.Target keep = KoreanSearchMatcher.prepare("keepInventory");

        assertTrue(KoreanSearchMatcher.matches(diamond, "ㄷㅇㅇ"));
        assertTrue(KoreanSearchMatcher.matches(diamond, "다이ㅇ"));
        assertTrue(KoreanSearchMatcher.matches(diamond, "몬드"));
        assertTrue(KoreanSearchMatcher.matches(diamond, "ekdl"));
        assertFalse(KoreanSearchMatcher.matches(diamond, "ㅏㄷ데"));
        assertTrue(KoreanSearchMatcher.matches(keep, "ㅏㄷ데"));
        assertFalse(KoreanSearchMatcher.matches(keep, "ekdl"));
        assertFalse(KoreanSearchMatcher.matches(KoreanSearchMatcher.prepare(null), "다"));
    }

    @Test
    @DisplayName("decomposes syllables into the jamo a keyboard produces")
    void decomposesToJamo() {
        assertTrue(KoreanSearchMatcher.toJamo("한글").startsWith("ㅎㅏㄴ"));
        assertTrue(KoreanSearchMatcher.isChoseong('ㄱ'));
        assertFalse(KoreanSearchMatcher.isChoseong('ㅏ'));
    }
}
