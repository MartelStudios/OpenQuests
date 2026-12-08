package com.martelstudios.openquests.extension.rewards.grantquest;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.assignments.scope.ChainAssignmentScope;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.utils.EntityComponents;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Hands further quests on through an {@code OnDemand} assignment, named by id or written in place.
 * Its scope says who gets them: {@code Player} hands each player paid their own, {@code Chain}
 * hands them once as the quest ends, shared the way its chain is.
 */
public class GrantQuestReward extends QuestReward {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final String[] NO_QUESTS = new String[0];

    public static final BuilderCodec<GrantQuestReward> CODEC =
        BuilderCodec.builder(GrantQuestReward.class, GrantQuestReward::new, QuestReward.BASE_CODEC)
                    .append(new KeyedCodec<>("Assignment", OpenQuestAssignment.CONTAINED_CODEC), (reward, id) -> reward.assignmentId = id, reward -> reward.assignmentId)
                    .addValidator(Validators.nonNull())
                    .documentation("OnDemand assignment handing the quests out, by id or written inline.")
                    .add()
                    .documentation("Hands out further quests when this reward is granted.")
                    .build();

    protected String assignmentId;

    private GrantQuestReward() {}

    /**
     * A quest of their own for the player paid, carrying on the chain paying. Whatever the
     * assignment decides is what was owed: retrying would never hand out more.
     */
    @Override
    public boolean grant(@Nonnull OpenQuestsServices services, @Nonnull UUID sourceQuestId, @Nonnull EntityComponents playerComponents) {
        var uuidComponent = playerComponents.getComponent(UUIDComponent.getComponentType());
        if (uuidComponent == null) return false;

        OpenQuestAssignment assignment = toHandOut();
        if (assignment == null) return true;

        Occasion occasion = Occasion.of(Occasion.USE).concerning(uuidComponent.getUuid(), playerComponents);
        // Read back if need be: a reward collected by hand can come long after its quest left memory
        AbstractQuestProgression<?> source = services.getQuestProgressionService().loadQuest(sourceQuestId);
        if (source != null) occasion = occasion.continuing(source);

        services.getQuestAssignmentService().assignOnDemand(assignment, occasion);
        return true;
    }

    @Override
    public boolean isCollective() {
        OpenQuestAssignment assignment = OpenQuestAssignment.getAsset(assignmentId);
        return assignment != null && assignment.getScope() instanceof ChainAssignmentScope;
    }

    /**
     * Shared the way the chain paying is, from any of its steps.
     */
    @Override
    public void grantOnce(@Nonnull AbstractQuestProgression<?> quest) {
        OpenQuestAssignment assignment = toHandOut();
        if (assignment == null) return;

        quest.environment().services().getQuestAssignmentService().assignOnDemand(assignment, Occasion.of(Occasion.USE).continuing(quest));
    }

    /**
     * @return the id of the assignment handing the quests out, generated for one written inline.
     */
    public String getAssignmentId() {
        return assignmentId;
    }

    /**
     * @return the ids of the quests the assignment may hand on, in the order written.
     */
    @Nonnull
    public String[] getQuestAssetIds() {
        OpenQuestAssignment assignment = OpenQuestAssignment.getAsset(assignmentId);
        return assignment == null ? NO_QUESTS : assignment.getQuestAssetIds();
    }

    @Nullable
    private OpenQuestAssignment toHandOut() {
        OpenQuestAssignment assignment = OpenQuestAssignment.getAsset(assignmentId);
        if (assignment == null) LOGGER.atWarning().log("GrantQuest names assignment %s, which is not loaded: nothing handed out", assignmentId);
        return assignment;
    }
}
