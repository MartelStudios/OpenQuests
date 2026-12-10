package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.protocol.InputKey;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Names the default key of an input action. The key the player rebound it to never reaches the server.
 */
final class DefaultKeys {

    private DefaultKeys() {}

    /**
     * @return the key as the player reads it, such as {@code Ctrl + J}, {@code null} when unbound.
     */
    @Nullable
    static String label(boolean ctrl, boolean alt, boolean shift, @Nullable InputKey scancode, @Nullable InputKey keycode) {
        InputKey key = keycode != null ? keycode : scancode;
        if (key == null) return null;

        return (ctrl ? "Ctrl + " : "") + (alt ? "Alt + " : "") + (shift ? "Shift + " : "") + name(key);
    }

    @Nonnull
    private static String name(@Nonnull InputKey key) {
        // The digit row is Number0 to Number9
        return key.name().replaceFirst("^Number(?=\\d$)", "");
    }
}
