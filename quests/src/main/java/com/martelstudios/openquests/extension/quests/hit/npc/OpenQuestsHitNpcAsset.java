package com.martelstudios.openquests.extension.quests.hit.npc;

import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

/**
 * Land a number of hits on NPCs belonging to an NPC group, either an existing one or one written inline.
 */
public class OpenQuestsHitNpcAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsHitNpcAsset> CODEC =
        BuilderCodec.builder(OpenQuestsHitNpcAsset.class, OpenQuestsHitNpcAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("NpcGroupId", NPCGroup.CHILD_ASSET_CODEC, true), (asset, groupId) -> asset.npcGroupId = groupId, asset -> asset.npcGroupId)
                    .addValidator(Validators.nonNull())
                    .documentation("NPC group whose members count each hit that deals damage to them.")
                    .add()
                    .documentation("Defines a quest for hitting NPCs, one count per blow that deals damage, killing blow included.")
                    .build();

    protected String npcGroupId;

    private OpenQuestsHitNpcAsset() {}

    @Override
    public HitNpcQuestProgression.Builder builder() {
        return new HitNpcQuestProgression.Builder(this);
    }

    /**
     * @return the NPC group whose members count when hit.
     */
    public String getNpcGroupId() {
        return npcGroupId;
    }
}
