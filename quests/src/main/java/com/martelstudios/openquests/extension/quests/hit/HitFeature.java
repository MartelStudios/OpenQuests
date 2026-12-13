package com.martelstudios.openquests.extension.quests.hit;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.extension.quests.hit.npc.HitNpcDamageSystem;
import com.martelstudios.openquests.extension.quests.hit.npc.HitNpcQuestProgression;
import com.martelstudios.openquests.extension.quests.hit.npc.OpenQuestsHitNpcAsset;

import javax.annotation.Nonnull;

/**
 * Hit quests, driven by each blow that lands rather than by the victim's death.
 */
public final class HitFeature {
    public static final String HIT_NPC_TYPE_ID = "HitNpc";

    private HitFeature() {}

    /**
     * Registers the hit quest types and the damage system that progresses them.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(HIT_NPC_TYPE_ID, OpenQuestsHitNpcAsset.class, OpenQuestsHitNpcAsset.CODEC, HitNpcQuestProgression.class, HitNpcQuestProgression.CODEC);

        plugin.getEntityStoreRegistry().registerSystem(new HitNpcDamageSystem(services.getQuestProgressionService()));
    }
}
