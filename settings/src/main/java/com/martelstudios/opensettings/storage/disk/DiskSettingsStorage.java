package com.martelstudios.opensettings.storage.disk;

import com.martelstudios.opensettings.storage.SettingJson;
import com.martelstudios.opensettings.storage.SettingsStorage;
import com.martelstudios.opensettings.storage.SettingsStorageException;
import org.bson.BsonDocument;
import org.bson.json.JsonWriterSettings;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Keeps values in JSON files: {@code server/<namespace>.json} and {@code players/<uuid>.json},
 * each an object of values by setting id, readable and editable by hand.
 */
public final class DiskSettingsStorage implements SettingsStorage {

    private static final JsonWriterSettings PRETTY = JsonWriterSettings.builder().indent(true).build();

    private final Path serverDirectory;
    private final Path playerDirectory;

    public DiskSettingsStorage(@Nonnull Path dataDirectory) {
        this.serverDirectory = dataDirectory.resolve("server");
        this.playerDirectory = dataDirectory.resolve("players");
    }

    @Nonnull
    @Override
    public Map<String, String> loadServer(@Nonnull String namespace) {
        return load(serverDirectory.resolve(namespace + ".json"));
    }

    @Nonnull
    @Override
    public Map<String, String> loadPlayer(@Nonnull UUID player) {
        return load(playerDirectory.resolve(player + ".json"));
    }

    @Override
    public void putServer(@Nonnull String namespace, @Nonnull String settingId, @Nullable String json) {
        put(serverDirectory.resolve(namespace + ".json"), settingId, json);
    }

    @Override
    public void putPlayer(@Nonnull UUID player, @Nonnull String settingId, @Nullable String json) {
        put(playerDirectory.resolve(player + ".json"), settingId, json);
    }

    @Override
    public void close() {}

    @Nonnull
    private static Map<String, String> load(@Nonnull Path file) {
        if (!Files.exists(file)) return new HashMap<>();

        try {
            Map<String, String> values = new HashMap<>();
            BsonDocument.parse(Files.readString(file)).forEach((id, value) -> values.put(id, SettingJson.write(value)));
            return values;
        } catch (IOException | RuntimeException e) {
            throw new SettingsStorageException("Failed to read " + file, e);
        }
    }

    // One server owns the folder, so reading the file back before rewriting it loses nothing
    private synchronized void put(@Nonnull Path file, @Nonnull String settingId, @Nullable String json) {
        Map<String, String> values = load(file);
        if (json == null) values.remove(settingId);
        else values.put(settingId, json);
        save(file, values);
    }

    private static void save(@Nonnull Path file, @Nonnull Map<String, String> values) {
        BsonDocument document = new BsonDocument();
        new TreeMap<>(values).forEach((id, json) -> document.put(id, SettingJson.read(json)));

        try {
            Files.createDirectories(file.getParent());
            // Written aside then moved, so a crash mid-write leaves the previous file whole
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temporary, document.toJson(PRETTY));
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new SettingsStorageException("Failed to write " + file, e);
        }
    }
}
