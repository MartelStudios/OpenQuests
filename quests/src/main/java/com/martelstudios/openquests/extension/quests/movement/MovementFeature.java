package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.services.QuestProgressionService;

import javax.annotation.Nonnull;

public final class MovementFeature {
    public static final String WALK_TYPE_ID = "Walk";
    public static final String RUN_TYPE_ID = "Run";
    public static final String SPRINT_TYPE_ID = "Sprint";
    public static final String JUMP_TYPE_ID = "Jump";
    public static final String ROW_TYPE_ID = "Row";
    public static final String SAIL_TYPE_ID = "Sail";

    private MovementFeature() {}

    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        QuestProgressionService service = services.getQuestProgressionService();
        service.registerQuestType(WALK_TYPE_ID, OpenQuestsWalkAsset.class, OpenQuestsWalkAsset.CODEC, WalkQuestProgression.class, WalkQuestProgression.CODEC);
        service.registerQuestType(RUN_TYPE_ID, OpenQuestsRunAsset.class, OpenQuestsRunAsset.CODEC, RunQuestProgression.class, RunQuestProgression.CODEC);
        service.registerQuestType(SPRINT_TYPE_ID, OpenQuestsSprintAsset.class, OpenQuestsSprintAsset.CODEC, SprintQuestProgression.class, SprintQuestProgression.CODEC);
        service.registerQuestType(JUMP_TYPE_ID, OpenQuestsJumpAsset.class, OpenQuestsJumpAsset.CODEC, JumpQuestProgression.class, JumpQuestProgression.CODEC);
        service.registerQuestType(ROW_TYPE_ID, OpenQuestsRowAsset.class, OpenQuestsRowAsset.CODEC, RowQuestProgression.class, RowQuestProgression.CODEC);
        service.registerQuestType(SAIL_TYPE_ID, OpenQuestsSailAsset.class, OpenQuestsSailAsset.CODEC, SailQuestProgression.class, SailQuestProgression.CODEC);
    }
}
