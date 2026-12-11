package com.martelstudios.openquests.extension.rewards.grantquest;

import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.rewards.QuestReward;

import javax.annotation.Nonnull;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The quests a quest leads to, read from what its outcomes pay. A grant held inside another reward
 * (a random one, a choice) is not read.
 */
public final class GrantedQuests {

    private static final QuestState[] OUTCOMES = {QuestState.SUCCESSFUL, QuestState.FAILED, QuestState.ABANDONED};

    private GrantedQuests() {}

    /**
     * @return the outcomes handing each quest out, by asset id.
     */
    @Nonnull
    public static Map<String, Set<QuestState>> of(@Nonnull OpenQuestAsset asset) {
        Map<String, Set<QuestState>> granted = new LinkedHashMap<>();

        for (QuestState outcome : OUTCOMES) {
            for (QuestReward reward : asset.getRewards(outcome)) {
                if (!(reward instanceof OpenQuestsGrantQuestReward grant)) continue;

                for (String to : grant.getQuestAssetIds()) {
                    granted.computeIfAbsent(to, key -> EnumSet.noneOf(QuestState.class)).add(outcome);
                }
            }
        }
        return granted;
    }
}
