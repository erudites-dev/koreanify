package dev.erudites.mods.koreanify.client.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonConfigTest {

    @Test
    @DisplayName("a category written as null falls back to its defaults and is rewritten as a block")
    void restoresNullCategory(@TempDir final Path configDir) throws IOException {
        Path file = configDir.resolve("koreanify.json5");
        Files.writeString(file, """
            {
              "command": {
                "command_search_korean_only": false
              },
              // 검색 관련 설정 카테고리
              "search": null,
              "input": {
                "prevent_windows_fullwidth_switching": true
              }
            }
            """);

        KoreanifyConfig loaded = new KoreanifyConfig().loadFrom(configDir);

        assertNotNull(loaded.search);
        assertTrue(loaded.search.latinAsHangulSearch);
        assertFalse(loaded.command.commandSearchKoreanOnly);
        String saved = Files.readString(file);
        assertFalse(saved.contains("null"));
        assertEquals(1, saved.split("검색 관련 설정 카테고리", -1).length - 1);
        KoreanifyConfig reloaded = new KoreanifyConfig().loadFrom(configDir);
        assertNotNull(reloaded.search);
        assertFalse(reloaded.command.commandSearchKoreanOnly);
    }
}
