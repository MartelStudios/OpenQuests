package com.martelstudios.openquests.core.config;

import com.martelstudios.openquests.core.persistence.QuestStorageException;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The config written while the core was a plugin of its own, before OpenQuests 6 merged it in.
 */
public final class LegacyConfig {

    private static final String OLD_DIRECTORY = "MartelStudios_OpenQuestsCore";
    private static final String FILE = "config.json";

    private LegacyConfig() {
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
}
