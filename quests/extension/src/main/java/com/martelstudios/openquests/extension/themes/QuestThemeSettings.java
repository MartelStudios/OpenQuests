package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.util.BsonUtil;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The themes the server draws its journal and HUD with, kept in {@code themes.json} in the
 * plugin's data directory so a choice made by command survives a restart.
 */
public final class QuestThemeSettings {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final String FILE_NAME = "themes.json";

    private static final class Choice {
        private String journal = ThemeCatalog.DEFAULT;
        private String hud = ThemeCatalog.DEFAULT;
    }

    private static final BuilderCodec<Choice> CODEC = BuilderCodec.builder(Choice.class, Choice::new)
                                                                  .append(new KeyedCodec<>("Journal", Codec.STRING), (choice, id) -> choice.journal = id, choice -> choice.journal)
                                                                  .documentation("Journal theme the server draws, initially Classic.")
                                                                  .add()
                                                                  .append(new KeyedCodec<>("Hud", Codec.STRING), (choice, id) -> choice.hud = id, choice -> choice.hud)
                                                                  .documentation("HUD theme the server draws, initially Classic.")
                                                                  .add()
                                                                  .documentation("Selects the journal and HUD themes of the server.")
                                                                  .build();

    private volatile Path file;

    private volatile Choice choice = new Choice();

    /**
     * Reads the choice, writing the defaults out the first time so a server owner sees the file's shape.
     */
    public void load(@Nonnull Path dataDirectory) {
        file = dataDirectory.resolve(FILE_NAME);

        if (!Files.exists(file)) {
            write();
            return;
        }

        try {
            Choice read = RawJsonReader.readSync(file, CODEC, LOGGER);
            if (read != null) choice = read;
        } catch (IOException | RuntimeException e) {
            LOGGER.atWarning().withCause(e).log("Failed to read %s, the journal and HUD keep the Classic theme", file);
        }
    }

    /**
     * @return the id of the journal theme the server chose, drawable or not.
     */
    @Nonnull
    public String getJournal() {
        return choice.journal == null ? ThemeCatalog.DEFAULT : choice.journal;
    }

    /**
     * @return the id of the HUD theme the server chose, drawable or not.
     */
    @Nonnull
    public String getHud() {
        return choice.hud == null ? ThemeCatalog.DEFAULT : choice.hud;
    }

    /**
     * Saves the journal theme, drawn from the next time a journal opens.
     */
    public synchronized void setJournal(@Nonnull String id) {
        choice.journal = id;
        write();
    }

    /**
     * Saves the HUD theme.
     */
    public synchronized void setHud(@Nonnull String id) {
        choice.hud = id;
        write();
    }

    /**
     * Waits for the write so a choice is on disk before the command answers; a failure is logged
     * and leaves the choice in effect until the server stops.
     */
    private void write() {
        try {
            BsonUtil.writeDocument(file, CODEC.encode(choice, new ExtraInfo()).asDocument()).join();
        } catch (RuntimeException e) {
            LOGGER.atWarning().withCause(e).log("Failed to write %s", file);
        }
    }
}
