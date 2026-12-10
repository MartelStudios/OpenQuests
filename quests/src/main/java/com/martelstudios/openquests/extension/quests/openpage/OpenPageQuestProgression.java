package com.martelstudios.openquests.extension.quests.openpage;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;

import javax.annotation.Nonnull;

/**
 * Quest completed by landing on a matching place of an OpenNavigation interface.
 */
public class OpenPageQuestProgression extends AbstractQuestProgression<OpenPageQuestProgression> {

    public static final BuilderCodec<OpenPageQuestProgression> CODEC = BuilderCodec.builder(OpenPageQuestProgression.class, OpenPageQuestProgression::new, AbstractQuestProgression.BASE_CODEC)
                                                                                   .documentation("Stores progress for a quest about landing on a place of an interface.")
                                                                                   .build();

    protected OpenPageQuestProgression() {}

    @Override
    public OpenQuestsOpenPageAsset getAsset() {
        return (OpenQuestsOpenPageAsset) super.getAsset();
    }

    @Nonnull
    @Override
    public Message getDefaultTitle() {
        return Message.translation("openquests.quest.default.open-page");
    }

    /**
     * Sets up an open page quest.
     */
    public static final class Builder extends AbstractQuestProgression.Builder<OpenPageQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsOpenPageAsset asset) {
            super(new OpenPageQuestProgression(), asset.getId());
        }
    }
}
