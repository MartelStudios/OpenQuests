package com.martelstudios.openquests.cozyfishingquests.quests.fishcatch;

import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import com.martelstudios.openquests.cozyfishingquests.cozy.CozyEventBridge;
import com.martelstudios.openquests.cozyfishingquests.fishing.Catch;
import com.martelstudios.openquests.cozyfishingquests.fishing.FishingListener;
import java.util.UUID;
import javax.annotation.Nonnull;

/** Wires the catch objective through the core's progression registration. */
public final class CatchFeature implements FishingListener {

    private final QuestProgressionService progression;

    /** Gives this feature the service its quests progress through. */
    public CatchFeature(@Nonnull QuestProgressionService progression) {
        this.progression = progression;
    }

    /** Registers the quest type during setup, before quest assets load, and hears every catch. */
    public void register(@Nonnull CozyEventBridge bridge) {
        progression.registerQuestType("CozyFishingQuestsCatch", CozyFishingQuestsCatchQuestAsset.class,
            CozyFishingQuestsCatchQuestAsset.CODEC, CatchQuestProgression.class, CatchQuestProgression.CODEC);
        bridge.subscribe(this);
    }

    /** Counts the catch on every running catch quest its player holds. */
    @Override
    public void onCatch(@Nonnull Catch moment) {
        progression.progress(new QuestVisitor<CatchQuestProgression>() {
            @Override
            public Class<CatchQuestProgression> getQuestType() {
                return CatchQuestProgression.class;
            }

            @Override
            public UUID getActorId() {
                return moment.player();
            }

            @Override
            public void progress(CatchQuestProgression quest) {
                if (quest.getPlayers().contains(moment.player()) && !quest.isOver() && quest.accepts(moment)) {
                    quest.apply(new QuantityQuestProgression.Add(1));
                }
            }
        });
    }
}
