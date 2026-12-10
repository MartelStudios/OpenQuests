package com.martelstudios.openquests.extension.quests.useentity;

import com.hypixel.hytale.builtin.tagset.TagSetPlugin;
import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class UseEntityQuestProgression extends QuantityQuestProgression<UseEntityQuestProgression> {

    public static final BuilderCodec<UseEntityQuestProgression> CODEC = BuilderCodec.builder(UseEntityQuestProgression.class, UseEntityQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                                                                                    .append(new KeyedCodec<>("NpcGroupId", Codec.STRING), (quest, groupId) -> quest.npcGroupId = groupId, quest -> quest.npcGroupId)
                                                                                    .documentation("Overrides the NPC group for this instance, falling back to the asset when omitted.")
                                                                                    .add()
                                                                                    .documentation("Stores progress for a quest about interacting with NPCs.")
                                                                                    .build();

    /**
     * Overrides the asset's group for this instance alone.
     */
    @Nullable
    private String npcGroupId;

    @Override
    public OpenQuestsUseEntityAsset getAsset() {
        return (OpenQuestsUseEntityAsset) super.getAsset();
    }

    /**
     * @return this instance's group if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public String getNpcGroupId() {
        return npcGroupId != null ? npcGroupId : getAsset().getNpcGroupId();
    }

    protected UseEntityQuestProgression() {}

    /**
     * Sets up a use entity quest, whose NPC group can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<UseEntityQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsUseEntityAsset asset) {
            super(new UseEntityQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's NPC group for this quest alone.
         */
        public Builder npcGroupId(@Nullable String npcGroupId) {
            quest().npcGroupId = npcGroupId;
            return this;
        }

        @Override
        protected void validate(@Nonnull UseEntityQuestProgression quest) {
            super.validate(quest);

            if (quest.npcGroupId != null && NPCGroup.getAssetMap().getIndex(quest.npcGroupId) < 0) throw new IllegalStateException("No NPC group '" + quest.npcGroupId + "'");
        }
    }

    /**
     * @return {@code true} when the used entity's type belongs to this quest's group.
     */
    public boolean matchesTarget(@Nonnull NPCComponent target) {
        int groupIndex = NPCGroup.getAssetMap().getIndex(getNpcGroupId());
        if (groupIndex < 0) return false;

        return TagSetPlugin.get(NPCGroup.class).tagInSet(groupIndex, target.getNPCTypeIndex());
    }
}
