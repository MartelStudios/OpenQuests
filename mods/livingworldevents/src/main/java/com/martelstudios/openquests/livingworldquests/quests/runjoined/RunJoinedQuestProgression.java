package com.martelstudios.openquests.livingworldquests.quests.runjoined;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunJoin;

/** Counts matching moments to join event runs as a participant. */
public class RunJoinedQuestProgression extends LweQuestProgression<RunJoinedQuestProgression> {

    public static final BuilderCodec<RunJoinedQuestProgression> CODEC =
        BuilderCodec.builder(RunJoinedQuestProgression.class, RunJoinedQuestProgression::new, LweQuestProgression.BASE_CODEC)
            .documentation("Stores progress for the run joined objective.")
            .build();

    /** Determines whether this moment contributes to the selected objective. */
    public boolean accepts(RunJoin moment) {
        return eventSpec().test(moment.run());
    }

    /** Gives the journal a default when the author supplies no title. */
    @Override
    public Message getDefaultTitle() {
        return eventTitle("livingworldquests.quest.default.run-joined");
    }
}
