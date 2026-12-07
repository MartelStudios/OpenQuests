package com.martelstudios.openquests.extension.themes;

import com.martelstudios.opennavigation.events.RouteChangedEvent;

import javax.annotation.Nonnull;
import java.util.Map;

/**
 * How the journal is organized: what it reads and how a player moves through it. Its themes only
 * swap the documents it draws, under the keys it lists.
 */
public interface JournalDisplay {

    /**
     * @return the id themes name in their {@code Display} field.
     */
    @Nonnull
    String getId();

    /**
     * @return the version of the documents' element names; a theme written for another is not drawn.
     */
    int getContract();

    /**
     * @return the built-in document of every key this display draws, used where a theme names none.
     */
    @Nonnull
    Map<String, String> getDocuments();

    /**
     * Opens the journal where the route points, or moves the journal the player has open there.
     */
    void show(@Nonnull RouteChangedEvent event, @Nonnull Theme theme);
}
