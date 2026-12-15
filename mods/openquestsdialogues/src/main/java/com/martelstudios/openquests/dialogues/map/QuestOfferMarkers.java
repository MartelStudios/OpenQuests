package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opendialogues.OpenDialoguesPlugin;
import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.characters.OpenDialogueCharacterAsset;
import com.martelstudios.opendialogues.characters.runtime.CharacterPositions;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.map.CharacterMapStatus;
import com.martelstudios.opendialogues.map.CharacterStatusProvider;
import com.martelstudios.opendialogues.routers.OpenDialogueRouterAsset;
import com.martelstudios.opendialogues.services.DialoguePreview;
import com.martelstudios.opendialogues.sessions.DialogueSource;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.assignments.AssignmentResult;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.assignments.QuestAssignmentService;
import com.martelstudios.openquests.dialogues.actions.OpenDialoguesAssignQuestAction;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Marks the NPCs whose next conversation would hand the player a quest with a "quest to give" icon,
 * for each player. An NPC out of the loaded world gets none, since its surroundings cannot be judged.
 */
public final class QuestOfferMarkers implements CharacterStatusProvider {

    /** Shipped under {@code Common/UI/WorldMap/MapMarkers/}. */
    public static final String IMAGE = "OpenQuestsDialogues/Available.png";

    /** Below {@link TurnInMarkers}: a quest to hand in matters more than one to take. */
    public static final int PRIORITY = 50;

    private static final CharacterMapStatus STATUS = new CharacterMapStatus(IMAGE, PRIORITY, false);

    private final DialoguePreview preview;
    private final QuestAssignmentService assignments;

    /** Whether each character's dialogues hold a quest anywhere, forgotten when dialogues reload. */
    private final Map<String, Boolean> givers = new ConcurrentHashMap<>();

    /**
     * @param assignments previews what each answer's assignment would hand the player.
     */
    public QuestOfferMarkers(@Nonnull DialoguePreview preview, @Nonnull QuestAssignmentService assignments) {
        this.preview = preview;
        this.assignments = assignments;
    }

    /**
     * Adds the status to OpenDialogues' markers, recomputed on the triggers they already listen to.
     * @return the shared offer status provider.
     */
    public static QuestOfferMarkers register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        QuestOfferMarkers markers = new QuestOfferMarkers(OpenDialoguesPlugin.get().getDialoguePreview(), services.getQuestAssignmentService());
        OpenDialoguesPlugin.get().getCharacterMarkers().addStatusProvider(markers);
        for (Class<?> assets : new Class<?>[]{OpenDialogueAsset.class, OpenDialogueRouterAsset.class, OpenDialogueCharacterAsset.class}) {
            plugin.getEventRegistry().register((Class) LoadedAssetsEvent.class, assets, event -> markers.givers.clear());
        }
        return markers;
    }

    @Nonnull
    @Override
    public Map<String, CharacterMapStatus> statusesFor(@Nonnull UUID playerId) {
        return Map.of();
    }

    @Nonnull
    @Override
    public Map<UUID, CharacterMapStatus> npcStatusesFor(@Nonnull UUID playerId) {
        PlayerRef player = Universe.get().getPlayer(playerId);
        Ref<EntityStore> ref = player == null ? null : player.getReference();
        if (ref == null || !ref.isValid() || !ref.getStore().isInThread()) return Map.of();

        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();
        // The occasion an answer brings; its giver changes neither its key nor the draw, so one serves every NPC
        Occasion use = Occasion.usedBy(player);
        if (use == null) return Map.of();

        ConditionContext context = ConditionContext.of(player, store.getComponent(ref, OpenDialoguesPlugin.get().getHistoryType()));
        Predicate<DialogueAction> offered = action -> action instanceof OpenDialoguesAssignQuestAction assign && hands(assign, use);
        return npcStatuses(OpenDialoguesPlugin.get().getCharacterPositions().positions(store).view(), this::gives, npc -> {
            Ref<EntityStore> entity = world.getEntityRef(npc);
            return entity != null && entity.isValid();
        }, (characterId, spot) -> preview.offers(context.withSource(new DialogueSource(spot.npc(), characterId, spot.name(), null)), offered));
    }

    /**
     * @param gives  whether a character's dialogues hold a quest anywhere, asked before anything else.
     * @param loaded whether an NPC stands in the loaded world, where its conversation can be judged.
     * @param offers whether talking to that NPC of that character now would hand a quest.
     * @return the status of each NPC whose next conversation hands a quest.
     */
    @Nonnull
    static Map<UUID, CharacterMapStatus> npcStatuses(@Nonnull Map<String, Collection<CharacterPositions.Spot>> spots, @Nonnull Predicate<String> gives, @Nonnull Predicate<UUID> loaded, @Nonnull BiPredicate<String, CharacterPositions.Spot> offers) {
        Map<UUID, CharacterMapStatus> statuses = new HashMap<>();
        spots.forEach((characterId, npcs) -> {
            if (!gives.test(characterId)) return;
            for (CharacterPositions.Spot spot : npcs) {
                if (loaded.test(spot.npc()) && offers.test(characterId, spot)) statuses.put(spot.npc(), STATUS);
            }
        });
        return statuses;
    }

    private boolean gives(@Nonnull String characterId) {
        return givers.computeIfAbsent(characterId, id -> preview.mayOffer(id, action -> action instanceof OpenDialoguesAssignQuestAction));
    }

    private boolean hands(@Nonnull OpenDialoguesAssignQuestAction assign, @Nonnull Occasion occasion) {
        OpenQuestAssignment assignment = OpenQuestAssignment.getAsset(assign.getAssignment());
        return assignment != null && assignments.previewOnDemand(assignment, occasion) == AssignmentResult.HANDED_OUT;
    }
}
