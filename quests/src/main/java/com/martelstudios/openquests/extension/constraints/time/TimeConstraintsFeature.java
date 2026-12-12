package com.martelstudios.openquests.extension.constraints.time;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.extension.journal.QuestPageService;

import javax.annotation.Nonnull;

/**
 * Quests that end in time: a limit counted from their start, or a fixed moment. The core watches
 * the deadlines; these only say when.
 */
public final class TimeConstraintsFeature {
    public static final String TIME_LIMIT_TYPE_ID = "TimeLimit";
    public static final String DEADLINE_TYPE_ID = "Deadline";
    public static final String WITHIN_TYPE_ID = "Within";
    public static final String PERIOD_TYPE_ID = "Period";

    private TimeConstraintsFeature() {}

    /**
     * Registers the time constraints under their type ids, and how the journal describes them.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        QuestConstraint.CODEC.register(TIME_LIMIT_TYPE_ID, OpenQuestsTimeLimitConstraint.class, OpenQuestsTimeLimitConstraint.CODEC);
        QuestConstraint.CODEC.register(DEADLINE_TYPE_ID, OpenQuestsDeadlineConstraint.class, OpenQuestsDeadlineConstraint.CODEC);
        QuestConstraint.CODEC.register(WITHIN_TYPE_ID, OpenQuestsWithinConstraint.class, OpenQuestsWithinConstraint.CODEC);
        QuestConstraint.CODEC.register(PERIOD_TYPE_ID, OpenQuestsPeriodConstraint.class, OpenQuestsPeriodConstraint.CODEC);

        QuestPageService.register(new TimeLimitRenderer());
        QuestPageService.register(new DeadlineRenderer());
        QuestPageService.register(new WithinRenderer());
        QuestPageService.register(new PeriodRenderer());
    }
}
