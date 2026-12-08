package com.martelstudios.openquests.extension.hud;

import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.extension.themes.Theme;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * What a renderer needs to draw into the panel: the builder, and the only thing it cannot work out
 * on its own, which line it is writing. Where that line sits is not its concern: a quest listing
 * others opens a container, and everything drawn inside lands there.
 */
public final class QuestHudContext {
    public static final String ROOT_CONTAINER = "#QuestList";

    private final UICommandBuilder builder;

    private String container = ROOT_CONTAINER;
    private int rowCount;

    /**
     * How soon what is being drawn goes stale on its own, as a timer runs down. Zero while nothing
     * drawn so far is timed.
     */
    private long refreshMillis;

    /**
     * Who is looking. A quest several players share can have ended for this one and still be
     * running for the others, so what it is worth is only ever asked on their behalf.
     */
    private final UUID viewer;

    private final Theme theme;

    /**
     * Draws with the Classic documents.
     */
    public QuestHudContext(@Nonnull UICommandBuilder builder, @Nonnull UUID viewer) {
        this(builder, viewer, QuestThemes.classicHudTheme());
    }

    /**
     * Draws with the documents of that theme.
     */
    public QuestHudContext(@Nonnull UICommandBuilder builder, @Nonnull UUID viewer, @Nonnull Theme theme) {
        this.builder = builder;
        this.viewer = viewer;
        this.theme = theme;
    }

    /**
     * @return the path of the themed document under that key of {@link HudDocuments}, for a
     * renderer appending a line of the tracker's own look.
     */
    @Nonnull
    public String document(@Nonnull String key) {
        return theme.document(key);
    }

    @Nonnull
    public UUID getViewer() {
        return viewer;
    }

    @Nonnull
    public UICommandBuilder getBuilder() {
        return builder;
    }

    /**
     * Appends a line to the container currently being filled.
     *
     * @return the selector of the new line, ending with a space so a child selector appends to it.
     */
    @Nonnull
    public String appendRow(@Nonnull String documentPath) {
        builder.append(container, documentPath);

        return container + "[" + rowCount++ + "] ";
    }

    /**
     * Draws into another container. Whatever the body appends lands there, so a quest listing
     * others decides where their lines go without telling them how to draw.
     */
    public void into(@Nonnull String containerSelector, @Nonnull Runnable body) {
        String previousContainer = container;
        int previousRowCount = rowCount;

        container = containerSelector;
        rowCount = 0;
        try {
            body.run();
        } finally {
            container = previousContainer;
            rowCount = previousRowCount;
        }
    }

    /**
     * @return whether rows now go under another quest, as the steps of a group do.
     */
    public boolean isNested() {
        return !ROOT_CONTAINER.equals(container);
    }

    public int getRowCount() {
        return rowCount;
    }

    /**
     * Asks for the panel to be drawn again within this delay, even if nothing else changes: a timer
     * running down is a change no event announces.
     */
    public void refreshWithin(long millis) {
        refreshMillis = refreshMillis == 0 ? millis : Math.min(refreshMillis, millis);
    }

    /**
     * @return the shortest delay any line asked for, or zero when nothing drawn is timed.
     */
    public long getRefreshMillis() {
        return refreshMillis;
    }
}
