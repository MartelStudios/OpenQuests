package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.protocol.packets.worldmap.ContextMenuItem;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.martelstudios.opendialogues.OpenDialoguesPlugin;
import com.martelstudios.opendialogues.map.CharacterMapStatus;
import com.martelstudios.opendialogues.map.CharacterMarkerProvider;
import com.martelstudios.opendialogues.map.CharacterMarkerRule;
import com.martelstudios.opendialogues.map.CharacterStatusProvider;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.targets.QuestTarget;
import com.martelstudios.openquests.extension.OpenQuestsPlugin;
import com.martelstudios.openquests.extension.map.QuestMapMenu;
import com.martelstudios.openquests.extension.map.QuestTargets;
import com.martelstudios.openquests.extension.map.events.PlayerQuestTargetsChangedEvent;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Marks the characters a player's running quests lead to with a "to turn in" icon, golden when the
 * quest can be handed in now and grey before, revealing them on the map, and on the compass while
 * the player tracks such a quest. A right-click opens the quest.
 */
public final class TurnInMarkers implements CharacterStatusProvider {

    /** Shipped under {@code Common/UI/WorldMap/MapMarkers/}. */
    public static final String IMAGE = "OpenQuestsDialogues/TurnIn.png";

    /** Above a character's own icon and any status that does not care to replace it. */
    public static final int PRIORITY = 100;

    /** Shipped next to {@link #IMAGE}, for a quest not ready to hand in yet. */
    public static final String PENDING_IMAGE = "OpenQuestsDialogues/TurnInPending.png";

    /** Below {@link QuestOfferMarkers}: a quest to take matters more than one still under way. */
    public static final int PENDING_PRIORITY = 25;

    private final QuestTargets targets;
    private final Function<UUID, QuestStoreComponent> stores;
    private final Function<UUID, Predicate<AbstractQuestProgression<?>>> readiness;

    /**
     * @param stores    a hosted player's quest store, {@code null} for another.
     * @param readiness for a player, whether they can hand one of their running quests in now.
     */
    public TurnInMarkers(@Nonnull QuestTargets targets, @Nonnull Function<UUID, QuestStoreComponent> stores, @Nonnull Function<UUID, Predicate<AbstractQuestProgression<?>>> readiness) {
        this.targets = targets;
        this.stores = stores;
        this.readiness = readiness;
    }

    /**
     * Adds the status to OpenDialogues' markers and recomputes a player's markers when their quests,
     * or the inventory a delivery of theirs reads, change.
     * @return the shared turn-in status provider.
     */
    public static TurnInMarkers register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        CharacterMarkerProvider markers = OpenDialoguesPlugin.get().getCharacterMarkers();
        QuestProgressionService progression = services.getQuestProgressionService();
        TurnInMarkers turnIns = new TurnInMarkers(OpenQuestsPlugin.get().getQuestTargets(), services.getQuestPlayerStateService()::getQuestStore, TurnInReadiness::of);
        markers.addStatusProvider(turnIns);
        plugin.getEventRegistry().registerGlobal(PlayerQuestTargetsChangedEvent.class, event -> markers.invalidate(event.getPlayerId()));
        plugin.getEntityStoreRegistry().registerSystem(new TurnInInventoryRefresh(playerId -> TurnInReadiness.delivering(progression, playerId), markers::invalidate));
        return turnIns;
    }

    @Nonnull
    @Override
    public Map<String, CharacterMapStatus> statusesFor(@Nonnull UUID playerId) {
        QuestStoreComponent store = stores.apply(playerId);
        return store == null ? Map.of() : statuses(targets.runningFor(playerId, store.getQuestIds()), menu(playerId), readiness.apply(playerId));
    }

    /**
     * @param menu  the right-click entry of a running quest.
     * @param ready whether a running quest can be handed in now, which turns its icon golden.
     * @return one status per character a running quest leads to, on the compass if any such quest is tracked.
     */
    @Nonnull
    public static Map<String, CharacterMapStatus> statuses(@Nonnull List<QuestTargets.Running> running, @Nonnull Function<QuestTargets.Running, ContextMenuItem> menu, @Nonnull Predicate<AbstractQuestProgression<?>> ready) {
        Map<String, CharacterMapStatus> statuses = new HashMap<>();
        for (QuestTargets.Running quest : running) {
            if (!(quest.target() instanceof QuestTarget.Character character)) continue;
            statuses.merge(character.id(), status(quest, menu, ready), TurnInMarkers::merge);
        }
        return statuses;
    }

    @Nonnull
    @Override
    public Map<UUID, CharacterMapStatus> npcStatusesFor(@Nonnull UUID playerId) {
        QuestStoreComponent store = stores.apply(playerId);
        return store == null ? Map.of() : npcStatuses(targets.runningFor(playerId, store.getQuestIds()), menu(playerId), readiness.apply(playerId));
    }

    /**
     * @param menu  the right-click entry of a running quest.
     * @param ready whether a running quest can be handed in now, which turns its icon golden.
     * @return one status per NPC a running quest leads to alone, on the compass if any such quest is tracked.
     */
    @Nonnull
    public static Map<UUID, CharacterMapStatus> npcStatuses(@Nonnull List<QuestTargets.Running> running, @Nonnull Function<QuestTargets.Running, ContextMenuItem> menu, @Nonnull Predicate<AbstractQuestProgression<?>> ready) {
        Map<UUID, CharacterMapStatus> statuses = new HashMap<>();
        for (QuestTargets.Running quest : running) {
            if (!(quest.target() instanceof QuestTarget.Npc npc)) continue;
            statuses.merge(npc.npc(), status(quest, menu, ready), TurnInMarkers::merge);
        }
        return statuses;
    }

    @Nonnull
    private static CharacterMapStatus status(@Nonnull QuestTargets.Running quest, @Nonnull Function<QuestTargets.Running, ContextMenuItem> menu, @Nonnull Predicate<AbstractQuestProgression<?>> ready) {
        if (ready.test(quest.quest())) return new CharacterMapStatus(IMAGE, PRIORITY, quest.tracked(), List.of(menu.apply(quest)));
        return new CharacterMapStatus(PENDING_IMAGE, PENDING_PRIORITY, quest.tracked(), List.of(menu.apply(quest)));
    }

    /**
     * The targets whose turn-in mark is golden, so that other cues show exactly when the map does.
     */
    @Nonnull
    public static <K> Set<K> ready(@Nonnull Map<K, CharacterMapStatus> statuses) {
        Set<K> ready = new HashSet<>();
        statuses.forEach((target, status) -> {
            if (IMAGE.equals(status.image())) ready.add(target);
        });
        return ready;
    }

    @Nonnull
    private static CharacterMapStatus merge(@Nonnull CharacterMapStatus known, @Nonnull CharacterMapStatus added) {
        return CharacterMarkerRule.merge(List.of(known, added));
    }

    /**
     * Two steps of one group give the same entry, which the merge keeps once.
     */
    @Nonnull
    private Function<QuestTargets.Running, ContextMenuItem> menu(@Nonnull UUID playerId) {
        PlayerRef player = Universe.get().getPlayer(playerId);
        String language = player == null ? null : player.getLanguage();
        return quest -> QuestMapMenu.entry(targets.headOf(quest.quest()), language);
    }
}
