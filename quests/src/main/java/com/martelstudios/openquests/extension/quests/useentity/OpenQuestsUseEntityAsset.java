package com.martelstudios.openquests.extension.quests.useentity;

import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

/**
 * Interact with NPCs of a group a number of times. Only reachable for entities carrying an
 * interaction, since the interaction is what publishes the event.
 */
public class OpenQuestsUseEntityAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsUseEntityAsset> CODEC =
        BuilderCodec.builder(OpenQuestsUseEntityAsset.class, OpenQuestsUseEntityAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("NpcGroupId", NPCGroup.CHILD_ASSET_CODEC, true), (asset, groupId) -> asset.npcGroupId = groupId, asset -> asset.npcGroupId)
                    .addValidator(Validators.nonNull())
                    .documentation("NPC group whose members count when interacted with.")
                    .add()
                    .documentation("Defines a quest for interacting with NPCs.")
                    .build();

    protected String npcGroupId;

    private OpenQuestsUseEntityAsset() {}

    @Override
    public UseEntityQuestProgression.Builder builder() {
        return new UseEntityQuestProgression.Builder(this);
    }

    public String getNpcGroupId() {
        return npcGroupId;
    }
}
