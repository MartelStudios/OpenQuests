package com.martelstudios.openquests.extension.quests.openpage;

import com.martelstudios.opennavigation.routers.RouterId;
import com.martelstudios.opennavigation.routes.Route;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.visitors.QuestVisitor;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Completes the player's quests whose patterns match the place they just landed on.
 */
public class OpenPageQuestVisitor implements QuestVisitor<OpenPageQuestProgression> {

    private final UUID playerId;
    private final RouterId router;
    private final Route route;

    public OpenPageQuestVisitor(@Nonnull UUID playerId, @Nonnull RouterId router, @Nonnull Route route) {
        this.playerId = playerId;
        this.router = router;
        this.route = route;
    }

    @Override
    public void progress(OpenPageQuestProgression quest) {
        if (!quest.getPlayers().contains(playerId)) return;
        if (quest.isOver()) return;
        if (!quest.getAsset().matches(router, route)) return;

        quest.apply(new AbstractQuestProgression.SetState(QuestState.SUCCESSFUL));
    }

    @Override
    public Class<OpenPageQuestProgression> getQuestType() {
        return OpenPageQuestProgression.class;
    }

    @Nonnull
    @Override
    public UUID getActorId() {
        return playerId;
    }
}
