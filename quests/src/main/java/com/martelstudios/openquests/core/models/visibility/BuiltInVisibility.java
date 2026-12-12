package com.martelstudios.openquests.core.models.visibility;

import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestVisibility;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One of the moments a quest is listed from, written by name. Each moment has a single instance,
 * so {@code ==} against {@link QuestVisibility#ALWAYS} and its siblings holds.
 */
public final class BuiltInVisibility extends QuestVisibility {

    /**
     * Reads and writes a moment by its name, {@code "WhenStarted"}.
     */
    public static final EnumCodec<Moment> MOMENT_CODEC = new EnumCodec<>(Moment.class);

    private final Moment moment;

    /**
     * Only for the constants of {@link QuestVisibility}; elsewhere use {@link #of(Moment)}.
     */
    public BuiltInVisibility(@Nonnull Moment moment) {
        this.moment = moment;
    }

    /**
     * @return the single instance for that moment.
     */
    @Nonnull
    public static QuestVisibility of(@Nonnull Moment moment) {
        // The instances live in QuestVisibility, so either class may be loaded first
        return switch (moment) {
            case ALWAYS -> QuestVisibility.ALWAYS;
            case WHEN_NEXT -> QuestVisibility.WHEN_NEXT;
            case WHEN_STARTED -> QuestVisibility.WHEN_STARTED;
            case WHEN_PROGRESSED -> QuestVisibility.WHEN_PROGRESSED;
            case WHEN_COMPLETED -> QuestVisibility.WHEN_COMPLETED;
            case WHEN_SUCCESSFUL -> QuestVisibility.WHEN_SUCCESSFUL;
            case NEVER -> QuestVisibility.NEVER;
        };
    }

    /**
     * @return the moment this visibility lists a quest from.
     */
    @Nonnull
    public Moment getMoment() {
        return moment;
    }

    @Override
    public boolean isReachedBy(@Nullable AbstractQuestProgression<?> quest) {
        if (moment == Moment.ALWAYS) return true;
        if (quest == null) return false;

        return switch (moment) {
            case ALWAYS, WHEN_NEXT, WHEN_STARTED -> true;
            case WHEN_PROGRESSED -> quest.hasProgressed();
            case WHEN_COMPLETED -> quest.isCompleted();
            case WHEN_SUCCESSFUL -> quest.isSuccessful();
            case NEVER -> false;
        };
    }

    @Override
    public boolean isReachedByOutcome(@Nullable QuestState outcome) {
        return switch (moment) {
            case ALWAYS, WHEN_NEXT, WHEN_STARTED -> true;
            case WHEN_PROGRESSED, WHEN_COMPLETED -> outcome != QuestState.IN_PROGRESS;
            case WHEN_SUCCESSFUL -> outcome == QuestState.SUCCESSFUL;
            case NEVER -> false;
        };
    }

    @Override
    public boolean isReachedByNext() {
        return moment == Moment.ALWAYS || moment == Moment.WHEN_NEXT;
    }

    @Override
    public String toString() {
        return moment.name();
    }

    /**
     * The moments a quest can be listed from.
     */
    public enum Moment {
        /**
         * Listed even before it is handed out, wherever a list can show that: a chapter shows the
         * quest locked, and a chapter itself shows from the start.
         */
        ALWAYS,

        /**
         * Listed once the player holds a quest that hands this one out. Only the journal's chapters and
         * links know that; anywhere else it is the same as {@link #WHEN_STARTED}.
         */
        WHEN_NEXT,

        /**
         * Listed from the moment it is handed out. The same as {@link #ALWAYS} for the quests a player
         * holds; it hides a quest from its chapter until then, and a chapter until one of its quests is.
         */
        WHEN_STARTED,

        /**
         * Listed once the player has got somewhere with it, which keeps a catalogue handed out on
         * connection from filling the panel with quests nobody has started.
         */
        WHEN_PROGRESSED,

        /**
         * Listed only once it is over, however it ended: the shape of an achievement, earned before it
         * is named.
         */
        WHEN_COMPLETED,

        /**
         * Listed only once it succeeded, so a quest failed or given up stays out of sight.
         */
        WHEN_SUCCESSFUL,

        /**
         * Never listed, whatever becomes of it.
         */
        NEVER
    }
}
