package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.opensettings.MemoryStorage;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class PageBarsTest {
    private final OpenSettings settings = new OpenSettings(new SettingValues(new MemoryStorage()), new SettingsRegistry(), event -> {});

    @Test
    void absentOrUnavailableProviderLeavesHostStandalone() throws Exception {
        assertTrue(create().isEmpty());
        try (var registration = settings.registerPageBar((player, active, theme) -> Optional.empty())) {
            assertTrue(create().isEmpty());
        }
    }

    @Test
    void staleRegistrationsAndSessionsCannotAffectReinstalledProvider() throws Exception {
        PageBarProvider provider = (player, active, theme) -> {
            assertEquals("opensettings:settings", active);
            assertEquals("Neon", theme);
            return Optional.of(new TestBar());
        };
        var first = settings.registerPageBar(provider);
        assertThrows(IllegalStateException.class, () -> settings.registerPageBar(provider));
        var old = create().orElseThrow();
        first.close();
        assertTrue(create().isEmpty());
        try (var second = settings.registerPageBar(provider)) {
            first.close();
            assertEquals(PageBar.Result.IGNORED, old.handle("leave", () -> true));
            var bar = create().orElseThrow();
            assertEquals(PageBar.Result.IGNORED, bar.handle("leave", () -> false));
            assertEquals(PageBar.Result.REDRAW, bar.handle("next", () -> fail("Pagination must stay on the page")));
            assertEquals(PageBar.Result.HANDLED, bar.handle("leave", () -> true));
            bar.close();
            assertEquals(PageBar.Result.IGNORED, bar.handle("leave", () -> true));
        }
    }

    private Optional<PageBar> create() {
        return settings.createPageBar(null, "opensettings:settings", "Neon");
    }

    private static final class TestBar implements PageBar {
        @Override
        public void render(String slot, UICommandBuilder ui, UIEventBuilder events) {}

        @Override
        public Result handle(String token, BooleanSupplier mayLeave) {
            if ("next".equals(token)) return Result.REDRAW;
            return mayLeave.getAsBoolean() ? Result.HANDLED : Result.IGNORED;
        }

        @Override
        public void close() {}
    }
}
