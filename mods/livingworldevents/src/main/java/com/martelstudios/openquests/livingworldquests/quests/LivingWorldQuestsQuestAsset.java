package com.martelstudios.openquests.livingworldquests.quests;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;

/** Shares the event filter and quantity defaults across the bridge's objective types. */
public abstract class LivingWorldQuestsQuestAsset extends QuantityQuestAsset {

    public static final BuilderCodec<LivingWorldQuestsQuestAsset> BASE_CODEC =
        BuilderCodec.abstractBuilder(LivingWorldQuestsQuestAsset.class, QuantityQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("Event", Codec.STRING), (asset, event) -> asset.event = event, asset -> asset.event)
            .metadata(DataSets.EVENT_DROPDOWN)
            .documentation("ID of the Living World Events event to count, defaulting to ALL.")
            .add()
            .documentation("Defines the event filter shared by Living World Events quests.")
            .build();

    private String event = AnyValue.ALL;
    private volatile Map<String, String> eventNames = Map.of();

    protected LivingWorldQuestsQuestAsset() {
        targetQuantity = 1;
    }

    /** Exposes the authored event ID to matching and reference validation. */
    public String getEvent() {
        return event;
    }

    void bindEventNames(Map<String, String> names) {
        eventNames = names;
    }

    @Nullable
    String eventName(@Nullable String eventId) {
        if (AnyValue.isAny(eventId)) return null;
        return eventNames.getOrDefault(eventId.toLowerCase(Locale.ROOT), eventId);
    }
}
