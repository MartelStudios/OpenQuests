package com.martelstudios.opensettings;

import com.martelstudios.opensettings.storage.SettingsStorage;
import com.martelstudios.opensettings.storage.SettingsStorageException;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A storage kept in maps, so value tests run without a disk or a database. {@link #broken} makes
 * every call fail, as a corrupt file or a lost database would.
 */
public final class MemoryStorage implements SettingsStorage {

    public final Map<String, Map<String, String>> server = new HashMap<>();
    public final Map<UUID, Map<String, String>> players = new HashMap<>();
    public boolean broken;

    @Nonnull
    @Override
    public Map<String, String> loadServer(@Nonnull String namespace) {
        fail();
        return new HashMap<>(server.getOrDefault(namespace, Map.of()));
    }

    @Nonnull
    @Override
    public Map<String, String> loadPlayer(@Nonnull UUID player) {
        fail();
        return new HashMap<>(players.getOrDefault(player, Map.of()));
    }

    @Override
    public void putServer(@Nonnull String namespace, @Nonnull String settingId, @Nullable String json) {
        fail();
        put(server.computeIfAbsent(namespace, key -> new HashMap<>()), settingId, json);
    }

    @Override
    public void putPlayer(@Nonnull UUID player, @Nonnull String settingId, @Nullable String json) {
        fail();
        put(players.computeIfAbsent(player, key -> new HashMap<>()), settingId, json);
    }

    @Override
    public void close() {}

    private void fail() {
        if (broken) throw new SettingsStorageException("broken");
    }

    private static void put(@Nonnull Map<String, String> values, @Nonnull String settingId, @Nullable String json) {
        if (json == null) values.remove(settingId);
        else values.put(settingId, json);
    }
}
