package com.martelstudios.openquests.extension.settings;

import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.models.HudSettings;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Setting;
import org.bson.BsonDocument;
import org.bson.BsonValue;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Moves what OpenQuests 5 kept itself into OpenSettings: {@code hud.json}, {@code themes.json} and
 * each player's HUD choice. Never overwrites a value OpenSettings already holds, so a run cut short
 * and run again changes nothing that was set since.
 */
public final class QuestSettingsMigration {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private QuestSettingsMigration() {}

    /**
     * Copies the server files found in {@code dataDirectory}, then renames each to {@code .migrated}.
     */
    public static void migrateServer(@Nonnull Path dataDirectory, @Nonnull OpenSettings settings) {
        Path hud = dataDirectory.resolve("hud.json");
        if (Files.exists(hud)) {
            HudSettings defaults = readHud(hud);
            if (defaults != null) copy(null, defaults, settings);
            retire(hud);
        }

        Path themes = dataDirectory.resolve("themes.json");
        if (Files.exists(themes)) {
            BsonDocument choice = readDocument(themes);
            if (choice != null) {
                copyText(choice.get("Journal"), QuestSettings.JOURNAL_THEME, settings);
                copyText(choice.get("Hud"), QuestSettings.HUD_THEME, settings);
            }
            retire(themes);
        }
    }

    /**
     * Copies the HUD choice an OpenQuests 5 record held into the player's layer.
     *
     * @return whether the record held anything, which the caller then clears.
     */
    public static boolean migratePlayer(@Nonnull UUID player, @Nonnull HudSettings chosen, @Nonnull OpenSettings settings) {
        if (chosen.isEmpty()) return false;

        copy(player, chosen, settings);
        return true;
    }

    private static void copy(@Nullable UUID player, @Nonnull HudSettings from, @Nonnull OpenSettings settings) {
        copyField(player, QuestSettings.HUD_VISIBLE, from.getVisible(), settings);
        copyField(player, QuestSettings.HUD_SIDE, from.getSide(), settings);
        copyField(player, QuestSettings.HUD_OFFSET, from.getOffset(), settings);
        copyField(player, QuestSettings.HUD_TOP, from.getTop(), settings);
    }

    private static <T> void copyField(@Nullable UUID player, @Nonnull Setting<T> setting, @Nullable T value, @Nonnull OpenSettings settings) {
        if (value != null && !settings.isSet(player, setting)) settings.write(player, setting, value);
    }

    private static void copyText(@Nullable BsonValue value, @Nonnull Setting<String> setting, @Nonnull OpenSettings settings) {
        if (value != null && value.isString()) copyField(null, setting, value.asString().getValue(), settings);
    }

    @Nullable
    private static HudSettings readHud(@Nonnull Path file) {
        try {
            return RawJsonReader.readSync(file, HudSettings.CODEC, LOGGER);
        } catch (IOException | RuntimeException e) {
            LOGGER.atWarning().withCause(e).log("Failed to read %s, its HUD defaults are not carried over", file);
            return null;
        }
    }

    @Nullable
    private static BsonDocument readDocument(@Nonnull Path file) {
        try {
            return BsonDocument.parse(Files.readString(file));
        } catch (IOException | RuntimeException e) {
            LOGGER.atWarning().withCause(e).log("Failed to read %s, its themes are not carried over", file);
            return null;
        }
    }

    /**
     * Kept beside rather than deleted, so a server owner going back to OpenQuests 5 finds it.
     */
    private static void retire(@Nonnull Path file) {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".migrated"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.atWarning().withCause(e).log("Failed to rename %s after carrying it over", file);
        }
    }
}
