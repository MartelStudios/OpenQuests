package com.martelstudios.openquests.core.assignments.scope;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.assignments.AssignmentTargets;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;

import javax.annotation.Nonnull;

/**
 * One follow-up shared the way the chain it continues is: by the same world, group, server or
 * team. A chain nothing shares any more, its world closed, gives each of its players their own.
 */
public class OpenQuestsChainAssignmentScope extends AssignmentScope {

    public static final String TYPE = "Chain";

    public static final BuilderCodec<OpenQuestsChainAssignmentScope> CODEC = BuilderCodec.builder(OpenQuestsChainAssignmentScope.class, OpenQuestsChainAssignmentScope::new, AssignmentScope.BASE_CODEC)
                                                                               .documentation("Shares the follow-up the way the chain it continues is shared.")
                                                                               .build();

    @Override
    public void reach(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion, @Nonnull AssignmentTargets targets) {
        targets.chain();
    }

    @Override
    public boolean continuesChains() {
        return true;
    }

    @Override
    public boolean sharesChain() {
        return true;
    }
}
