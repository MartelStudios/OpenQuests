package com.martelstudios.opensettings;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingScope;
import com.martelstudios.opensettings.storage.SettingJson;
import com.martelstudios.opensettings.storage.SettingsStorage;
import com.martelstudios.opensettings.storage.SettingsStorageException;
import org.bson.BsonValue;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Setting values in their layers: what a player chose, over the server default, over the declared
 * default. Kept in memory over a storage and written through on every change, as settings change
 * rarely and a lost change would be noticed.
 */
public final class SettingValues {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final SettingsStorage storage;
    private final Map<String, Map<String, String>> server = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, String>> players = new ConcurrentHashMap<>();
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    public SettingValues(@Nonnull SettingsStorage storage) {
        this.storage = storage;
    }

    /**
     * @param player whose choice comes first, {@code null} to read the server layer alone.
     * @return the first layer holding a value that decodes and passes validation.
     */
    @Nonnull
    public <T> T read(@Nonnull Setting<T> setting, @Nullable UUID player) {
        if (player != null && setting.scope() == SettingScope.PLAYER) {
            T chosen = decode(setting, playerValues(player).get(setting.id()));
            if (chosen != null) return chosen;
        }
        return readServer(setting);
    }

    /**
     * @return the server default of {@code setting}, or its declared default.
     */
    @Nonnull
    public <T> T readServer(@Nonnull Setting<T> setting) {
        T stored = decode(setting, serverValues(setting.namespace()).get(setting.id()));
        return stored != null ? stored : setting.defaultValue();
    }

    /**
     * Stores {@code value} in the player's layer, or the server layer when {@code player} is {@code null}.
     *
     * @throws IllegalArgumentException for a value the setting refuses, or a player value of a server setting.
     */
    public <T> void write(@Nonnull Setting<T> setting, @Nullable UUID player, @Nonnull T value) {
        check(setting, value);
        if (player != null && setting.scope() == SettingScope.SERVER) throw new IllegalArgumentException(setting + " has no player values");

        String json = SettingJson.write(setting.codec().encode(value, ExtraInfo.THREAD_LOCAL.get()));
        update(setting, player, json);
    }

    /**
     * @throws IllegalArgumentException for a value the setting refuses.
     */
    public <T> void check(@Nonnull Setting<T> setting, @Nonnull T value) {
        if (!setting.accepts(value)) throw new IllegalArgumentException(value + " refused by " + setting);
    }

    /**
     * Removes the value from the player's layer, or the server layer when {@code player} is {@code null}.
     */
    public void clear(@Nonnull Setting<?> setting, @Nullable UUID player) {
        update(setting, player, null);
    }

    /**
     * @param player whose layer, {@code null} for the server layer.
     * @return whether that layer stores a value of {@code setting}, readable or not.
     */
    public boolean isSet(@Nonnull Setting<?> setting, @Nullable UUID player) {
        Map<String, String> layer = player == null ? serverValues(setting.namespace()) : playerValues(player);
        return layer.containsKey(setting.id());
    }

    /**
     * Reads a player's values ahead of their first read, off the world thread.
     */
    public void load(@Nonnull UUID player) {
        players.remove(player);
        playerValues(player);
    }

    /**
     * Forgets a player who left: their values are already stored.
     */
    public void unload(@Nonnull UUID player) {
        players.remove(player);
    }

    private void update(@Nonnull Setting<?> setting, @Nullable UUID player, @Nullable String json) {
        Map<String, String> values = player == null ? serverValues(setting.namespace()) : playerValues(player);
        synchronized (values) {
            // Stored first, so a failed write leaves the shown value matching the stored one
            if (player == null) storage.putServer(setting.namespace(), setting.id(), json);
            else storage.putPlayer(player, setting.id(), json);
            if (json == null) values.remove(setting.id());
            else values.put(setting.id(), json);
        }
    }

    @Nonnull
    private Map<String, String> serverValues(@Nonnull String namespace) {
        return server.computeIfAbsent(namespace, key -> loadOrEmpty(() -> storage.loadServer(key), "server values of " + key));
    }

    @Nonnull
    private Map<String, String> playerValues(@Nonnull UUID player) {
        return players.computeIfAbsent(player, key -> loadOrEmpty(() -> storage.loadPlayer(key), "values of player " + key));
    }

    /**
     * A layer that fails to load reads as empty, so every read falls to the layer below instead
     * of throwing into a world tick. A player's layer is tried again on their next connection.
     */
    @Nonnull
    private static Map<String, String> loadOrEmpty(@Nonnull Supplier<Map<String, String>> load, @Nonnull String what) {
        try {
            return new ConcurrentHashMap<>(load.get());
        } catch (SettingsStorageException e) {
            LOGGER.atSevere().withCause(e).log("Failed to load the %s, read as unset until reloaded", what);
            return new ConcurrentHashMap<>();
        }
    }

    @Nullable
    private <T> T decode(@Nonnull Setting<T> setting, @Nullable String json) {
        if (json == null) return null;

        try {
            BsonValue bson = SettingJson.read(json);
            T value = setting.codec().decode(bson, ExtraInfo.THREAD_LOCAL.get());
            if (value != null && setting.accepts(value)) return value;
        } catch (RuntimeException e) {
            // Falls through to the warning: a renamed enum constant must not break every read
        }
        if (warned.add(setting.id() + "=" + json)) LOGGER.atWarning().log("Ignoring stored %s for %s, which no longer reads", json, setting);
        return null;
    }
}
