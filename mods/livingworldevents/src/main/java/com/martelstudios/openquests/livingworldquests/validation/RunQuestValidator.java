package com.martelstudios.openquests.livingworldquests.validation;

import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.extension.quests.composite.OpenQuestsCompositeAsset;
import com.martelstudios.openquests.extension.rewards.grantquest.OpenQuestsGrantQuestReward;
import com.martelstudios.openquests.livingworldquests.assignments.LivingWorldQuestsRunStartedSource;
import com.martelstudios.openquests.livingworldquests.constraints.RunQuestGate;
import com.martelstudios.openquests.livingworldquests.quests.rewardspaid.LivingWorldQuestsRewardsPaidQuestAsset;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** Warns at boot about run-bound quests that could never be completed as written. */
public final class RunQuestValidator {

    private final HytaleLogger logger;

    /** Uses the bridge logger so authors can locate its boot warnings. */
    public RunQuestValidator(HytaleLogger logger) {
        this.logger = logger;
    }

    /** Waits for assignments and their quest assets to finish loading. */
    public void validate() {
        Set<String> reachable = reachableAssets();
        for (var asset : OpenQuestAsset.getAssetMap().getAssetMap().values()) {
            if (RunQuestGate.constrained(asset) && !reachable.contains(asset.getId())) {
                logger.atWarning().log("Quest asset '%s' has DuringRun with no LivingWorldQuestsRunStarted assignment path.",
                    asset.getId());
            }
            if (RunQuestGate.constrained(asset)) warnRunlessObjectives(asset);
        }
    }

    // A reward share carries no run, so the gate refuses it under DuringRun and it would never count.
    private void warnRunlessObjectives(OpenQuestAsset root) {
        for (String id : descendants(root.getId(), RunQuestValidator::childrenOf)) {
            if (OpenQuestAsset.getAsset(id) instanceof LivingWorldQuestsRewardsPaidQuestAsset) {
                logger.atWarning().log("Quest asset '%s' has DuringRun, so its reward objective '%s' can never count.",
                    root.getId(), id);
            }
        }
    }

    /** Walks a quest tree once per id, so a cycle between composites cannot loop. */
    static Set<String> descendants(String rootId, Function<String, List<String>> children) {
        var visited = new LinkedHashSet<String>();
        var pending = new ArrayDeque<String>(List.of(rootId));
        while (!pending.isEmpty()) {
            String id = pending.removeFirst();
            if (visited.add(id)) pending.addAll(children.apply(id));
        }
        return visited;
    }

    private static List<String> childrenOf(String id) {
        return OpenQuestAsset.getAsset(id) instanceof OpenQuestsCompositeAsset composite ? List.of(composite.getAssetIds()) : List.of();
    }

    private Set<String> reachableAssets() {
        var pending = new ArrayDeque<String>();
        for (var assignment : OpenQuestAssignment.getAssetMap().getAssetMap().values()) {
            if (assignment.getSource() instanceof LivingWorldQuestsRunStartedSource) {
                Collections.addAll(pending, assignment.getQuestAssetIds());
            }
        }

        var visited = new HashSet<String>();
        while (!pending.isEmpty()) {
            String id = pending.removeFirst();
            if (!visited.add(id)) continue;

            var asset = OpenQuestAsset.getAsset(id);
            if (asset instanceof OpenQuestsCompositeAsset composite) {
                Collections.addAll(pending, composite.getAssetIds());
            }
            if (asset == null) continue;

            for (QuestState state : QuestState.values()) {
                for (var reward : asset.getRewards(state)) {
                    if (reward instanceof OpenQuestsGrantQuestReward grant) Collections.addAll(pending, grant.getQuestAssetIds());
                }
            }
        }
        return visited;
    }
}
