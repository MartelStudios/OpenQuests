package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import java.util.Optional;

/** Creates optional page navigation for compatible hosts. */
@FunctionalInterface
public interface PageBarProvider {
    /** Returns an empty result when the player cannot use the bar. */
    @Nonnull
    Optional<PageBar> create(@Nonnull PlayerRef player, @Nonnull String activeId, @Nonnull String themeId);
}
