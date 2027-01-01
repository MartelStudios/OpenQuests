package com.martelstudios.openquests.extension.hud;

import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.extension.themes.Theme;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.HudSettings;
import com.martelstudios.openquests.extension.track.QuestTrackService;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Panel listing the quests a player is tracking, wherever {@link QuestHudSettings} puts it. Decides which five get in and hands
 * each one to its {@link QuestHudRenderer}, which draws it however its type sees fit.
 */
public class QuestTrackerHud extends CustomUIHud {
    public static final String KEY = "openquests:quest_tracker";

    private static final int MAX_QUESTS = 5;

    /**
     * The width {@code QuestTrackerHud.ui} gives the viewport, which the panel fills.
     */
    private static final int PANEL_WIDTH = 350;

    /**
     * What the panel leaves free at the bottom of the screen, wherever it sits: the vanilla key
     * hints stand 50 from the edge, about 45 for each of up to five lines.
     */
    private static final int PANEL_BOTTOM = 280;

    /** Where the key hints of OpenSettings start on the right, and what each one takes. */
    private static final int KEY_HINTS_BOTTOM = 225;
    private static final int KEY_HINT_HEIGHT = 45;

    /** Named values of the tracker's {@code Common}: a theme may shade the panel towards the screen edge it hangs from. */
    private static final String PANEL_LEFT = "PanelBackgroundLeft";
    private static final String PANEL_RIGHT = "PanelBackgroundRight";

    /** The named values of the theme's common document the panel reads. */
    static final Set<String> COMMON_NAMES = Set.of(PANEL_LEFT, PANEL_RIGHT);

    /**
     * A floor between two pushes, not a heartbeat: the panel is redrawn when something changed,
     * and this only keeps a burst from becoming a packet per tick.
     */
    private static final long UPDATE_INTERVAL_MS = 100;

    private final AtomicLong lastPushedMs = new AtomicLong();

    /**
     * When a timer drawn by the last push stops reading true, or zero while none is drawn.
     */
    private volatile long refreshAtMs;

    private final QuestTrackService tracks;
    private final QuestHudSettings settings;

    /** The theme of the last push, which the root document is sent again with. */
    private volatile Theme theme = QuestThemes.classicHudTheme();

    public QuestTrackerHud(@Nonnull PlayerRef playerRef, @Nonnull QuestTrackService tracks, @Nonnull QuestHudSettings settings) {
        super(playerRef, KEY);
        this.tracks = tracks;
        this.settings = settings;
    }

    /**
     * Gets this player's existing tracker HUD, or creates and registers a new one.
     */
    @Nonnull
    public static QuestTrackerHud get(@Nonnull Player player, @Nonnull PlayerRef playerRef, @Nonnull QuestTrackService tracks, @Nonnull QuestHudSettings settings) {
        var hudManager = player.getHudManager();
        var existing = hudManager.getCustomHud(KEY);
        if (existing instanceof QuestTrackerHud hud) return hud;

        var hud = new QuestTrackerHud(playerRef, tracks, settings);
        hudManager.addCustomHud(playerRef, hud);
        return hud;
    }

    /**
     * @return {@code true} if this player's panel shows a timer that is due to be drawn again. A
     * player who never got a panel has nothing to redraw.
     */
    public static boolean isDue(@Nonnull Player player) {
        return player.getHudManager().getCustomHud(KEY) instanceof QuestTrackerHud hud && hud.isDue();
    }

    private boolean isDue() {
        long refreshAt = refreshAtMs;
        return refreshAt != 0 && System.currentTimeMillis() >= refreshAt;
    }

    @Override
    protected void build(@Nonnull UICommandBuilder commandBuilder) {
        commandBuilder.append(theme.document(HudDocuments.HUD));
    }

    /**
     * @return {@code true} if the throttling window elapsed. Lets a caller skip gathering the
     * quests at all, since {@link #pushUpdate} would discard them anyway.
     */
    public boolean shouldUpdate() {
        return System.currentTimeMillis() - lastPushedMs.get() >= UPDATE_INTERVAL_MS;
    }

    /**
     * Rebuilds the whole panel, throttled to {@link #UPDATE_INTERVAL_MS}. Document and rows go out
     * together, so a push stands on its own rather than on what the client still holds. One pass:
     * every quest says for itself whether it belongs here.
     */
    public void pushUpdate(@Nonnull Collection<AbstractQuestProgression<?>> quests) {
        pushUpdate(quests, theme);
    }

    /**
     * Same, drawn with the documents of that theme from now on.
     */
    public void pushUpdate(@Nonnull Collection<AbstractQuestProgression<?>> quests, @Nonnull Theme theme) {
        long now = System.currentTimeMillis();
        long last = lastPushedMs.get();
        if (now - last < UPDATE_INTERVAL_MS) return;
        if (!lastPushedMs.compareAndSet(last, now)) return;
        this.theme = theme;

        UUID viewer = getPlayerRef().getUuid();

        var builder = new UICommandBuilder();
        build(builder);

        var context = new QuestHudContext(builder, getPlayerRef().getUuid(), theme);
        int shown = 0;

        for (AbstractQuestProgression<?> quest : quests) {
            if (shown >= MAX_QUESTS) break;
            if (!tracks.isTracked(quest, viewer)) continue;

            QuestHudRows.render(context, quest);
            shown++;
        }

        HudSettings placement = settings.resolve(viewer);
        builder.set("#QuestTrackerPanel.Visible", placement.getVisible() && context.getRowCount() > 0);
        builder.setObject("#QuestTrackerViewport.Anchor", anchorOf(placement, OpenSettings.get().keyHints(getPlayerRef()).size()));
        builder.set("#QuestTrackerPanel.Background", Value.ref(theme.document(HudDocuments.COMMON), placement.getSide() == HudSettings.Side.LEFT ? PANEL_LEFT : PANEL_RIGHT));
        update(true, builder);

        long refreshMillis = context.getRefreshMillis();
        refreshAtMs = refreshMillis == 0 ? 0 : now + refreshMillis;
    }

    /**
     * An anchor goes out whole, so the viewport's width and lower limit are restated along with
     * its position.
     */
    @Nonnull
    private static Anchor anchorOf(@Nonnull HudSettings settings, int keyHints) {
        Anchor anchor = new Anchor();
        anchor.setWidth(Value.of(PANEL_WIDTH));
        anchor.setTop(Value.of(Math.max(0, settings.getTop())));
        anchor.setBottom(Value.of(settings.getSide() == HudSettings.Side.RIGHT ? Math.max(PANEL_BOTTOM, KEY_HINTS_BOTTOM + keyHints * KEY_HINT_HEIGHT) : PANEL_BOTTOM));

        Value<Integer> offset = Value.of(Math.max(0, settings.getOffset()));
        if (settings.getSide() == HudSettings.Side.LEFT) anchor.setLeft(offset); else anchor.setRight(offset);

        return anchor;
    }

}
