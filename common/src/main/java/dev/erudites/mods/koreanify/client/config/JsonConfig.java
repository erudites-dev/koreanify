package dev.erudites.mods.koreanify.client.config;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.erudites.mods.koreanify.client.KoreanifyClientMod;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public abstract class JsonConfig<T extends JsonConfig<T>> {

    private static final Gson GSON = new GsonBuilder()
        .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
        .create();

    private @Nullable Path configDir;

    protected abstract String fileName();

    public T setup(final Path configDir) {
        T loaded = this.loadFrom(configDir);
        ((JsonConfig<?>) loaded).configDir = configDir;
        return loaded;
    }

    public void saveConfig() {
        if (this.configDir != null) {
            this.saveTo(this.configDir);
        }
    }

    @SuppressWarnings("unchecked")
    public T loadFrom(final Path configDir) {
        Path file = configDir.resolve(this.fileName());
        if (!Files.exists(file)) {
            this.saveTo(configDir);
            return (T) this;
        }
        try {
            String raw = Files.readString(file);
            T loaded = (T) GSON.fromJson(stripComments(raw), this.getClass());
            if (loaded == null) {
                loaded = (T) this;
            }
            restoreNullFields(loaded, this);
            loaded.saveTo(configDir);
            return loaded;
        } catch (Exception e) {
            KoreanifyClientMod.LOGGER.warn("Failed to load config '{}', using defaults", this.fileName(), e);
            return (T) this;
        }
    }

    private static void restoreNullFields(final Object loaded, final Object defaults) throws IllegalAccessException {
        for (Field field : instanceFields(loaded.getClass())) {
            if (field.getType().isPrimitive()) {
                continue;
            }
            Object value = field.get(loaded);
            Object defaultValue = field.get(defaults);
            if (value == null) {
                field.set(loaded, defaultValue);
            } else if (isConfigCategory(field.getType())) {
                restoreNullFields(value, defaultValue);
            }
        }
    }

    public void saveTo(final Path configDir) {
        Path file = configDir.resolve(this.fileName());
        try {
            Files.createDirectories(configDir);
            String content;
            if (Files.exists(file)) {
                String existing = Files.readString(file)
                    .replace("\r\n", "\n")
                    .replace("\r", "\n");
                content = Merger.merge(existing, this);
            } else {
                content = serialize(this);
            }
            Files.writeString(file, content);
        } catch (IOException e) {
            KoreanifyClientMod.LOGGER.warn("Failed to save config '{}'", this.fileName(), e);
        }
    }

    private static final class Merger {
        private final JsonConfig<?> config;
        private final Field[] topFields;
        private final String[] lines;
        private final List<String> output;

        private Merger(final String existing, final JsonConfig<?> config) {
            this.config = config;
            this.topFields = instanceFields(config.getClass());
            this.lines = existing.split("\n", -1);
            this.output = new ArrayList<>(lines.length + 16);
        }

        static String merge(final String existing, final JsonConfig<?> config) {
            return new Merger(existing, config).run();
        }

        private String run() {
            Set<String> handledTopKeys = new HashSet<>();
            int i = 0;
            while (i < lines.length) {
                String line = lines[i];
                if (isClosingBrace(line.trim())) {
                    insertMissingFields(topFields, config, "  ", handledTopKeys);
                    output.add(line);
                    i++;
                } else {
                    int next = tryMatchTopField(i, handledTopKeys);
                    if (next > i) {
                        i = next;
                    } else {
                        output.add(line);
                        i++;
                    }
                }
            }
            return String.join("\n", output);
        }

        private int tryMatchTopField(final int i, final Set<String> handledTopKeys) {
            String line = lines[i];
            for (Field topField : topFields) {
                String key = toSnakeCase(topField);
                if (!handledTopKeys.contains(key)) {
                    try {
                        Object value = topField.get(config);
                        boolean isCategory = isConfigCategory(topField.getType());
                        if (isCategory && matchesCategoryStart(line, key)) {
                            handledTopKeys.add(key);
                            output.add(line);
                            return mergeCategoryBlock(i + 1, topField.getType(), value);
                        } else if (matchesFieldLine(line, key)) {
                            handledTopKeys.add(key);
                            if (isCategory) {
                                replaceWithCategoryBlock(line, key, value);
                            } else {
                                output.add(replaceValue(line, key, value));
                            }
                            return i + 1;
                        }
                    } catch (IllegalAccessException _) {}
                }
            }
            return i;
        }

        private void replaceWithCategoryBlock(final String line, final String key, final Object catObj) {
            String indent = line.substring(0, line.length() - line.stripLeading().length());
            StringBuilder fields = new StringBuilder();
            appendFields(fields, catObj, indent + "  ");
            output.add(indent + "\"" + key + "\": {");
            output.addAll(Arrays.asList(fields.toString().stripTrailing().split("\n", -1)));
            output.add(indent + "}" + (line.stripTrailing().endsWith(",") ? "," : ""));
        }

        private int mergeCategoryBlock(int i, final Class<?> catType, final Object catObj) {
            Field[] catFields = instanceFields(catType);
            Set<String> handledCatKeys = new HashSet<>();
            while (i < lines.length) {
                String line = lines[i];
                if (isClosingBrace(line.trim())) {
                    insertMissingFields(catFields, catObj, "    ", handledCatKeys);
                    output.add(line);
                    return i + 1;
                }
                int next = tryMatchCatField(line, i, catFields, catObj, handledCatKeys);
                if (next > i) {
                    i = next;
                } else {
                    output.add(line);
                    i++;
                }
            }
            return i;
        }

        private int tryMatchCatField(
            final String line,
            final int i,
            final Field[] catFields,
            final Object catObj,
            final Set<String> handledCatKeys
        ) {
            for (Field catField : catFields) {
                String key = toSnakeCase(catField);
                if (!handledCatKeys.contains(key) && !isConfigCategory(catField.getType()) && matchesFieldLine(line, key)) {
                    try {
                        handledCatKeys.add(key);
                        output.add(replaceValue(line, key, catField.get(catObj)));
                        return i + 1;
                    } catch (IllegalAccessException _) {}
                }
            }
            return i;
        }

        private void insertMissingFields(
            final Field[] fields,
            final Object obj,
            final String indent,
            final Set<String> handled
        ) {
            List<Field> missing = Arrays.stream(fields)
                .filter(field -> !handled.contains(toSnakeCase(field)))
                .toList();
            if (missing.isEmpty()) {
                return;
            }
            addTrailingCommaIfNeeded();
            for (int j = 0; j < missing.size(); j++) {
                StringBuilder sb = new StringBuilder();
                appendComment(sb, missing.get(j), indent);
                appendEntry(sb, missing.get(j), obj, indent, j < missing.size() - 1);
                output.addAll(Arrays.asList(sb.toString().stripTrailing().split("\n", -1)));
            }
        }

        private void addTrailingCommaIfNeeded() {
            for (int k = output.size() - 1; k >= 0; k--) {
                String t = output.get(k).trim();
                if (!t.isEmpty() && !t.startsWith("//")) {
                    if (!t.endsWith("{") && !t.endsWith(",")) {
                        output.set(k, output.get(k) + ",");
                    }
                    break;
                }
            }
        }

        private static boolean isClosingBrace(final String trimmed) {
            return trimmed.equals("}") || trimmed.equals("},");
        }

        private static boolean matchesCategoryStart(final String line, final String key) {
            return line.matches("\\s*\"" + Pattern.quote(key) + "\"\\s*:\\s*\\{.*");
        }

        private static boolean matchesFieldLine(final String line, final String key) {
            return line.matches("\\s*\"" + Pattern.quote(key) + "\"\\s*:[^{].*");
        }

        private static String replaceValue(final String line, final String key, final Object newValue) {
            Pattern pattern = Pattern.compile("^(\\s*\"" + Pattern.quote(key) + "\"\\s*:\\s*)(.*?)(,?)(\\s*)$");
            Matcher matcher = pattern.matcher(line);
            if (matcher.find()) {
                return matcher.group(1) + formatValue(newValue) + matcher.group(3) + matcher.group(4);
            }
            return line;
        }

        private static String toSnakeCase(final Field field) {
            return FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES.translateName(field);
        }
    }

    private static String serialize(final JsonConfig<?> config) {
        StringBuilder builder = new StringBuilder();
        builder.append("{\n");
        appendFields(builder, config, "  ");
        builder.append("}\n");
        return builder.toString();
    }

    private static void appendFields(final StringBuilder builder, final Object obj, final String indent) {
        Field[] fields = instanceFields(obj.getClass());
        for (int i = 0; i < fields.length; i++) {
            appendComment(builder, fields[i], indent);
            appendEntry(builder, fields[i], obj, indent, i < fields.length - 1);
        }
    }

    private static void appendComment(final StringBuilder builder, final Field field, final String indent) {
        Comment comment = field.getAnnotation(Comment.class);
        if (comment == null) {
            return;
        }
        appendCommentLines(builder, comment.value(), indent);
        appendValueHint(builder, field.getType(), indent);
    }

    private static void appendCommentLines(final StringBuilder builder, final String[] lines, final String indent) {
        for (String line : lines) {
            builder.append(indent)
                .append("// ")
                .append(line)
                .append("\n");
        }
    }

    private static void appendValueHint(final StringBuilder builder, final Class<?> type, final String indent) {
        if (type == boolean.class || type == Boolean.class) {
            builder.append(indent)
                .append("// values: true / false\n");
        } else if (type.isEnum()) {
            String values = Arrays.stream(type.getEnumConstants())
                .map(Object::toString)
                .collect(Collectors.joining(", ", "[", "]"));
            builder.append(indent)
                .append("// values: ")
                .append(values)
                .append("\n");
        }
    }

    private static void appendEntry(final StringBuilder builder, final Field field, final Object obj, final String indent, final boolean trailingComma) {
        String key = FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES.translateName(field);
        String comma = trailingComma ? "," : "";
        try {
            Object value = field.get(obj);
            if (isConfigCategory(field.getType())) {
                appendCategoryEntry(builder, field.getType(), value, key, indent, comma);
            } else {
                appendValueEntry(builder, formatValue(value), key, indent, comma);
            }
        } catch (IllegalAccessException e) {
            KoreanifyClientMod.LOGGER.warn("Failed to serialize config field '{}'", field.getName(), e);
        }
    }

    private static void appendCategoryEntry(
        final StringBuilder builder,
        final Class<?> type,
        final Object value,
        final String key,
        final String indent,
        final String comma
    ) {
        Category category = type.getAnnotation(Category.class);
        if (category != null) {
            appendCommentLines(builder, category.value(), indent);
        }
        builder.append(indent)
            .append("\"")
            .append(key)
            .append("\": {\n");
        appendFields(builder, value, indent + "  ");
        builder.append(indent)
            .append("}")
            .append(comma)
            .append("\n");
    }

    private static void appendValueEntry(
        final StringBuilder builder,
        final String value,
        final String key,
        final String indent,
        final String comma
    ) {
        builder.append(indent)
            .append("\"")
            .append(key)
            .append("\": ")
            .append(value)
            .append(comma)
            .append("\n");
    }

    private static String formatValue(final Object value) {
        return switch (value) {
            case String s -> "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
            default -> String.valueOf(value);
        };
    }

    private static String stripComments(final String source) {
        StringBuilder builder = new StringBuilder(source.length());
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (c == '"') {
                i = copyString(source, builder, i);
            } else if (c == '/' && i + 1 < source.length()) {
                i = skipOrCopySlash(source, builder, i);
            } else {
                builder.append(c);
                i++;
            }
        }
        return builder.toString();
    }

    private static int copyString(final String source, final StringBuilder builder, int i) {
        builder.append(source.charAt(i++));
        while (i < source.length()) {
            char c = source.charAt(i++);
            builder.append(c);
            if (c == '\\' && i < source.length()) {
                builder.append(source.charAt(i++));
            } else if (c == '"') {
                break;
            }
        }
        return i;
    }

    private static int skipOrCopySlash(final String source, final StringBuilder builder, int i) {
        char next = source.charAt(i + 1);
        if (next == '/') {
            while (i < source.length() && source.charAt(i) != '\n') {
                i++;
            }
            return i;
        }
        if (next == '*') {
            i += 2;
            while (i + 1 < source.length() && !(source.charAt(i) == '*' && source.charAt(i + 1) == '/')) {
                i++;
            }
            return i + 2;
        }
        builder.append(source.charAt(i));
        return i + 1;
    }

    private static boolean isConfigCategory(final Class<?> type) {
        return type.isAnnotationPresent(Category.class);
    }

    private static Field[] instanceFields(final Class<?> clazz) {
        return Arrays.stream(clazz.getDeclaredFields())
            .filter(f -> !Modifier.isStatic(f.getModifiers()))
            .toArray(Field[]::new);
    }
}
