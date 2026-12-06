package dev.erudites.mods.koreanify.client.ime;

import org.jspecify.annotations.Nullable;

public sealed interface PreeditResult {

    PreeditResult UNCHANGED = new Unchanged();
    PreeditResult CANCEL = new Cancel(null);

    record Unchanged() implements PreeditResult {}

    record Cancel(@Nullable String restoredValue) implements PreeditResult {}

    record Notify(String value) implements PreeditResult {}

    record Commit(String text) implements PreeditResult {}
}
