package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/**
 * The banner on a player's screen, in one of its documents. Beside the quest tracker, never in its place.
 */
public final class QuestBannerHud extends CustomUIHud {
    public static final String KEY = "openquests:quest_banner";

    private final String document;

    public QuestBannerHud(@Nonnull PlayerRef playerRef, @Nonnull String document) {
        super(playerRef, KEY);
        this.document = document;
    }

    /**
     * @return the document this HUD draws.
     */
    @Nonnull
    public String getDocument() {
        return document;
    }

    @Override
    protected void build(@Nonnull UICommandBuilder builder) {
        builder.append(document);
    }

    /**
     * Fills every text level of the banner, shows the level given and the banner's kind, and hides the rest.
     */
    public static void write(@Nonnull UICommandBuilder builder, @Nonnull QuestBanner banner, int level, int textLevels) {
        for (int n = 1; n <= textLevels; n++) {
            builder.set("#Text" + n + ".Visible", n == level)
                   .set("#Status" + n + ".TextSpans", banner.status())
                   .set("#Title" + n + ".TextSpans", banner.title())
                   .set("#Subtitle" + n + ".Visible", banner.subtitle() != null);
            if (banner.subtitle() != null) builder.set("#Subtitle" + n + ".TextSpans", banner.subtitle());
        }
        for (QuestBannerKind kind : QuestBannerKind.values()) {
            builder.set(kind.element() + ".Visible", kind == banner.kind());
        }
    }
}
