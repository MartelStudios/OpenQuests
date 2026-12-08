package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;

/**
 * A theme of the quest journal, read from {@code OpenQuests/JournalThemes/}.
 */
public class OpenQuestJournalTheme extends OpenQuestTheme<OpenQuestJournalTheme> {

    public static final AssetBuilderCodec<String, OpenQuestJournalTheme> CODEC = codec(OpenQuestJournalTheme.class, OpenQuestJournalTheme::new, "Dresses a quest journal display with UI documents of its own.");

    protected OpenQuestJournalTheme() {}

    /**
     * @return the store every pack's journal themes are loaded into.
     */
    public static AssetStore<String, OpenQuestJournalTheme, DefaultAssetMap<String, OpenQuestJournalTheme>> getAssetStore() {
        return AssetRegistry.getAssetStore(OpenQuestJournalTheme.class);
    }

    /**
     * @return the loaded journal themes, by id.
     */
    public static DefaultAssetMap<String, OpenQuestJournalTheme> getAssetMap() {
        return getAssetStore().getAssetMap();
    }
}
