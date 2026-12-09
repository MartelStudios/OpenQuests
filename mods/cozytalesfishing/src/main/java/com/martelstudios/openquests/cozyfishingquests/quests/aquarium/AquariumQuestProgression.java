package com.martelstudios.openquests.cozyfishingquests.quests.aquarium;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.cozyfishingquests.fishing.AquariumStocking;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import javax.annotation.Nonnull;

/** Progress toward an aquarium quest. */
public class AquariumQuestProgression extends QuantityQuestProgression<AquariumQuestProgression> {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final BuilderCodec<AquariumQuestProgression> CODEC =
        BuilderCodec.builder(AquariumQuestProgression.class, AquariumQuestProgression::new, (BuilderCodec) QuantityQuestProgression.BASE_CODEC)
            .documentation("Stores progress toward an aquarium stocking count.")
            .build();

    protected AquariumQuestProgression() {}

    /** @return the asset this quest was started from */
    @Override
    public CozyFishingQuestsAquariumQuestAsset getAsset() {
        return (CozyFishingQuestsAquariumQuestAsset) super.getAsset();
    }

    /** Determines whether this item put into an aquarium counts toward the quest. */
    public boolean accepts(@Nonnull AquariumStocking moment) {
        var asset = getAsset();
        OpenQuestsItemFilter filter = asset.getItemToPlace();
        return asset.getContent().accepts(moment.decoration()) && (filter == null || filter.matches(moment.itemId()));
    }

    /** Gives the journal a default when the author supplies no title. */
    @Override
    public Message getDefaultTitle() {
        return Message.translation("cozyfishingquests.quest.default.aquarium").param("quantity", getTargetQuantity());
    }
}
