package com.martelstudios.openquests.livingworldquests.quests;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import com.martelstudios.openquests.livingworldquests.spec.EventSpec;

import javax.annotation.Nullable;

/** Persists the event override alongside the standard per-instance quantity state. */
public abstract class LweQuestProgression<Q extends LweQuestProgression<Q>> extends QuantityQuestProgression<Q> {

    public static final BuilderCodec<LweQuestProgression> BASE_CODEC =
        BuilderCodec.abstractBuilder(LweQuestProgression.class, QuantityQuestProgression.BASE_CODEC)
            .append(new KeyedCodec<>("Event", Codec.STRING), (quest, event) -> quest.event = event, quest -> quest.event)
            .documentation("Event ID override for this instance, falling back to the asset when omitted.")
            .add()
            .documentation("Stores progress and event selection for a Living World Events quest.")
            .build();

    @Nullable
    private String event;

    /** Resolves the common event filter for all bridge quest types. */
    @Override
    public LivingWorldQuestsQuestAsset getAsset() {
        return (LivingWorldQuestsQuestAsset) super.getAsset();
    }

    protected EventSpec eventSpec() {
        return new EventSpec(event == null ? getAsset().getEvent() : event);
    }

    protected Message eventTitle(String key) {
        var asset = getAsset();
        if (asset == null) return super.getDefaultTitle();

        String eventName = asset.eventName(eventSpec().eventId());
        if (eventName == null) return Message.translation(key + "-any").param("quantity", getTargetQuantity());
        return Message.translation(key).param("quantity", getTargetQuantity()).param("event", eventName);
    }

    /** Lets callers specialize an instance without changing its source asset. */
    public abstract static class Builder<Q extends LweQuestProgression<Q>, B extends Builder<Q, B>>
        extends QuantityQuestProgression.Builder<Q, B> {

        protected Builder(Q quest, String assetId) {
            super(quest, assetId);
        }

        /** Overrides the event filter on just this quest. */
        public B event(@Nullable String event) {
            ((LweQuestProgression<?>) quest()).event = event;
            return self();
        }

        /** Keeps leaf types free of builders when their fields are all asset-owned. */
        public static <Q extends LweQuestProgression<Q>> Builder<Q, ?> of(Q quest, String assetId) {
            return new PlainBuilder<>(quest, assetId);
        }
    }

    private static final class PlainBuilder<Q extends LweQuestProgression<Q>> extends Builder<Q, PlainBuilder<Q>> {
        private PlainBuilder(Q quest, String assetId) {
            super(quest, assetId);
        }
    }
}
