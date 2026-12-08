package com.martelstudios.openquests.core.config;

import com.martelstudios.openquests.core.persistence.QuestStorageException;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * What is left of the core as a plugin of its own, before OpenQuests 6 merged it in.
 */
public final class LegacyCore {

    private static final String OLD_DIRECTORY = "MartelStudios_OpenQuestsCore";
    private static final String FILE = "config.json";

    private LegacyCore() {
    }

    /**
     * Copies the old plugin's {@code config.json} into the data directory unless one is there already.
     * Failing loudly, since a server set up for a database would otherwise start on files.
     */
    public static void carryOver(@Nonnull Path dataDirectory) {
        Path old = dataDirectory.resolveSibling(OLD_DIRECTORY).resolve(FILE);
        Path current = dataDirectory.resolve(FILE);
        if (!Files.exists(old) || Files.exists(current)) return;
        try {
            Files.createDirectories(dataDirectory);
            Files.copy(old, current);
        } catch (IOException e) {
            throw new QuestStorageException("Failed to copy the quest config from " + old + " to " + current, e);
        }
    }

    /**
     * Refuses to run beside the old core plugin, still loaded when its jar was left in the mods
     * directory: two quest storages would write the same files.
     */
    public static void refuseBeside(@Nullable Object oldPlugin) {
        if (oldPlugin != null) {
            throw new IllegalStateException("OpenQuests 6 includes OpenQuestsCore: remove the OpenQuestsCore jar from the mods directory");
        }
    }
}
