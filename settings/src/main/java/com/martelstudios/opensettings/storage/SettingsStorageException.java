package com.martelstudios.opensettings.storage;

import javax.annotation.Nonnull;

/**
 * A backend could not do what was asked of it. Unchecked, as persistence sits under every read.
 */
public class SettingsStorageException extends RuntimeException {

    public SettingsStorageException(@Nonnull String message) {
        super(message);
    }

    public SettingsStorageException(@Nonnull String message, @Nonnull Throwable cause) {
        super(message, cause);
    }
}
