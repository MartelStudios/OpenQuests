package com.martelstudios.opensettings.api;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import java.util.function.Predicate;

/**
 * A key players see at the bottom right of the screen while they play, above the game's own.
 *
 * @param actionId the file name of a {@code Server/InputActions} asset
 * @param nameKey  the translation key of what the key opens, a word or two
 * @param mayUse   whether the key does anything for a player, who is not shown it otherwise
 */
public record KeyHint(@Nonnull String actionId, @Nonnull String nameKey, @Nonnull Predicate<PlayerRef> mayUse) {

    /**
     * @return whether a player sees this hint, while {@link OpenSettings#KEY_HINTS} shows any.
     */
    @Nonnull
    public Setting<Boolean> setting() {
        return Setting.player(OpenSettings.KEY_HINTS.namespace(), OpenSettings.KEY_HINTS.key() + "." + actionId, Codec.BOOLEAN, true);
    }
}
