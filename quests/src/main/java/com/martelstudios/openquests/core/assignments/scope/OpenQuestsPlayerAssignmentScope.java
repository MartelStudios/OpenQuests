package com.martelstudios.openquests.core.assignments.scope;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.assignments.AssignmentTargets;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * A quest of their own for the player the occasion concerns, theirs to keep wherever they go. An
 * occasion concerning nobody in particular, a schedule, concerns every player online; one following
 * a quest, the players of that quest only.
 */
public class OpenQuestsPlayerAssignmentScope extends AssignmentScope {

    public static final String TYPE = "Player";

    public static final BuilderCodec<OpenQuestsPlayerAssignmentScope> CODEC = BuilderCodec.builder(OpenQuestsPlayerAssignmentScope.class, OpenQuestsPlayerAssignmentScope::new, AssignmentScope.BASE_CODEC)
                                                                                .documentation("Gives the player concerned their own quest instance.")
                                                                                .build();

    @Override
    public void reach(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion, @Nonnull AssignmentTargets targets) {
        if (occasion.getPlayerId() != null && occasion.getPlayer() != null) {
            targets.player(occasion.getPlayerId(), occasion.getPlayer());
        } else if (occasion.getParent() != null) {
            targets.players(List.copyOf(occasion.getParent().getPlayers()));
        } else {
            targets.onlinePlayers();
        }
    }

    @Override
    public boolean continuesChains() {
        return true;
    }
}
