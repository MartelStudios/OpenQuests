package com.martelstudios.openmenu.api;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/** A destination contributed by a mod. */
@FunctionalInterface
public interface TabAction {
    /**
     * Opens the destination on the calling player's world thread. Escape leads back to the menu from a custom page
     * or the world map open by the time this returns; a page opened later is on its own.
     */
    void open(@Nonnull PlayerRef player);
}
