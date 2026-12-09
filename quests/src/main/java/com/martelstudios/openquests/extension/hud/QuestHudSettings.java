package com.martelstudios.openquests.extension.hud;

import com.martelstudios.openquests.core.models.HudSettings;
import com.martelstudios.openquests.core.services.QuestPlayerStateService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.openquests.extension.settings.QuestSettingsMigration;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Whether each player's quest tracker shows and where it sits: what the player chose, kept in
 * OpenSettings, over the server's defaults. Every field falls through to the layer below.
 */
public final class QuestHudSettings {

    private final QuestHudDefaults defaults;
    private final QuestPlayerStateService playerState;

    public QuestHudSettings(@Nonnull QuestHudDefaults defaults, @Nonnull QuestPlayerStateService playerState) {
        this.defaults = defaults;
        this.playerState = playerState;
    }

    /**
     * @return the server's defaults, which a player's choice falls through to.
     */
    @Nonnull
    public QuestHudDefaults getDefaults() {
        return defaults;
    }

    /**
     * @return what this player sees, every field set.
     */
    @Nonnull
    public HudSettings resolve(@Nonnull UUID playerId) {
        QuestStoreComponent questStore = playerState.getQuestStore(playerId);
        // A record from OpenQuests 5 still holds the choice: moved on the tracker's first draw
        if (questStore != null && QuestSettingsMigration.migratePlayer(playerId, questStore.getHud(), OpenSettings.get())) questStore.setHud(HudSettings.NONE);

        return QuestSettings.hud(OpenSettings.get(), playerId);
    }

    /**
     * Records the player's choice field by field. What {@code choice} leaves out keeps what they
     * chose before.
     *
     * @return {@code false} for a player this server does not host.
     */
    public boolean choose(@Nonnull UUID playerId, @Nonnull HudSettings choice) {
        if (playerState.getQuestStore(playerId) == null) return false;

        QuestSettings.choose(OpenSettings.get(), playerId, choice);
        return true;
    }

    /**
     * Drops everything the player chose, handing every field back to the defaults.
     *
     * @return {@code false} for a player this server does not host.
     */
    public boolean reset(@Nonnull UUID playerId) {
        if (playerState.getQuestStore(playerId) == null) return false;

        QuestSettings.reset(OpenSettings.get(), playerId);
        return true;
    }
}
