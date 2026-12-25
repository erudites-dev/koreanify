package dev.erudites.mods.koreanify.client.debug;

import com.mojang.blaze3d.platform.Window;
import dev.erudites.mods.koreanify.client.KoreanifyClientMod;
import dev.erudites.mods.koreanify.client.config.KoreanifyConfig;
import dev.erudites.mods.koreanify.client.ime.PreeditResult;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.PreeditEvent;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class DebugLog {

    private static final String PROPERTY = "koreanify.debug";
    private static final boolean ENABLED = isEnabled(System.getProperty(PROPERTY));

    private DebugLog() {}

    static boolean isEnabled(final @Nullable String value) {
        return value != null && (value.isBlank() || Boolean.parseBoolean(value.strip()));
    }

    public static void environment() {
        if (!ENABLED) {
            return;
        }
        log("Debug logging enabled. Non-ASCII text you type, including Korean, will appear in this log.");
        log(
            "os={} {} ({}), java={}, locale={}",
            System.getProperty("os.name"),
            System.getProperty("os.version"),
            System.getProperty("os.arch"),
            System.getProperty("java.version"),
            System.getProperty("user.language")
        );
        log(
            "imeEnv: XMODIFIERS={}, SDL_IM_MODULE={}, GTK_IM_MODULE={}, XDG_SESSION_TYPE={}",
            System.getenv("XMODIFIERS"),
            System.getenv("SDL_IM_MODULE"),
            System.getenv("GTK_IM_MODULE"),
            System.getenv("XDG_SESSION_TYPE")
        );
        KoreanifyConfig config = KoreanifyConfig.get();
        log(
            "config: commandSearchKoreanOnly={}, latinAsHangulSearch={}, hangulAsLatinSearch={}, tooltipLineSearch={}, preventWindowsFullwidthSwitching={}",
            config.command.commandSearchKoreanOnly,
            config.search.latinAsHangulSearch,
            config.search.hangulAsLatinSearch,
            config.search.tooltipLineSearch,
            config.input.preventWindowsFullwidthSwitching
        );
    }

    public static void textInputStarted(final boolean alreadyEnabled, final boolean imeRequested) {
        if (!ENABLED) {
            return;
        }
        log(
            "startTextInput: alreadyEnabled={}, imeRequested={}, glfwPlatform=0x{}",
            alreadyEnabled,
            imeRequested,
            Integer.toHexString(GLFW.glfwGetPlatform())
        );
    }

    public static void textInputStopped(final boolean wasEnabled) {
        if (!ENABLED || !wasEnabled) {
            return;
        }
        log("stopTextInput");
    }

    public static void textInput(final String text) {
        if (!ENABLED) {
            return;
        }
        log("textInput: text={}", mask(text));
    }

    public static void textEditing(final @Nullable PreeditEvent event) {
        if (!ENABLED) {
            return;
        }
        if (event == null) {
            log("textEditing: end");
        } else {
            log("textEditing: text={}, caret={}", mask(event.fullText()), event.caretPosition());
        }
    }

    public static void preeditTarget(final GuiEventListener element) {
        if (!ENABLED) {
            return;
        }
        GuiEventListener focused = element instanceof ContainerEventHandler container ? container.getFocused() : null;
        log("submitPreedit: target={}, focused={}", className(element), className(focused));
    }

    public static void preeditResult(final PreeditResult result) {
        if (!ENABLED) {
            return;
        }
        switch (result) {
            case PreeditResult.Commit(String text) -> log("preedit: commit, text={}", mask(text));
            case PreeditResult.Cancel(_) -> log("preedit: cancel");
            case PreeditResult.Notify(String value) -> log("preedit: notify, valueLength={}", value.length());
            case PreeditResult.Unchanged() -> log("preedit: unchanged");
        }
    }

    public static void imeReset() {
        if (!ENABLED) {
            return;
        }
        log("resetIme");
    }

    public static void imeUnavailable(final Window window, final String reason) {
        if (!ENABLED) {
            return;
        }
        log("windowsIme: {}, window={}", reason, window.handle());
    }

    public static void imeConversionStatus(final boolean read, final int conversion) {
        if (!ENABLED) {
            return;
        }
        log("windowsIme: read={}, conversionMode=0x{}", read, Integer.toHexString(conversion));
    }

    static String mask(final String text) {
        StringBuilder builder = new StringBuilder("\"");
        text.codePoints().forEach(codepoint -> {
            if (codepoint < 0x80) {
                builder.append('*');
            } else {
                builder.appendCodePoint(codepoint).append(String.format("(U+%04X)", codepoint));
            }
        });
        return builder.append('"').toString();
    }

    private static String className(final @Nullable Object object) {
        if (object == null) {
            return "null";
        }
        String name = object.getClass().getName();
        return name.substring(name.lastIndexOf('.') + 1);
    }

    private static void log(final String message, final Object... arguments) {
        KoreanifyClientMod.LOGGER.info("[debug] " + message, arguments);
    }
}
