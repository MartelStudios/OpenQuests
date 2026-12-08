package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;

/**
 * A theme of the quest tracker HUD, read from {@code OpenQuests/HudThemes/}.
 */
public class OpenQuestHudTheme extends OpenQuestTheme<OpenQuestHudTheme> {

    public static final AssetBuilderCodec<String, OpenQuestHudTheme> CODEC = codec(OpenQuestHudTheme.class, OpenQuestHudTheme::new, "Dresses a quest tracker HUD display with UI documents of its own.");

    protected OpenQuestHudTheme() {}

    /**
     * @return the store every pack's HUD themes are loaded into.
     */
    public static AssetStore<String, OpenQuestHudTheme, DefaultAssetMap<String, OpenQuestHudTheme>> getAssetStore() {
        return AssetRegistry.getAssetStore(OpenQuestHudTheme.class);
    }

    /**
     * @return the loaded HUD themes, by id.
     */
    public static DefaultAssetMap<String, OpenQuestHudTheme> getAssetMap() {
        return getAssetStore().getAssetMap();
    }
}
