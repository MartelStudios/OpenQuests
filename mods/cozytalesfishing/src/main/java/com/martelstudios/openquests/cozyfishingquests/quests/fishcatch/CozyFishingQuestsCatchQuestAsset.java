package com.martelstudios.openquests.cozyfishingquests.quests.fishcatch;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Lets authors count catches made with a rod, filtered by kind, caught item and first catches. */
public class CozyFishingQuestsCatchQuestAsset extends QuantityQuestAsset {
    public static final BuilderCodec<CozyFishingQuestsCatchQuestAsset> CODEC =
        BuilderCodec.builder(CozyFishingQuestsCatchQuestAsset.class, CozyFishingQuestsCatchQuestAsset::new, QuantityQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("CatchKind", new EnumCodec<>(CatchKindFilter.class)), (a, v) -> a.catchKind = v, a -> a.catchKind)
            .documentation("Which catches count: All, Fish, Trash, Treasure or Monster. Fish by default.")
            .add()
            .append(new KeyedCodec<>("FishToCatch", OpenQuestsItemFilter.CODEC), (a, v) -> a.fishToCatch = v, a -> a.fishToCatch)
            .documentation("Filter on the caught item (ItemId, ResourceTypeId such as Fish_Rare, BlockTag or Category); any item when omitted. Monsters carry no item of their own.")
            .add()
            .append(new KeyedCodec<>("NewSpeciesOnly", Codec.BOOLEAN), (a, v) -> a.newSpeciesOnly = v, a -> a.newSpeciesOnly)
            .documentation("Counts only the first catch of each fish species in the player's fishing journal, false by default.")
            .add()
            .documentation("Counts catches made with a Cozy Tales: Fishing rod.")
            .build();

    @Nullable
    private CatchKindFilter catchKind;
    @Nullable
    private OpenQuestsItemFilter fishToCatch;
    private boolean newSpeciesOnly;

    private CozyFishingQuestsCatchQuestAsset() {}

    /** @return the kind of catch that counts, Fish when unset */
    @Nonnull
    public CatchKindFilter getCatchKind() {
        return catchKind != null ? catchKind : CatchKindFilter.Fish;
    }

    /** @return the caught item filter, or null for any item */
    @Nullable
    public OpenQuestsItemFilter getFishToCatch() {
        return fishToCatch;
    }

    /** @return whether only a species' first catch counts */
    public boolean isNewSpeciesOnly() {
        return newSpeciesOnly;
    }

    /** Starts a progression for this asset. */
    @Override
    public QuantityQuestProgression.Builder<CatchQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new CatchQuestProgression(), getId());
    }
}
