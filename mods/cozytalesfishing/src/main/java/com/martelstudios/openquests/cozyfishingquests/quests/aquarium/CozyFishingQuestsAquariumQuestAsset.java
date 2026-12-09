package com.martelstudios.openquests.cozyfishingquests.quests.aquarium;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Lets authors count fish or decorations actually put into an aquarium. */
public class CozyFishingQuestsAquariumQuestAsset extends QuantityQuestAsset {
    public static final BuilderCodec<CozyFishingQuestsAquariumQuestAsset> CODEC =
        BuilderCodec.builder(CozyFishingQuestsAquariumQuestAsset.class, CozyFishingQuestsAquariumQuestAsset::new, QuantityQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("Content", new EnumCodec<>(AquariumContent.class)), (a, v) -> a.content = v, a -> a.content)
            .documentation("What counts going into the aquarium: Any, Fish or Decoration. Any by default.")
            .add()
            .append(new KeyedCodec<>("ItemToPlace", OpenQuestsItemFilter.CODEC), (a, v) -> a.itemToPlace = v, a -> a.itemToPlace)
            .documentation("Filter on the item put into the aquarium; any item when omitted.")
            .add()
            .documentation("Counts fish and decorations put into Cozy Tales: Fishing aquariums. A refused item never counts.")
            .build();

    @Nullable
    private AquariumContent content;
    @Nullable
    private OpenQuestsItemFilter itemToPlace;

    private CozyFishingQuestsAquariumQuestAsset() {}

    /** @return what counts, Any when unset */
    @Nonnull
    public AquariumContent getContent() {
        return content != null ? content : AquariumContent.Any;
    }

    /** @return the item filter, or null for any item */
    @Nullable
    public OpenQuestsItemFilter getItemToPlace() {
        return itemToPlace;
    }

    /** Starts a progression for this asset. */
    @Override
    public QuantityQuestProgression.Builder<AquariumQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new AquariumQuestProgression(), getId());
    }
}
