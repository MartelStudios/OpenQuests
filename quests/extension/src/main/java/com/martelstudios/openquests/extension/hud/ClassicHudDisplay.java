package com.martelstudios.openquests.extension.hud;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.extension.themes.HudDisplay;
import com.martelstudios.openquests.extension.themes.Theme;
import com.martelstudios.openquests.extension.themes.ThemeCatalog;
import com.martelstudios.openquests.extension.track.QuestTrackService;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The tracker as it always was: up to five tracked quests in a panel on one side of the screen.
 */
public final class ClassicHudDisplay implements HudDisplay {

    /**
     * Version of the element names the tracker fills; raised when a document must change for it.
     */
    public static final int CONTRACT = 1;

    private final QuestTrackService tracks;
    private final QuestHudSettings settings;

    /**
     * @param settings where each player wants the tracker, read on every draw
     */
    public ClassicHudDisplay(@Nonnull QuestTrackService tracks, @Nonnull QuestHudSettings settings) {
        this.tracks = tracks;
        this.settings = settings;
    }

    @Nonnull
    @Override
    public String getId() {
        return ThemeCatalog.DEFAULT;
    }

    @Override
    public int getContract() {
        return CONTRACT;
    }

    @Nonnull
    @Override
    public Map<String, String> getDocuments() {
        return HudDocuments.CLASSIC;
    }

    @Override
    public boolean isDue(@Nonnull Player player) {
        return QuestTrackerHud.isDue(player);
    }

    @Override
    public boolean draw(@Nonnull Player player, @Nonnull PlayerRef playerRef, @Nonnull Supplier<List<AbstractQuestProgression<?>>> quests, @Nonnull Theme theme) {
        QuestTrackerHud hud = QuestTrackerHud.get(player, playerRef, tracks, settings);
        if (!hud.shouldUpdate()) return false;

        hud.pushUpdate(quests.get(), theme);
        return true;
    }
}
