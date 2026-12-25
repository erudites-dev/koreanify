package dev.erudites.mods.koreanify.client;

import dev.erudites.mods.koreanify.client.config.KoreanifyConfig;
import dev.erudites.mods.koreanify.client.debug.DebugLog;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class KoreanifyClientMod {

    public static final String MODID = "koreanify";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    private KoreanifyClientMod() {}

    public static void initializeConfig(final Path configDir) {
        KoreanifyConfig.initialize(configDir);
        DebugLog.environment();
    }

    public static Identifier id(final String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
