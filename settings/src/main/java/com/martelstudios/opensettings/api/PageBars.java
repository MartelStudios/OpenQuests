package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.BooleanSupplier;

final class PageBars {
    private record Registration(@Nonnull PageBarProvider provider) {}

    @Nullable
    private volatile Registration current;

    @Nonnull
    synchronized AutoCloseable register(@Nonnull PageBarProvider provider) {
        if (current != null) throw new IllegalStateException("A page bar provider is already registered");
        var registration = new Registration(provider);
        current = registration;
        return () -> {
            synchronized (this) {
                if (current == registration) clear();
            }
        };
    }

    synchronized void clear() {
        current = null;
    }

    @Nonnull
    Optional<PageBar> create(@Nonnull PlayerRef player, @Nonnull String activeId, @Nonnull String themeId) {
        var registration = current;
        if (registration == null) return Optional.empty();
        return registration.provider().create(player, activeId, themeId).map(bar -> new Session(registration, bar));
    }

    private final class Session implements PageBar {
        private final Registration registration;
        private final PageBar delegate;
        private boolean closed;

        private Session(@Nonnull Registration registration, @Nonnull PageBar delegate) {
            this.registration = registration;
            this.delegate = delegate;
        }

        /** Draws only while the original provider remains registered. */
        @Override
        public void render(@Nonnull String slot, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
            if (!closed && registration == current) delegate.render(slot, ui, events);
        }

        /** Ignores input after dismissal or provider replacement. */
        @Override
        @Nonnull
        public Result handle(@Nullable String token, @Nonnull BooleanSupplier mayLeave) {
            if (closed || registration != current || token == null) return Result.IGNORED;
            return delegate.handle(token, mayLeave);
        }

        /** Releases the provider session at most once. */
        @Override
        public void close() {
            if (closed) return;
            closed = true;
            delegate.close();
        }
    }
}
