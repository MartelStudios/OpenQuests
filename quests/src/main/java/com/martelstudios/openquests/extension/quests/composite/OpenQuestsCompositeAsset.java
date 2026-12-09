package com.martelstudios.openquests.extension.quests.composite;

import com.hypixel.hytale.assetstore.codec.ContainedAssetCodec;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;

/**
 * Config for a composite quest: the {@link OpenQuestAsset}s its children are created from, and how
 * their outcomes combine. Each entry is either the id of an existing asset or an inline definition,
 * which is registered as an asset of its own under a generated id.
 */
public class OpenQuestsCompositeAsset extends OpenQuestAsset {

    public static final BuilderCodec<OpenQuestsCompositeAsset> CODEC = BuilderCodec.builder(OpenQuestsCompositeAsset.class, OpenQuestsCompositeAsset::new, OpenQuestAsset.BASE_CODEC)
                                                                            .append(new KeyedCodec<>("QuestAssetIds", new ArrayCodec<>(new ContainedAssetCodec<>(OpenQuestAsset.class, OpenQuestAsset.CODEC), String[]::new)), (asset, ids) -> asset.assetIds = ids, asset -> asset.assetIds)
                                                                            .addValidator(Validators.nonEmptyArray())
                                                                            .addValidator(Validators.uniqueInArray())
                                                                            .documentation("Child quest asset IDs in display order, with at least one required.")
                                                                            .add()
                                                                            .append(new KeyedCodec<>("Operator", new EnumCodec<>(Operator.class)), (asset, operator) -> asset.operator = operator, asset -> asset.operator)
                                                                            .documentation("Controls whether all or any children must succeed, defaulting to And.")
                                                                            .add()
                                                                            .append(new KeyedCodec<>("PersistChildrenHistory", Codec.BOOLEAN), (asset, value) -> asset.persistChildrenHistory = value, asset -> Boolean.valueOf(asset.persistChildrenHistory))
                                                                            .documentation("Lets children use their own history settings when true, and defaults to suppressing their history.")
                                                                            .add()
                                                                            .documentation("Combines several child quests into a single objective.")
                                                                            .build();

    protected String[] assetIds = new String[0];
    protected Operator operator = Operator.AND;

    /**
     * Whether each child completing is recorded in the players history. Off by default: the
     * composite already records the outcome of the whole chain, and its steps would only
     * accumulate there.
     */
    protected boolean persistChildrenHistory;

    OpenQuestsCompositeAsset() {}

    @Override
    public AbstractQuestProgression.Builder<CompositeQuestProgression, ?> builder() {
        return AbstractQuestProgression.Builder.of(new CompositeQuestProgression(), getId());
    }

    @Override
    public boolean isComplete() {
        for (String assetId : assetIds) {
            OpenQuestAsset step = OpenQuestAsset.getAsset(assetId);
            if (step == null || !step.isComplete()) return false;
        }
        return true;
    }

    public String[] getAssetIds() {
        return assetIds;
    }

    public boolean isPersistChildrenHistory() {
        return persistChildrenHistory;
    }

    public Operator getOperator() {
        return operator;
    }

    public enum Operator {
        AND, OR
    }
}
