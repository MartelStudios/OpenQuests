package com.martelstudios.openquests.cozyfishingquests.quests.fishcatch;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.cozyfishingquests.fishing.Catch;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import javax.annotation.Nonnull;

/** Progress toward a catch quest. */
public class CatchQuestProgression extends QuantityQuestProgression<CatchQuestProgression> {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final BuilderCodec<CatchQuestProgression> CODEC =
        BuilderCodec.builder(CatchQuestProgression.class, CatchQuestProgression::new, (BuilderCodec) QuantityQuestProgression.BASE_CODEC)
            .documentation("Stores progress toward a fish catch count.")
            .build();

    protected CatchQuestProgression() {}

    /** @return the asset this quest was started from */
    @Override
    public CozyFishingQuestsCatchQuestAsset getAsset() {
        return (CozyFishingQuestsCatchQuestAsset) super.getAsset();
    }

    /** Determines whether this catch counts toward the quest. */
    public boolean accepts(@Nonnull Catch moment) {
        var asset = getAsset();
        if (!asset.getCatchKind().accepts(moment.kind()) || (asset.isNewSpeciesOnly() && !moment.newSpecies())) return false;

        OpenQuestsItemFilter filter = asset.getFishToCatch();
        return filter == null || (moment.itemId() != null && filter.matches(moment.itemId()));
    }

    /** Gives the journal a default when the author supplies no title. */
    @Override
    public Message getDefaultTitle() {
        OpenQuestsItemFilter filter = getAsset() != null ? getAsset().getFishToCatch() : null;
        if (filter == null) {
            return Message.translation("cozyfishingquests.quest.default.catch").param("quantity", getTargetQuantity());
        }
        return countedTitle("cozyfishingquests.quest.default.catch-item", filter);
    }
}
