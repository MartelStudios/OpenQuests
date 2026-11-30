package com.martelstudios.openquests.livingworldquests.quests.runstep;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;
import com.martelstudios.openquests.livingworldquests.spec.StepSpec;

/** Counts matching moments to reach a milestone during a run. */
public class RunStepQuestProgression extends LweQuestProgression<RunStepQuestProgression> {

    public static final BuilderCodec<RunStepQuestProgression> CODEC =
        BuilderCodec.builder(RunStepQuestProgression.class, RunStepQuestProgression::new, LweQuestProgression.BASE_CODEC)
            .documentation("Stores progress for the run step objective.")
            .build();

    /** Restores the specialized filters from the registered asset. */
    @Override
    public LivingWorldQuestsRunStepQuestAsset getAsset() {
        return (LivingWorldQuestsRunStepQuestAsset) super.getAsset();
    }

    /** Determines whether this moment contributes to the selected objective. */
    public boolean accepts(RunStepReached moment) {
        var asset = getAsset();
        return eventSpec().test(moment.run())
            && new StepSpec(asset.getStep(), asset.getBoss(), asset.getMinValue(), asset.getValue()).test(moment);
    }

    /** Gives the journal a default when the author supplies no title. */
    @Override
    public Message getDefaultTitle() {
        return eventTitle("livingworldquests.quest.default.run-step");
    }
}
