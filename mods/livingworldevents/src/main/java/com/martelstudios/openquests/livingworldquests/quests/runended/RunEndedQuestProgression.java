package com.martelstudios.openquests.livingworldquests.quests.runended;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;

import java.util.List;

/** Counts matching moments to finish runs with a selected outcome. */
public class RunEndedQuestProgression extends LweQuestProgression<RunEndedQuestProgression> {

    public static final BuilderCodec<RunEndedQuestProgression> CODEC =
        BuilderCodec.builder(RunEndedQuestProgression.class, RunEndedQuestProgression::new, LweQuestProgression.BASE_CODEC)
            .documentation("Stores progress for the run ended objective.")
            .build();

    /** Restores the specialized filters from the registered asset. */
    @Override
    public LivingWorldQuestsRunEndedQuestAsset getAsset() {
        return (LivingWorldQuestsRunEndedQuestAsset) super.getAsset();
    }

    /** Determines whether this moment contributes to the selected objective. */
    public boolean accepts(RunOutcome moment) {
        var asset = getAsset();
        return eventSpec().test(moment.run())
            && (asset.getEndings().length == 0 || moment.ending()
                .filter(ending -> List.of(asset.getEndings()).contains(ending)).isPresent())
            && (asset.getResults().length == 0 || List.of(asset.getResults()).stream()
                .anyMatch(result -> AnyValue.matches(result, moment.result())))
            && (asset.getMinStage() <= 0 || moment.stage() >= asset.getMinStage());
    }

    /** Gives the journal a default when the author supplies no title. */
    @Override
    public Message getDefaultTitle() {
        return eventTitle("livingworldquests.quest.default.run-ended");
    }
}
