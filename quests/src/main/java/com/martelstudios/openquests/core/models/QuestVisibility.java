package com.martelstudios.openquests.core.models;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.lookup.CodecMapCodec;
import com.martelstudios.openquests.core.models.visibility.BuiltInVisibility;
import com.martelstudios.openquests.core.models.visibility.BuiltInVisibility.Moment;
import com.martelstudios.openquests.core.models.visibility.QuestVisibilityCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * When a quest, or a chapter of quests, is worth putting in front of the player. Says nothing about
 * whether a quest announces how it ended, which is {@code AnnounceOutcome}, nor about what it owes
 * them: a debt is listed in its own right, so a quest nobody ever sees still pays out.
 *
 * <p>Written as a name for the built-in moments ({@code "WhenStarted"}), or as an object with a
 * {@code Type} for the others, which mods register in {@link #TYPES}.
 */
public abstract class QuestVisibility {

    /**
     * The visibilities written as an object, by their {@code Type}.
     */
    public static final CodecMapCodec<QuestVisibility> TYPES = new CodecMapCodec<>("Type");

    /** See {@link Moment#ALWAYS}. */
    public static final QuestVisibility ALWAYS = new BuiltInVisibility(Moment.ALWAYS);

    /** See {@link Moment#WHEN_NEXT}. */
    public static final QuestVisibility WHEN_NEXT = new BuiltInVisibility(Moment.WHEN_NEXT);

    /** See {@link Moment#WHEN_STARTED}. */
    public static final QuestVisibility WHEN_STARTED = new BuiltInVisibility(Moment.WHEN_STARTED);

    /** See {@link Moment#WHEN_PROGRESSED}. */
    public static final QuestVisibility WHEN_PROGRESSED = new BuiltInVisibility(Moment.WHEN_PROGRESSED);

    /** See {@link Moment#WHEN_COMPLETED}. */
    public static final QuestVisibility WHEN_COMPLETED = new BuiltInVisibility(Moment.WHEN_COMPLETED);

    /** See {@link Moment#WHEN_SUCCESSFUL}. */
    public static final QuestVisibility WHEN_SUCCESSFUL = new BuiltInVisibility(Moment.WHEN_SUCCESSFUL);

    /** See {@link Moment#NEVER}. */
    public static final QuestVisibility NEVER = new BuiltInVisibility(Moment.NEVER);

    /**
     * Reads a built-in by its name or any registered type as an object.
     */
    public static final Codec<QuestVisibility> CODEC = new QuestVisibilityCodec(TYPES);

    protected QuestVisibility() {}

    /**
     * @param quest the player's run of the quest, or {@code null} for one they were never handed.
     * @return whether that run, or the lack of one, is enough to list what this visibility guards.
     * A chapter asks it of each of its quests and shows once one answers yes.
     */
    public abstract boolean isReachedBy(@Nullable AbstractQuestProgression<?> quest);

    /**
     * @param outcome how the run stands, or {@code null} for one that ended with nobody able to say how.
     * @return whether that is enough to list it, for a step only its group can still speak for.
     */
    public abstract boolean isReachedByOutcome(@Nullable QuestState outcome);

    /**
     * @return whether a quest never handed out is listed once a quest the player holds hands it out.
     */
    public boolean isReachedByNext() {
        return isReachedBy(null);
    }

    /**
     * @return this visibility as it applies to that asset, filling in what it borrows from it.
     */
    @Nonnull
    public QuestVisibility forAsset(@Nonnull OpenQuestAsset asset) {
        return this;
    }

    /**
     * Asked once the assets are in, so a visibility that cannot work stops the server at boot.
     *
     * @return why it cannot work on that asset, {@code null} if it can.
     */
    @Nullable
    public String validate(@Nonnull OpenQuestAsset asset) {
        return null;
    }
}
