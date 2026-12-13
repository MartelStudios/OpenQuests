package com.martelstudios.openquests.extension.quests.hit.npc;

import com.hypixel.hytale.builtin.tagset.TagSetPlugin;
import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Counts the hits a player lands on NPCs of a group.
 */
public class HitNpcQuestProgression extends QuantityQuestProgression<HitNpcQuestProgression> {

    public static final BuilderCodec<HitNpcQuestProgression> CODEC = BuilderCodec.builder(HitNpcQuestProgression.class, HitNpcQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                                                                                 .append(new KeyedCodec<>("NpcGroupId", Codec.STRING), (quest, groupId) -> quest.npcGroupId = groupId, quest -> quest.npcGroupId)
                                                                                 .documentation("Overrides the NPC group for this instance, falling back to the asset when omitted.")
                                                                                 .add()
                                                                                 .documentation("Stores progress for a quest about hitting NPCs.")
                                                                                 .build();

    /**
     * Overrides the asset's group for this instance alone.
     */
    @Nullable
    private String npcGroupId;

    @Override
    public OpenQuestsHitNpcAsset getAsset() {
        return (OpenQuestsHitNpcAsset) super.getAsset();
    }

    /**
     * @return this instance's group if one was set on it, else the asset's, {@code null} for any NPC.
     */
    @Nullable
    public String getNpcGroupId() {
        return npcGroupId != null ? npcGroupId : getAsset().getNpcGroupId();
    }

    protected HitNpcQuestProgression() {}

    /**
     * Sets up a hit quest, whose NPC group can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<HitNpcQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsHitNpcAsset asset) {
            super(new HitNpcQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's NPC group for this quest alone.
         */
        public Builder npcGroupId(@Nullable String npcGroupId) {
            quest().npcGroupId = npcGroupId;
            return this;
        }

        @Override
        protected void validate(@Nonnull HitNpcQuestProgression quest) {
            super.validate(quest);

            if (quest.npcGroupId != null && NPCGroup.getAssetMap().getIndex(quest.npcGroupId) < 0) throw new IllegalStateException("No NPC group '" + quest.npcGroupId + "'");
        }
    }

    /**
     * @param victim   the NPC hit.
     * @param outcome  how the hit ended.
     * @param weaponId the item the attacker held, {@code null} for empty hands.
     * @return {@code true} when the victim belongs to this quest's group, if any, and the asset accepts the outcome and weapon.
     */
    public boolean matches(@Nonnull NPCComponent victim, @Nonnull HitOutcome outcome, @Nullable String weaponId) {
        return isInGroup(victim) && getAsset().accepts(outcome, weaponId);
    }

    private boolean isInGroup(@Nonnull NPCComponent victim) {
        String groupId = getNpcGroupId();
        if (groupId == null) return true;

        int groupIndex = NPCGroup.getAssetMap().getIndex(groupId);
        if (groupIndex < 0) return false;

        return TagSetPlugin.get(NPCGroup.class).tagInSet(groupIndex, victim.getNPCTypeIndex());
    }
}
