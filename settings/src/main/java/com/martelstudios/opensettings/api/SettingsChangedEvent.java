package com.martelstudios.opensettings.api;

import com.hypixel.hytale.event.IEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Set;
import java.util.UUID;

/**
 * Fired after settings of one mod changed. Keyed on that mod's namespace, so a mod hears about its
 * own settings only: {@code getEventRegistry().register(SettingsChangedEvent.class, "mymod", ...)}.
 */
public final class SettingsChangedEvent implements IEvent<String> {

    private final String namespace;
    private final Set<Setting<?>> changed;
    private final UUID player;

    public SettingsChangedEvent(@Nonnull String namespace, @Nonnull Set<Setting<?>> changed, @Nullable UUID player) {
        this.namespace = namespace;
        this.changed = Set.copyOf(changed);
        this.player = player;
    }

    /**
     * @return the mod whose settings changed.
     */
    @Nonnull
    public String getNamespace() {
        return namespace;
    }

    /**
     * @return the settings written or cleared, all of {@link #getNamespace()}.
     */
    @Nonnull
    public Set<Setting<?>> getChanged() {
        return changed;
    }

    /**
     * @return whose values changed, {@code null} when the server layer did, which every player
     * without a choice of their own reads.
     */
    @Nullable
    public UUID getPlayer() {
        return player;
    }
}
