package com.martelstudios.openquests.extension.quests.placeblock;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.extension.quests.block.PlacedBlockMarks;

import javax.annotation.Nonnull;

/**
 * Place a number of blocks.
 */
public final class PlaceBlockFeature {
    public static final String TYPE_ID = "PlaceBlock";

    private PlaceBlockFeature() {}

    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(TYPE_ID, OpenQuestsPlaceBlockAsset.class, OpenQuestsPlaceBlockAsset.CODEC, PlaceBlockQuestProgression.class, PlaceBlockQuestProgression.CODEC);

        plugin.getEntityStoreRegistry().registerSystem(new PlaceBlockEventSystem(services.getQuestProgressionService()));

        // Registered here, once, though break quests read the marks too: placing is what writes them
        PlacedBlockMarks.register(plugin.getChunkStoreRegistry());
    }
}
