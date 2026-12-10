package com.martelstudios.openquests.extension.map;

import com.hypixel.hytale.protocol.packets.worldmap.ContextMenuItem;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.extension.journal.PlainTexts;
import com.martelstudios.openquests.extension.journal.commands.JournalCommand;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The right-click entry of a quest's map marker, opening the quest in the journal.
 */
public final class QuestMapMenu {

    private QuestMapMenu() {}

    /**
     * Named after the quest alone: the client translates no entry, and clips a long one.
     *
     * @param language the player's, {@code null} for the server's.
     */
    @Nonnull
    public static ContextMenuItem entry(@Nonnull AbstractQuestProgression<?> quest, @Nullable String language) {
        return new ContextMenuItem(PlainTexts.of(quest.getTitle(), language), JournalCommand.NAME + " --quest=" + quest.getId());
    }
}
