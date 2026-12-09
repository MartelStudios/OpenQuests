package com.martelstudios.openquests.extension.constraints.repeat;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.extension.journal.QuestPageService;

import javax.annotation.Nonnull;

/**
 * How often a player may be handed a quest from the same asset: at most once a period, or a
 * number of times in all. Both read the counts the core keeps per player and asset.
 */
public final class RepeatConstraintsFeature {
    public static final String COOLDOWN_TYPE_ID = "Cooldown";
    public static final String MAX_QUESTS_TYPE_ID = "MaxQuests";

    private RepeatConstraintsFeature() {}

    /**
     * Registers both constraints under their type ids, and how the journal describes them.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        QuestConstraint.CODEC.register(COOLDOWN_TYPE_ID, OpenQuestsCooldownConstraint.class, OpenQuestsCooldownConstraint.CODEC);
        QuestConstraint.CODEC.register(MAX_QUESTS_TYPE_ID, OpenQuestsMaxQuestsConstraint.class, OpenQuestsMaxQuestsConstraint.CODEC);

        QuestPageService.register(new CooldownRenderer(services.getQuestPlayerStateService()));
        QuestPageService.register(new MaxQuestsRenderer(services.getQuestPlayerStateService()));
    }
}
