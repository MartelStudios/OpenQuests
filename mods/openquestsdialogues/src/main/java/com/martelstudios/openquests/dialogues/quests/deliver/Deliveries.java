package com.martelstudios.openquests.dialogues.quests.deliver;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.visitors.QuestVisitor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

/**
 * Moves items from a player to their running delivery quests.
 */
public final class Deliveries {

    private Deliveries() {}

    /**
     * Hands each running quest of that asset the player holds what it still misses: taken and
     * counted only once it left the inventory, or counted in place for a quest that only shows.
     * A whole-only quest receives everything or nothing. Runs on the player's world thread.
     *
     * @param itemId the one item to hand over, {@code null} for any the quest accepts; ignored by a whole-only quest.
     * @return the last quest that received items, {@code null} for none.
     */
    @Nullable
    public static DeliverQuestProgression deliver(@Nonnull QuestProgressionService progression, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> player, @Nonnull UUID playerId, @Nonnull String assetId, @Nullable String itemId) {
        DeliverQuestProgression[] delivered = new DeliverQuestProgression[1];
        progression.progress(new QuestVisitor<DeliverQuestProgression>() {
            @Override
            public void progress(DeliverQuestProgression quest) {
                if (quest.isOver() || !quest.getPlayers().contains(playerId) || !assetId.equals(quest.getAssetId()) || quest.getAsset() == null) return;

                OpenQuestsDeliverAsset asset = quest.getAsset();
                int[] missing = missing(quest);
                DeliveryInventory inventory = DeliveryInventory.of(store, player);
                String[] ids = itemId == null || !asset.isPartial() ? inventory.ids : DeliveryTake.only(inventory.ids, itemId);
                var filters = DeliveryInventory.filters(asset.getItems());
                DeliveryTake.Taken planned = DeliveryTake.take(ids, inventory.quantities, filters, missing);
                if (!asset.isPartial() && !DeliveryTake.whole(planned.perItem(), missing)) return;
                if (!asset.isTake()) {
                    credit(quest, planned.perItem());
                    delivered[0] = quest;
                    return;
                }

                int[] removed = new int[ids.length];
                for (short slot = 0; slot < ids.length; slot++) {
                    int wanted = planned.removals()[slot];
                    if (wanted <= 0) continue;
                    inventory.container.removeItemStackFromSlot(slot, wanted);
                    ItemStack left = inventory.container.getItemStack(slot);
                    int remaining = left == null || left.isEmpty() || !ids[slot].equals(left.getItemId()) ? 0 : left.getQuantity();
                    removed[slot] = Math.clamp(inventory.quantities[slot] - remaining, 0, wanted);
                }

                credit(quest, DeliveryTake.take(ids, removed, filters, missing).perItem());
                delivered[0] = quest;
            }

            @Override
            public Class<DeliverQuestProgression> getQuestType() {
                return DeliverQuestProgression.class;
            }

            @Override
            public UUID getActorId() {
                return playerId;
            }
        }, progression.getQuestIdsForType(DeliverQuestProgression.class));
        return delivered[0];
    }

    /**
     * @return for each item id the player carries, how many its own button would hand to the quest.
     */
    @Nonnull
    static Map<String, Integer> givable(@Nonnull DeliverQuestProgression quest, @Nonnull DeliveryInventory inventory) {
        if (!quest.getAsset().isPartial()) return DeliveryTake.givenAll(inventory.ids, inventory.quantities, DeliveryInventory.filters(quest.getAsset().getItems()), missing(quest));
        return DeliveryTake.givable(inventory.ids, inventory.quantities, DeliveryInventory.filters(quest.getAsset().getItems()), missing(quest));
    }

    /**
     * Runs on the player's world thread.
     *
     * @return {@code {covered, missing}} per item for the player's first running quest of that asset
     * that allows their progress, {@code null} for none.
     */
    @Nullable
    public static int[][] plan(@Nonnull QuestProgressionService progression, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> player, @Nonnull UUID playerId, @Nonnull String assetId) {
        for (UUID questId : progression.getQuestIdsForType(DeliverQuestProgression.class)) {
            if (!(progression.getLiveQuest(questId) instanceof DeliverQuestProgression quest) || quest.isOver() || quest.getAsset() == null || !assetId.equals(quest.getAssetId())) continue;
            if (!quest.getPlayers().contains(playerId) || !quest.allowsProgress(playerId)) continue;
            int[] missing = missing(quest);
            DeliveryInventory inventory = DeliveryInventory.of(store, player);
            return new int[][]{DeliveryTake.take(inventory.ids, inventory.quantities, DeliveryInventory.filters(quest.getAsset().getItems()), missing).perItem(), missing};
        }
        return null;
    }

    /**
     * Whether F on the quest's target would hand something over now: everything it misses for a
     * whole-only quest, any of it for another. Runs on the player's world thread.
     */
    public static boolean ready(@Nonnull DeliverQuestProgression quest, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> player) {
        int[] missing = missing(quest);
        DeliveryInventory inventory = DeliveryInventory.of(store, player);
        int[] covered = DeliveryTake.take(inventory.ids, inventory.quantities, DeliveryInventory.filters(quest.getAsset().getItems()), missing).perItem();
        return quest.getAsset().isPartial() ? Arrays.stream(covered).anyMatch(amount -> amount > 0) : DeliveryTake.whole(covered, missing);
    }

    private static void credit(@Nonnull DeliverQuestProgression quest, @Nonnull int[] perItem) {
        for (int i = 0; i < perItem.length; i++) {
            if (perItem[i] > 0) quest.apply(new DeliverQuestProgression.Delivered(i, perItem[i]));
        }
    }

    @Nonnull
    static int[] missing(@Nonnull DeliverQuestProgression quest) {
        int[] missing = new int[quest.getAsset().getItems().length];
        for (int i = 0; i < missing.length; i++) missing[i] = quest.missing(i);
        return missing;
    }
}
