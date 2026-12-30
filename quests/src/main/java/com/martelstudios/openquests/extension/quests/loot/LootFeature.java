package com.martelstudios.openquests.extension.quests.loot;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.extension.quests.loot.npc.LootNpcDeathSystem;
import com.martelstudios.openquests.extension.quests.loot.npc.LootNpcQuestProgression;
import com.martelstudios.openquests.extension.quests.loot.npc.NativeDropSystems;
import com.martelstudios.openquests.extension.quests.loot.npc.OpenQuestsLootNpcAsset;

import javax.annotation.Nonnull;

/**
 * Loot quests: items dropped by what the player kills, for the quest or by the game itself.
 */
public final class LootFeature {
    public static final String LOOT_NPC_TYPE_ID = "LootNpc";

    private LootFeature() {}

    /**
     * Registers the {@code LootNpc} type and the systems dropping its items and counting the native ones.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(LOOT_NPC_TYPE_ID, OpenQuestsLootNpcAsset.class, OpenQuestsLootNpcAsset.CODEC, LootNpcQuestProgression.class, LootNpcQuestProgression.CODEC);

        plugin.getEntityStoreRegistry().registerSystem(new LootNpcDeathSystem(services.getQuestProgressionService()));

        var nativeDrops = new NativeDropSystems(services.getQuestProgressionService());
        plugin.getEntityStoreRegistry().registerSystem(nativeDrops.corpseSystem());
        plugin.getEntityStoreRegistry().registerSystem(nativeDrops.itemSystem());
    }
}
