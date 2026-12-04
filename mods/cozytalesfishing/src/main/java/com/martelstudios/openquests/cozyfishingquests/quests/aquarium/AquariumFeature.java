package com.martelstudios.openquests.cozyfishingquests.quests.aquarium;

import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import com.martelstudios.openquests.cozyfishingquests.cozy.CozyEventBridge;
import com.martelstudios.openquests.cozyfishingquests.fishing.AquariumStocking;
import com.martelstudios.openquests.cozyfishingquests.fishing.FishingListener;
import java.util.UUID;
import javax.annotation.Nonnull;

/** Wires the aquarium objective through the core's progression registration. */
public final class AquariumFeature implements FishingListener {

    private final QuestProgressionService progression;

    /** Gives this feature the service its quests progress through. */
    public AquariumFeature(@Nonnull QuestProgressionService progression) {
        this.progression = progression;
    }

    /** Registers the quest type during setup, before quest assets load, and hears every stocking. */
    public void register(@Nonnull CozyEventBridge bridge) {
        progression.registerQuestType("CozyFishingQuestsAquarium", CozyFishingQuestsAquariumQuestAsset.class,
            CozyFishingQuestsAquariumQuestAsset.CODEC, AquariumQuestProgression.class, AquariumQuestProgression.CODEC);
        bridge.subscribe(this);
    }

    /** Counts the item on every running aquarium quest its player holds. */
    @Override
    public void onAquariumStocked(@Nonnull AquariumStocking moment) {
        progression.progress(new QuestVisitor<AquariumQuestProgression>() {
            @Override
            public Class<AquariumQuestProgression> getQuestType() {
                return AquariumQuestProgression.class;
            }

            @Override
            public UUID getActorId() {
                return moment.player();
            }

            @Override
            public void progress(AquariumQuestProgression quest) {
                if (quest.getPlayers().contains(moment.player()) && !quest.isOver() && quest.accepts(moment)) {
                    quest.apply(new QuantityQuestProgression.Add(1));
                }
            }
        });
    }
}
