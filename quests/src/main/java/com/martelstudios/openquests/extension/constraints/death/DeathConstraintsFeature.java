package com.martelstudios.openquests.extension.constraints.death;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.extension.journal.QuestPageService;

import javax.annotation.Nonnull;

/**
 * Quests a death ends.
 */
public final class DeathConstraintsFeature {
    public static final String FAIL_ON_DEATH_TYPE_ID = "FailOnDeath";

    private DeathConstraintsFeature() {}

    /**
     * Registers the constraint under its type id, how the journal describes it, and the system
     * hearing the deaths.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        QuestConstraint.CODEC.register(FAIL_ON_DEATH_TYPE_ID, OpenQuestsFailOnDeathConstraint.class, OpenQuestsFailOnDeathConstraint.CODEC);
        QuestPageService.register(new FailOnDeathRenderer());

        plugin.getEntityStoreRegistry().registerSystem(new FailOnDeathSystem(services.getQuestProgressionService()));
    }
}
