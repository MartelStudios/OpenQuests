package com.martelstudios.openquests.extension.assign;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.assignments.AssignmentResult;
import com.martelstudios.openquests.core.assignments.Line;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.utils.EntityComponents;
import org.bson.BsonDocument;
import org.bson.BsonString;
import org.bson.BsonValue;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * An interaction items call to hand the player quests through an {@code OnDemand} assignment. A
 * use that hands nothing out fails, so its {@code Next}, where the item is consumed, does not run;
 * a missed chance still succeeds.
 */
public class OpenQuestsAssignInteraction extends SimpleInstantInteraction {

    public static final String TYPE = "OpenQuestsAssign";

    /** Item metadata key holding the id of the quest a {@code Line: Continue} assignment follows. */
    public static final String PARENT_QUEST_KEY = "OpenQuestsParentQuest";

    static final String NOTHING_KEY = "openquests.assign.nothing";

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public static final BuilderCodec<OpenQuestsAssignInteraction> CODEC = BuilderCodec.builder(OpenQuestsAssignInteraction.class, OpenQuestsAssignInteraction::new, SimpleInstantInteraction.CODEC)
                                                                                      .append(new KeyedCodec<>("Assignment", OpenQuestAssignment.CONTAINED_CODEC), (interaction, assignment) -> interaction.assignment = assignment, interaction -> interaction.assignment)
                                                                                      .addValidator(Validators.nonNull())
                                                                                      .documentation("OnDemand assignment handing the quests out, by id or written inline.")
                                                                                      .add()
                                                                                      .documentation("Hands the player quests through an assignment when they use this item; nothing to hand out fails, so its Next (a ModifyInventory consuming the item) does not run.")
                                                                                      .build();

    @Nullable
    private String assignment;

    @Override
    protected void firstRun(@Nonnull InteractionType type, @Nonnull InteractionContext context, @Nonnull CooldownHandler cooldownHandler) {
        PlayerRef player = context.getCommandBuffer().getComponent(context.getEntity(), PlayerRef.getComponentType());
        AssignmentResult result = player == null ? AssignmentResult.NOTHING_ELIGIBLE : assign(player, context.getHeldItem());
        context.getState().state = stateOf(result);
        if (player != null && result == AssignmentResult.NOTHING_ELIGIBLE) player.sendMessage(Message.translation(NOTHING_KEY));
    }

    @Nonnull
    private AssignmentResult assign(@Nonnull PlayerRef player, @Nullable ItemStack item) {
        OpenQuestAssignment asset = OpenQuestAssignment.getAsset(assignment);
        EntityComponents components = EntityComponents.of(player);
        if (asset == null || components == null) {
            LOGGER.atWarning().log("Interaction '%s': assignment '%s' is not loaded or %s is between worlds, nothing handed out", getId(), assignment, player.getUsername());
            return AssignmentResult.NOTHING_ELIGIBLE;
        }

        OpenQuestsServices services = OpenQuestsServices.installed();
        Occasion occasion = Occasion.of(Occasion.USE).concerning(player.getUuid(), components);
        if (asset.getLine() == Line.CONTINUE) {
            UUID parentId = parentOf(item == null ? null : item.getMetadata());
            AbstractQuestProgression<?> parent = parentId == null ? null : services.getQuestProgressionService().loadQuest(parentId);
            if (parent == null) {
                LOGGER.atWarning().log("Interaction '%s': the item names no known quest to continue (%s), nothing handed out", getId(), parentId);
                return AssignmentResult.NOTHING_ELIGIBLE;
            }
            occasion = occasion.continuing(parent);
        }
        return services.getQuestAssignmentService().assignOnDemand(asset, occasion);
    }

    /**
     * Only a use with nothing eligible keeps the item: a missed chance was a real try.
     */
    @Nonnull
    static InteractionState stateOf(@Nonnull AssignmentResult result) {
        return result == AssignmentResult.NOTHING_ELIGIBLE ? InteractionState.Failed : InteractionState.Finished;
    }

    /**
     * @return the quest id under {@link #PARENT_QUEST_KEY}, {@code null} when missing or malformed.
     */
    @Nullable
    static UUID parentOf(@Nullable BsonDocument metadata) {
        BsonValue value = metadata == null ? null : metadata.get(PARENT_QUEST_KEY);
        if (!(value instanceof BsonString text)) return null;
        try {
            return UUID.fromString(text.getValue());
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    /**
     * @return the id of the assignment, generated for one written inline.
     */
    @Nullable
    public String getAssignment() {
        return assignment;
    }
}
