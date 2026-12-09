package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.codec.KeyedCodec;
import com.martelstudios.openquests.extension.feedback.QuestBannerLook;

import javax.annotation.Nullable;

/**
 * A theme of the quest tracker HUD, read from {@code OpenQuests/HudThemes/}.
 */
public class OpenQuestHudTheme extends OpenQuestTheme<OpenQuestHudTheme> {

    public static final AssetBuilderCodec<String, OpenQuestHudTheme> CODEC = codec(OpenQuestHudTheme.class, OpenQuestHudTheme::new, "Dresses a quest tracker HUD display with UI documents of its own.",
            fields -> fields.append(new KeyedCodec<>("Banner", QuestBannerLook.CODEC), (theme, banner) -> theme.banner = banner, theme -> theme.banner)
                            .documentation("Banner shown when a quest ends; without it the native title is shown.")
                            .add());

    private QuestBannerLook.Declaration banner;

    protected OpenQuestHudTheme() {}

    /**
     * @return the banner this theme draws a quest's end with, or {@code null} for the native title.
     */
    @Nullable
    public QuestBannerLook getBanner() {
        return banner == null ? null : banner.toLook();
    }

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
