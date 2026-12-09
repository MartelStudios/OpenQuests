package com.martelstudios.openquests.extension.quests.noop;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;

/**
 * Has no goal of its own. Ends through a command, a reward, a constraint or a plugin.
 */
public class OpenQuestsNoOpAsset extends OpenQuestAsset {

    public static final BuilderCodec<OpenQuestsNoOpAsset> CODEC = BuilderCodec.builder(OpenQuestsNoOpAsset.class, OpenQuestsNoOpAsset::new, OpenQuestAsset.BASE_CODEC)
                                                                         .documentation("Defines a quest whose outcome is driven by an external action.")
                                                                         .build();

    protected OpenQuestsNoOpAsset() {}

    @Override
    public AbstractQuestProgression.Builder<NoOpQuestProgression, ?> builder() {
        return AbstractQuestProgression.Builder.of(new NoOpQuestProgression(), getId());
    }
}
