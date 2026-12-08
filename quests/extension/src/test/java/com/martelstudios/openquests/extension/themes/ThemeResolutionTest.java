package com.martelstudios.openquests.extension.themes;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The tracker reads its theme every tick: it is resolved again only when what it came from changed.
 */
class ThemeResolutionTest {

    private final AtomicReference<String> choice = new AtomicReference<>("Classic");
    private final AtomicInteger resolutions = new AtomicInteger();

    private final ThemeResolution<String> resolution = new ThemeResolution<>(() -> List.of(choice.get()), () -> {
        resolutions.incrementAndGet();
        return new ThemeResolution.Resolved<>(new Theme(choice.get(), Map.of(), Map.of()), "Display" + choice.get());
    });

    @Test
    void resolvesOnceWhileNothingChanges() {
        ThemeResolution.Resolved<String> first = resolution.get();

        assertSame(first, resolution.get());
        assertEquals(1, resolutions.get());
    }

    @Test
    void resolvesAgainOnceTheChoiceChanges() {
        resolution.get();
        choice.set("Cinematic");

        assertEquals("DisplayCinematic", resolution.get().display());
        assertEquals(2, resolutions.get());
    }
}
