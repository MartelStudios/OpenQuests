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
     * Shows the group of the banner's kind and hides the others, then fills every text level of that group and
     * shows the one given: each kind holds its own text, so a theme tints it as it likes.
     */
    public static void write(@Nonnull UICommandBuilder builder, @Nonnull QuestBanner banner, int level, int textLevels) {
        for (QuestBannerKind kind : QuestBannerKind.values()) {
            builder.set(kind.element() + ".Visible", kind == banner.kind());
        }

        String group = banner.kind().element() + " ";
        for (int n = 1; n <= textLevels; n++) {
            builder.set(group + "#Text" + n + ".Visible", n == level)
                   .set(group + "#Status" + n + ".TextSpans", banner.status())
                   .set(group + "#Title" + n + ".TextSpans", banner.title())
                   .set(group + "#Subtitle" + n + ".Visible", banner.subtitle() != null);
            if (banner.subtitle() != null) builder.set(group + "#Subtitle" + n + ".TextSpans", banner.subtitle());
        }
    }
}
