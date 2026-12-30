package com.martelstudios.openquests.extension.quests.loot.npc;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.extension.rewards.item.OpenQuestsItemReward;

import javax.annotation.Nonnull;

/**
 * Hands loot to the killer and announces it, the same way whether the quest or the game rolled it.
 */
final class LootDelivery {

    private static final String COLOR_DROPPED = "#E8A93B";
    private static final String COLOR_MISSED = "#E05A4F";

    private LootDelivery() {}

    /**
     * All or nothing into the inventory.
     *
     * @return whether the killer got the items.
     */
    static boolean give(@Nonnull Store<EntityStore> store, @Nonnull NPCComponent victim, @Nonnull Ref<EntityStore> killerRef, @Nonnull ItemStack stack) {
        EntityComponents killer = EntityComponents.of(killerRef);
        ItemContainer inventory = killer == null ? null : OpenQuestsItemReward.inventoryOf(killer);
        if (inventory == null) return false;

        Item item = Item.getAssetMap().getAsset(stack.getItemId());
        Message itemName = item == null ? Message.raw(stack.getItemId()) : item.getTranslationMessage();

        if (!inventory.addItemStack(stack, true, false, ItemContainer.DEFAULT_FILTER).succeeded()) {
            tell(store, killerRef, Message.translation("openquests.loot.inventory_full").param("item", itemName).color(COLOR_MISSED));
            return false;
        }

        String npcKey = LootNpcQuestProgression.roleNameKey(victim.getRoleName());
        Message dropped = Message.translation(npcKey == null ? "openquests.loot.received" : "openquests.loot.dropped")
                                 .param("quantity", stack.getQuantity())
                                 .param("item", itemName);
        if (npcKey != null) dropped = dropped.param("npc", Message.translation(npcKey));
        tell(store, killerRef, dropped.color(COLOR_DROPPED));
        return true;
    }

    private static void tell(@Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> killerRef, @Nonnull Message message) {
        PlayerRef player = store.getComponent(killerRef, PlayerRef.getComponentType());
        if (player != null) player.sendMessage(message);
    }
}
