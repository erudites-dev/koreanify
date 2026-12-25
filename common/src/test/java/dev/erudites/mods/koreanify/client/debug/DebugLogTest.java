package dev.erudites.mods.koreanify.client.debug;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebugLogTest {

    @Test
    void enabledByTrueOrBareProperty() {
        assertTrue(DebugLog.isEnabled("true"));
        assertTrue(DebugLog.isEnabled(""));
        assertFalse(DebugLog.isEnabled("false"));
        assertFalse(DebugLog.isEnabled(null));
    }

    @Test
    void masksAsciiAndKeepsOtherCodepoints() {
        assertEquals("\"****\"", DebugLog.mask("/a 1"));
        assertEquals("\"*안(U+C548)\uFF21(U+FF21)\"", DebugLog.mask("x안\uFF21"));
    }
}
