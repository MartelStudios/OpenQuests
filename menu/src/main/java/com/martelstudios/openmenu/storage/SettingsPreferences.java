package com.martelstudios.openmenu.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.hypixel.hytale.codec.Codec;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Stores order, shortcuts and hidden entries together in one OpenSettings value: a player's own, over the one the server gives to everybody else. */
public final class SettingsPreferences {
    static final Setting<String> KEY = Setting.player("openmenu", "preferences.v1", Codec.STRING, "");
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private final OpenSettings settings;

    /** Uses the running OpenSettings service as the persistence boundary. */
    public SettingsPreferences(@Nonnull OpenSettings settings) {
        this.settings = Objects.requireNonNull(settings);
    }

    /**
     * @param own whether the player may have a menu of their own
     * @return the player's own menu, or the server's when they have or may have none.
     */
    @Nonnull
    public MenuPreferences shown(@Nonnull UUID player, boolean own) {
        if (own) {
            var saved = read(player);
            if (saved.revision() > 0) return saved;
        }
        return read(null);
    }

    /**
     * Returns revision zero for missing, corrupt or foreign data.
     *
     * @param owner whose menu, {@code null} for the server's.
     */
    @Nonnull
    public MenuPreferences read(@Nullable UUID owner) {
        if (!settings.isSet(owner, KEY)) return MenuPreferences.EMPTY;
        String raw = owner == null ? settings.readServer(KEY) : settings.read(owner, KEY);
        try {
            Stored stored = JSON.fromJson(raw, Stored.class);
            if (stored != null && Objects.equals(owner, stored.owner()) && stored.preferences() != null
                    && stored.preferences().revision() > 0) {
                return stored.preferences();
            }
        } catch (RuntimeException invalidData) {
            // Gson wraps record constructor validation failures in RuntimeException.
        }
        return MenuPreferences.EMPTY;
    }

    /** Returns false for a stale revision. Writers sharing this service serialize checks with writes. */
    public boolean save(@Nullable UUID owner, long expectedRevision, @Nonnull List<String> order, @Nonnull List<Shortcut> shortcuts, @Nonnull Set<String> hidden) {
        synchronized (KEY) {
            if (read(owner).revision() != expectedRevision) return false;
            var next = new MenuPreferences(Math.incrementExact(expectedRevision), order, shortcuts, hidden);
            settings.write(owner, KEY, JSON.toJson(new Stored(owner, next)));
            return true;
        }
    }

    /** Forgets a menu, a player's falling back to the server's. */
    public void clear(@Nullable UUID owner) {
        synchronized (KEY) {
            settings.clear(owner, KEY);
        }
    }

    private record Stored(@Nullable UUID owner, @Nullable MenuPreferences preferences) {}
}
