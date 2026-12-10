package com.martelstudios.opendialogues.map;

import com.hypixel.hytale.protocol.packets.worldmap.ContextMenuItem;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * A character's standing for one player, as a {@link CharacterStatusProvider} sees it.
 *
 * @param image     overrides the character's icon, {@code null} to keep it.
 * @param priority  the highest one with an image gives the icon.
 * @param onCompass whether the marker also shows on the compass.
 * @param menu      the entries a right-click on the marker offers.
 */
public record CharacterMapStatus(@Nullable String image, int priority, boolean onCompass, @Nonnull List<ContextMenuItem> menu) {

    /**
     * A status whose marker offers nothing on a right-click.
     */
    public CharacterMapStatus(@Nullable String image, int priority, boolean onCompass) {
        this(image, priority, onCompass, List.of());
    }
}
