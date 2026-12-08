package com.martelstudios.openquests.extension.themes;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Supplier;

/**
 * A theme and its display, resolved again only when what they were resolved from changed: the
 * server's choice, the theme assets, the registered displays. The tracker reads them every tick.
 *
 * @param <D> the kind of display
 */
final class ThemeResolution<D> {

    /**
     * @param theme   the documents to draw with
     * @param display the display that draws them
     */
    record Resolved<D>(@Nonnull Theme theme, @Nonnull D display) {}

    private record Entry<D>(List<Object> key, Resolved<D> resolved) {}

    private final Supplier<List<Object>> key;
    private final Supplier<Resolved<D>> resolve;

    // Two threads may both resolve after a change; they agree, so the last one written wins harmlessly
    private volatile Entry<D> last;

    /**
     * @param key     what the resolution depends on, compared by {@code equals}; assets compare by identity
     * @param resolve the full resolution, run when the key changed
     */
    ThemeResolution(@Nonnull Supplier<List<Object>> key, @Nonnull Supplier<Resolved<D>> resolve) {
        this.key = key;
        this.resolve = resolve;
    }

    /**
     * @return the theme and display for the current state, resolved again if it changed.
     */
    @Nonnull
    Resolved<D> get() {
        List<Object> now = key.get();
        Entry<D> entry = last;
        if (entry != null && entry.key().equals(now)) return entry.resolved();

        Resolved<D> resolved = resolve.get();
        last = new Entry<>(now, resolved);
        return resolved;
    }
}
