package com.martelstudios.openquests.extension.quests.hit.npc;

import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Land a number of hits on NPCs, optionally of one group, with one weapon and ending one way.
 */
public class OpenQuestsHitNpcAsset extends QuantityQuestAsset {

    private static final HitOutcome[] DEFAULT_OUTCOMES = {HitOutcome.LANDED};

    public static final BuilderCodec<OpenQuestsHitNpcAsset> CODEC =
        BuilderCodec.builder(OpenQuestsHitNpcAsset.class, OpenQuestsHitNpcAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("NpcGroupId", NPCGroup.CHILD_ASSET_CODEC, true), (asset, groupId) -> asset.npcGroupId = groupId, asset -> asset.npcGroupId)
                    .documentation("NPC group whose members count when hit, either an existing one or one written inline; any NPC counts when unset.")
                    .add()
                    .append(new KeyedCodec<>("Weapon", OpenQuestsItemFilter.CODEC), (asset, weapon) -> asset.weapon = weapon, asset -> asset.weapon)
                    .documentation("Item the attacker must hold when the hit lands, so a projectile counts the item held on impact; any weapon or empty hands count when unset.")
                    .add()
                    .append(new KeyedCodec<>("Outcomes", new ArrayCodec<>(new EnumCodec<>(HitOutcome.class), HitOutcome[]::new)), (asset, outcomes) -> asset.outcomes = outcomes, asset -> asset.outcomes)
                    .documentation("Hit outcomes that count: Landed for a hit that deals damage, Blocked for one the NPC guards against; Landed alone when unset.")
                    .add()
                    .documentation("Defines a quest for hitting NPCs, one count per hit that matches, killing blow included.")
                    .build();

    @Nullable
    protected String npcGroupId;

    @Nullable
    protected OpenQuestsItemFilter weapon;

    @Nullable
    protected HitOutcome[] outcomes;

    private OpenQuestsHitNpcAsset() {}

    @Override
    public HitNpcQuestProgression.Builder builder() {
        return new HitNpcQuestProgression.Builder(this);
    }

    /**
     * @return the NPC group whose members count when hit, {@code null} for any NPC.
     */
    @Nullable
    public String getNpcGroupId() {
        return npcGroupId;
    }

    /**
     * @param outcome  how the hit ended.
     * @param weaponId the item the attacker held, {@code null} for empty hands.
     * @return whether the outcome is listed and the weapon passes the filter, if any.
     */
    public boolean accepts(@Nonnull HitOutcome outcome, @Nullable String weaponId) {
        HitOutcome[] counted = outcomes != null ? outcomes : DEFAULT_OUTCOMES;
        if (!Arrays.asList(counted).contains(outcome)) return false;

        return weapon == null || weapon.matches(weaponId);
    }
}
