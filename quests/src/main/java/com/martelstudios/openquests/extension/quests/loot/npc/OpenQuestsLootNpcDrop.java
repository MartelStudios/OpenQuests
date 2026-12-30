package com.martelstudios.openquests.extension.quests.loot.npc;

import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One source of a {@code LootNpc} item: which NPCs may drop it, whether what they drop by
 * themselves counts, and the roll the quest adds: how likely, how many, and after how many kills
 * without a drop it is forced.
 */
public class OpenQuestsLootNpcDrop {

    public static final BuilderCodec<OpenQuestsLootNpcDrop> CODEC = BuilderCodec.builder(OpenQuestsLootNpcDrop.class, OpenQuestsLootNpcDrop::new)
                                                                      .append(new KeyedCodec<>("NpcGroupId", NPCGroup.CHILD_ASSET_CODEC, true), (drop, groupId) -> drop.npcGroupId = groupId, drop -> drop.npcGroupId)
                                                                      .addValidator(Validators.nonNull())
                                                                      .add()
                                                                      .append(new KeyedCodec<>("Native", Codec.BOOLEAN), (drop, countsNative) -> drop.countsNative = countsNative, drop -> drop.countsNative)
                                                                      .documentation("Sends the killer the items these NPCs already drop by themselves and counts them, false by default. The quest then adds drops of its own only when Chance or GuaranteedAfter is set.")
                                                                      .add()
                                                                      .append(new KeyedCodec<>("Chance", Codec.DOUBLE), (drop, chance) -> drop.chance = chance, drop -> drop.chance)
                                                                      .documentation("The chance from 0 to 1 that a kill drops the item for the quest, 1 by default or 0 with Native.")
                                                                      .add()
                                                                      .append(new KeyedCodec<>("Min", Codec.INTEGER), (drop, min) -> drop.min = min, drop -> Integer.valueOf(drop.min))
                                                                      .add()
                                                                      .append(new KeyedCodec<>("Max", Codec.INTEGER), (drop, max) -> drop.max = max, drop -> Integer.valueOf(drop.max))
                                                                      .add()
                                                                      .append(new KeyedCodec<>("GuaranteedAfter", Codec.INTEGER), (drop, after) -> drop.guaranteedAfter = after, drop -> drop.guaranteedAfter)
                                                                      .add()
                                                                      .validator((drop, results) -> {
                                                                          String problem = drop.problem();
                                                                          if (problem != null) results.fail(problem);
                                                                      })
                                                                      .build();

    protected String npcGroupId;

    protected boolean countsNative;

    /**
     * {@code null} when left out, as the default depends on {@link #countsNative}.
     */
    @Nullable
    protected Double chance;

    protected int min = 1;

    protected int max = 1;

    @Nullable
    protected Integer guaranteedAfter;

    OpenQuestsLootNpcDrop() {}

    /**
     * Checked once decoded, apart from the group, which only the asset store can resolve.
     *
     * @return what is wrong with the numbers, {@code null} when nothing is.
     */
    @Nullable
    String problem() {
        if (!(getChance() >= 0 && getChance() <= 1)) return "Chance must be between 0 and 1";
        if (getChance() == 0 && !countsNative) return "Chance must be above 0 unless Native is true";
        if (min < 1) return "Min must be at least 1";
        if (max < min) return "Max must not be below Min";
        if (guaranteedAfter != null && guaranteedAfter < 1) return "GuaranteedAfter must be at least 1";
        return null;
    }

    /**
     * @return the NPC group whose members may drop the item.
     */
    @Nonnull
    public String getNpcGroupId() {
        return npcGroupId;
    }

    /**
     * @return whether the items these NPCs drop by themselves go to the killer and count.
     */
    public boolean isCountsNative() {
        return countsNative;
    }

    /**
     * @return whether the quest may add a drop of its own to a kill.
     */
    public boolean rolls() {
        return getChance() > 0 || guaranteedAfter != null;
    }

    /**
     * @return the chance a kill drops the item for the quest, from 0 to 1.
     */
    public double getChance() {
        if (chance != null) return chance;
        return countsNative ? 0 : 1;
    }

    /**
     * @return the fewest items a drop gives.
     */
    public int getMin() {
        return min;
    }

    /**
     * @return the most items a drop gives.
     */
    public int getMax() {
        return max;
    }

    /**
     * @return the kill, counted in a row without a drop, that is forced to drop, {@code null} for none.
     */
    @Nullable
    public Integer getGuaranteedAfter() {
        return guaranteedAfter;
    }
}
