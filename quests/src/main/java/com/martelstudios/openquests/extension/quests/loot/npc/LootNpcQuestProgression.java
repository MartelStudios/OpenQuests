package com.martelstudios.openquests.extension.quests.loot.npc;

import com.hypixel.hytale.builtin.tagset.TagSetPlugin;
import com.hypixel.hytale.builtin.tagset.config.NPCGroup;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.core.models.QuestOperation;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Counts the items received from this quest's drops, and per source the kills in a row without
 * one, so a guarantee survives a restart.
 */
public class LootNpcQuestProgression extends QuantityQuestProgression<LootNpcQuestProgression> {

    public static final BuilderCodec<LootNpcQuestProgression> CODEC = BuilderCodec.builder(LootNpcQuestProgression.class, LootNpcQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                                                                                  .append(new KeyedCodec<>("Misses", Codec.INT_ARRAY), (quest, misses) -> quest.misses = misses, quest -> quest.misses.length == 0 ? null : quest.misses)
                                                                                  .add()
                                                                                  .build();

    /**
     * Indexed like the asset's {@code Drops}; grown on demand, so an entry added to the asset later reads 0.
     */
    private int[] misses = new int[0];

    protected LootNpcQuestProgression() {}

    @Override
    public OpenQuestsLootNpcAsset getAsset() {
        return (OpenQuestsLootNpcAsset) super.getAsset();
    }

    /**
     * @return the kills in a row without a drop counted against that source.
     */
    public int getMisses(int entry) {
        return entry >= 0 && entry < misses.length ? misses[entry] : 0;
    }

    /**
     * @return how many items the quest still needs, never below 0.
     */
    public int getRemaining() {
        return Math.max(0, getTargetQuantity() - getCurrentQuantity());
    }

    /**
     * @return the source rolling a drop of the quest's own for the victim: the highest chance among
     * those whose group holds it, the first on a tie, {@code -1} when none does.
     */
    public int rollingEntry(@Nonnull NPCComponent victim) {
        OpenQuestsLootNpcDrop[] drops = getAsset().getDrops();
        int best = -1;

        for (int entry = 0; entry < drops.length; entry++) {
            if (!drops[entry].rolls() || !holds(drops[entry], victim)) continue;

            if (best < 0 || drops[entry].getChance() > drops[best].getChance()) best = entry;
        }

        return best;
    }

    /**
     * @return the first source counting that item among what the victim drops by itself, {@code -1}
     * when none does or the quest needs no more.
     */
    public int nativeEntry(@Nonnull NPCComponent victim, @Nonnull String itemId) {
        if (getRemaining() == 0 || !getAsset().getItemId().equals(itemId)) return -1;

        OpenQuestsLootNpcDrop[] drops = getAsset().getDrops();
        for (int entry = 0; entry < drops.length; entry++) {
            if (drops[entry].isCountsNative() && holds(drops[entry], victim)) return entry;
        }

        return -1;
    }

    private static boolean holds(@Nonnull OpenQuestsLootNpcDrop drop, @Nonnull NPCComponent victim) {
        int groupIndex = NPCGroup.getAssetMap().getIndex(drop.getNpcGroupId());
        return groupIndex >= 0 && TagSetPlugin.get(NPCGroup.class).tagInSet(groupIndex, victim.getNPCTypeIndex());
    }

    @Nonnull
    @Override
    public Message getDefaultTitle() {
        var asset = getAsset();
        Item item = asset == null ? null : Item.getAssetMap().getAsset(asset.getItemId());
        if (item == null) return super.getDefaultTitle();

        String npcKey = npcNameKey(asset.getDrops());
        Message title = Message.translation(npcKey == null ? "openquests.quest.default.loot" : "openquests.quest.default.loot-from")
                               .param("quantity", getTargetQuantity())
                               .param("item", item.getTranslationMessage());

        return npcKey == null ? title : title.param("npc", Message.translation(npcKey));
    }

    /**
     * Groups have no name of their own, but one named after a role can borrow that role's. Several
     * sources, or an inline group with a generated id, name nobody.
     */
    @Nullable
    private static String npcNameKey(@Nonnull OpenQuestsLootNpcDrop[] drops) {
        return drops.length == 1 ? roleNameKey(drops[0].getNpcGroupId()) : null;
    }

    /**
     * @return the translation key of that role's name, {@code null} when the game has none.
     */
    @Nullable
    static String roleNameKey(@Nullable String roleId) {
        if (roleId == null) return null;

        String key = "server.npcRoles." + roleId + ".name";
        return I18nModule.get().getMessage(I18nModule.DEFAULT_LANGUAGE, key) != null ? key : null;
    }

    private boolean moveMisses(int entry, int value) {
        if (isOver() || entry < 0) return false;
        if (getMisses(entry) == value) return false;

        if (entry >= misses.length) misses = Arrays.copyOf(misses, entry + 1);
        misses[entry] = value;
        return true;
    }

    /**
     * A kill of that source's group that dropped nothing for this quest.
     */
    public record Miss(int entry) implements QuestOperation<LootNpcQuestProgression> {
        @Override
        public boolean applyTo(@Nonnull LootNpcQuestProgression quest) {
            return quest.moveMisses(entry, quest.getMisses(entry) + 1);
        }
    }

    /**
     * A drop that reached the player: the run of misses for that source starts over.
     */
    public record ResetMisses(int entry) implements QuestOperation<LootNpcQuestProgression> {
        @Override
        public boolean applyTo(@Nonnull LootNpcQuestProgression quest) {
            return quest.moveMisses(entry, 0);
        }
    }

    /**
     * Sets up a loot quest from its asset.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<LootNpcQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsLootNpcAsset asset) {
            this(asset.getId());
        }

        Builder(@Nonnull String assetId) {
            super(new LootNpcQuestProgression(), assetId);
        }
    }
}
