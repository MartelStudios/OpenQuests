package com.martelstudios.openquests.extension.quests.kill.npc;

import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

/**
 * Kill a number of NPCs belonging to an NPC group, either an existing one or one written inline.
 */
public class OpenQuestsKillNpcAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsKillNpcAsset> CODEC =
        BuilderCodec.builder(OpenQuestsKillNpcAsset.class, OpenQuestsKillNpcAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("NpcGroupId", NPCGroup.CHILD_ASSET_CODEC, true), (asset, groupId) -> asset.npcGroupId = groupId, asset -> asset.npcGroupId)
                    .addValidator(Validators.nonNull())
                    .documentation("NPC group whose members count when killed.")
                    .add()
                    .documentation("Defines a quest for killing NPCs.")
                    .build();

    protected String npcGroupId;

    private OpenQuestsKillNpcAsset() {}

    @Override
    public KillNpcQuestProgression.Builder builder() {
        return new KillNpcQuestProgression.Builder(this);
    }

    public String getNpcGroupId() {
        return npcGroupId;
    }
}
