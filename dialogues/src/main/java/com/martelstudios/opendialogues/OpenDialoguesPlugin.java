package com.martelstudios.opendialogues;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.builtin.asseteditor.event.AssetEditorFetchAutoCompleteDataEvent;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.ResourceType;
import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.events.RemoveWorldEvent;
import com.hypixel.hytale.server.core.universe.world.events.AddWorldEvent;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketFilter;
import com.hypixel.hytale.server.core.io.adapter.PlayerPacketWatcher;
import com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMapVisible;
import com.martelstudios.opendialogues.map.CharacterMarkerProvider;
import com.martelstudios.opendialogues.nameplates.TranslatedNameplate;
import com.martelstudios.opendialogues.nameplates.TranslatedNameplateRemoval;
import com.martelstudios.opendialogues.nameplates.TranslatedNameplateSystem;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems;
import com.martelstudios.opendialogues.characters.runtime.CharacterPositions;
import com.martelstudios.opendialogues.characters.runtime.CharacterPositionsAccess;
import com.hypixel.hytale.server.core.universe.resources.UniverseResourceType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.event.events.BootEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.util.Config;
import com.martelstudios.opendialogues.actions.impl.close.OpenDialoguesCloseAction;
import com.martelstudios.opendialogues.actions.impl.character.OpenDialoguesUseCharacterAction;
import com.martelstudios.opendialogues.actions.impl.command.OpenDialoguesCommandAction;
import com.martelstudios.opendialogues.actions.impl.effect.OpenDialoguesApplyEffectAction;
import com.martelstudios.opendialogues.actions.impl.shop.OpenDialoguesOpenBarterShopAction;
import com.martelstudios.opendialogues.actions.impl.inventory.OpenDialoguesConsumeInventoryAction;
import com.martelstudios.opendialogues.actions.impl.open.OpenDialoguesOpenAction;
import com.martelstudios.opendialogues.api.DialogueRegistry;
import com.martelstudios.opendialogues.characters.OpenDialogueCharacterAsset;
import com.martelstudios.opendialogues.characters.OpenDialogueCharacterDistributionAsset;
import com.martelstudios.opendialogues.characters.OpenDialogueTextListAsset;
import com.martelstudios.opendialogues.characters.CharacterAssets;
import com.martelstudios.opendialogues.characters.CharacterValidator;
import com.martelstudios.opendialogues.characters.events.CharacterEvent;
import com.martelstudios.opendialogues.characters.runtime.CharacterDeathAnnouncer;
import com.martelstudios.opendialogues.characters.runtime.CharacterDeathSystem;
import com.martelstudios.opendialogues.characters.runtime.CharacterHintSystem;
import com.martelstudios.opendialogues.characters.runtime.CharacterRemovalSystem;
import com.martelstudios.opendialogues.characters.runtime.CharacterScanSystem;
import com.martelstudios.opendialogues.characters.runtime.CharacterSpawnSystem;
import com.martelstudios.opendialogues.characters.runtime.CharacterVacancies;
import com.martelstudios.opendialogues.characters.runtime.CharacterVacancyListener;
import com.martelstudios.opendialogues.characters.runtime.CharacterWaitlist;
import com.martelstudios.opendialogues.characters.runtime.Waiter;
import com.martelstudios.opendialogues.characters.runtime.WorldRedraws;
import com.martelstudios.opendialogues.characters.runtime.CharacterService;
import com.martelstudios.opendialogues.characters.runtime.NpcEligibility;
import com.martelstudios.opendialogues.characters.runtime.CharacterSettings;
import com.martelstudios.opendialogues.dialogues.NothingToSay;
import com.martelstudios.opendialogues.characters.runtime.CharacterTalkSystem;
import com.martelstudios.opendialogues.characters.runtime.OpenDialoguesNPCIdentity;
import com.martelstudios.opendialogues.characters.runtime.UniqueCharacters;
import com.martelstudios.opendialogues.characters.runtime.ReleasedNpcs;
import com.martelstudios.opendialogues.characters.runtime.UniverseCharacters;
import com.martelstudios.opendialogues.characters.filters.impl.OpenDialoguesBiomeFilter;
import com.martelstudios.opendialogues.characters.filters.impl.OpenDialoguesGroupFilter;
import com.martelstudios.opendialogues.characters.filters.impl.OpenDialoguesNearCharacterFilter;
import com.martelstudios.opendialogues.characters.filters.impl.OpenDialoguesRoleFilter;
import com.martelstudios.opendialogues.characters.filters.impl.OpenDialoguesUnobstructedFilter;
import com.martelstudios.opendialogues.characters.filters.impl.OpenDialoguesWorldFilter;
import com.martelstudios.opendialogues.characters.filters.impl.OpenDialoguesZoneFilter;
import com.martelstudios.opendialogues.dialogues.traits.OpenDialoguesDialogueTrait;
import com.martelstudios.opendialogues.characters.traits.impl.OpenDialoguesEpithetTrait;
import com.martelstudios.opendialogues.characters.traits.impl.OpenDialoguesNameTrait;
import com.martelstudios.opendialogues.commands.AnswerCommand;
import com.martelstudios.opendialogues.commands.DialogueCommand;
import com.martelstudios.opendialogues.commands.characters.CharacterCommand;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.displays.DisplayRules;
import com.martelstudios.opendialogues.events.DialogueEvent;
import com.martelstudios.opendialogues.routers.OpenDialogueRouterAsset;
import com.martelstudios.opendialogues.routers.impl.sequence.OpenDialoguesSequenceSelector;
import com.martelstudios.opendialogues.routers.impl.weighted.OpenDialoguesWeightedSelector;
import com.martelstudios.opendialogues.history.DialogueHistory;
import com.martelstudios.opendialogues.history.DialogueHistoryRecorder;
import com.martelstudios.opendialogues.displays.impl.chat.ChatDisplay;
import com.martelstudios.opendialogues.displays.impl.page.DialogueCustomPage;
import com.martelstudios.opendialogues.displays.impl.page.PageDisplay;
import com.martelstudios.opendialogues.services.DialogueService;
import com.martelstudios.opendialogues.settings.DialogueSettings;
import com.martelstudios.opendialogues.settings.DialogueSettingsMigration;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opendialogues.triggers.BuilderActionOpenDialogue;
import com.martelstudios.opendialogues.triggers.OpenDialoguesOpenInteraction;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;


import com.martelstudios.opendialogues.conditions.impl.history.OpenDialoguesAnsweredCondition;
import com.martelstudios.opendialogues.conditions.impl.history.OpenDialoguesCooldownCondition;
import com.martelstudios.opendialogues.conditions.impl.history.OpenDialoguesOpenedAfterCondition;
import com.martelstudios.opendialogues.conditions.impl.time.OpenDialoguesPeriodCondition;
import com.martelstudios.opendialogues.conditions.impl.history.OpenDialoguesOpenedCondition;
import com.martelstudios.opendialogues.conditions.impl.items.OpenDialoguesHoldingCondition;
import com.martelstudios.opendialogues.conditions.impl.items.OpenDialoguesInventoryCondition;
import com.martelstudios.opendialogues.conditions.impl.world.OpenDialoguesNearBlockCondition;
import com.martelstudios.opendialogues.conditions.impl.world.OpenDialoguesNearNpcCondition;
import com.martelstudios.opendialogues.conditions.impl.permission.OpenDialoguesHasPermissionCondition;
import com.martelstudios.opendialogues.conditions.impl.logic.OpenDialoguesCompositeCondition;

import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.martelstudios.opendialogues.services.DialogueResolver;
import com.martelstudios.opendialogues.services.DialoguePreview;

import javax.annotation.Nonnull;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/**
 * Dialogues and their speakers as assets: written in the Asset Editor, opened by id and drawn by
 * whichever display they name.
 */
public class OpenDialoguesPlugin extends JavaPlugin {

    /** How long a released NPC is remembered for players who were offline when it let its character go. */
    public static final Duration RELEASED_NPC_RETENTION = Duration.ofDays(365);

    /**
     * Every world draws on its own thread, so each call asks that thread's generator.
     */
    private static final RandomGenerator THREAD_RANDOM = new RandomGenerator() {
        @Override
        public long nextLong() {
            return ThreadLocalRandom.current().nextLong();
        }
    };

    private static OpenDialoguesPlugin instance;

    private final DialogueRegistry registry = new DialogueRegistry();

    private final Config<DisplayRules> displayRules;

    private final Config<CharacterSettings> characterSettings;

    private DialogueService dialogueService;

    private CharacterService characterService;

    private ComponentType<EntityStore, DialogueHistory> historyType;

    private ComponentType<EntityStore, OpenDialoguesNPCIdentity> identityType;

    private ComponentType<EntityStore, TranslatedNameplate> translatedNameplateType;

    private ResourceType<EntityStore, UniqueCharacters> uniqueCharactersType;
    private UniverseResourceType<UniverseCharacters> universeCharactersType;
    private UniverseResourceType<ReleasedNpcs> releasedNpcsType;
    private volatile boolean releasedNpcsPruned;

    private DialogueHistoryRecorder historyRecorder;

    private CharacterPositionsAccess characterPositions;

    private CharacterMarkerProvider characterMarkers;

    private PacketFilter mapWatcher;

    private DialogueResolver resolver;
    private DialoguePreview dialoguePreview;

    /**
     * Until then packs are half loaded: a router's inline dialogues load before the pack's
     * dialogue folder, so a check would report targets that are only on their way.
     */
    private volatile boolean booted;

    public OpenDialoguesPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
        displayRules = withConfig("Displays", DisplayRules.CODEC);
        characterSettings = withConfig("Characters", CharacterSettings.CODEC);
    }

    public static OpenDialoguesPlugin get() {
        return instance;
    }

    @Override
    protected void setup() {
        super.setup();

        registry.registerAction(OpenDialoguesCloseAction.TYPE, OpenDialoguesCloseAction.class, OpenDialoguesCloseAction.CODEC);
        registry.registerAction(OpenDialoguesOpenAction.TYPE, OpenDialoguesOpenAction.class, OpenDialoguesOpenAction.CODEC);
        getCodecRegistry(Interaction.CODEC).register(OpenDialoguesOpenInteraction.TYPE, OpenDialoguesOpenInteraction.class, OpenDialoguesOpenInteraction.CODEC);
        NPCPlugin.get().registerCoreComponentType(BuilderActionOpenDialogue.TYPE, BuilderActionOpenDialogue::new);
        registry.registerAction(OpenDialoguesCommandAction.TYPE, OpenDialoguesCommandAction.class, OpenDialoguesCommandAction.CODEC);
        registry.registerAction(OpenDialoguesApplyEffectAction.TYPE, OpenDialoguesApplyEffectAction.class, OpenDialoguesApplyEffectAction.CODEC);
        registry.registerAction(OpenDialoguesConsumeInventoryAction.TYPE, OpenDialoguesConsumeInventoryAction.class, OpenDialoguesConsumeInventoryAction.CODEC);
        registry.registerAction(OpenDialoguesUseCharacterAction.TYPE, OpenDialoguesUseCharacterAction.class, OpenDialoguesUseCharacterAction.CODEC);
        registry.registerAction(OpenDialoguesOpenBarterShopAction.TYPE, OpenDialoguesOpenBarterShopAction.class, OpenDialoguesOpenBarterShopAction.CODEC);

        registry.registerCondition(OpenDialoguesCompositeCondition.TYPE, OpenDialoguesCompositeCondition.class, OpenDialoguesCompositeCondition.CODEC);
        registry.registerCondition(OpenDialoguesOpenedCondition.TYPE, OpenDialoguesOpenedCondition.class, OpenDialoguesOpenedCondition.CODEC);
        registry.registerCondition(OpenDialoguesAnsweredCondition.TYPE, OpenDialoguesAnsweredCondition.class, OpenDialoguesAnsweredCondition.CODEC);
        registry.registerCondition(OpenDialoguesCooldownCondition.TYPE, OpenDialoguesCooldownCondition.class, OpenDialoguesCooldownCondition.CODEC);
        registry.registerCondition(OpenDialoguesOpenedAfterCondition.TYPE, OpenDialoguesOpenedAfterCondition.class, OpenDialoguesOpenedAfterCondition.CODEC);
        registry.registerCondition(OpenDialoguesPeriodCondition.TYPE, OpenDialoguesPeriodCondition.class, OpenDialoguesPeriodCondition.CODEC);
        registry.registerCondition(OpenDialoguesHoldingCondition.TYPE, OpenDialoguesHoldingCondition.class, OpenDialoguesHoldingCondition.CODEC);
        registry.registerCondition(OpenDialoguesInventoryCondition.TYPE, OpenDialoguesInventoryCondition.class, OpenDialoguesInventoryCondition.CODEC);
        registry.registerCondition(OpenDialoguesNearNpcCondition.TYPE, OpenDialoguesNearNpcCondition.class, OpenDialoguesNearNpcCondition.CODEC);
        registry.registerCondition(OpenDialoguesNearBlockCondition.TYPE, OpenDialoguesNearBlockCondition.class, OpenDialoguesNearBlockCondition.CODEC);
        registry.registerCondition(OpenDialoguesHasPermissionCondition.TYPE, OpenDialoguesHasPermissionCondition.class, OpenDialoguesHasPermissionCondition.CODEC);

        registry.registerFilter(OpenDialoguesRoleFilter.TYPE, OpenDialoguesRoleFilter.class, OpenDialoguesRoleFilter.CODEC);
        registry.registerFilter(OpenDialoguesGroupFilter.TYPE, OpenDialoguesGroupFilter.class, OpenDialoguesGroupFilter.CODEC);
        registry.registerFilter(OpenDialoguesWorldFilter.TYPE, OpenDialoguesWorldFilter.class, OpenDialoguesWorldFilter.CODEC);
        registry.registerFilter(OpenDialoguesZoneFilter.TYPE, OpenDialoguesZoneFilter.class, OpenDialoguesZoneFilter.CODEC);
        registry.registerFilter(OpenDialoguesBiomeFilter.TYPE, OpenDialoguesBiomeFilter.class, OpenDialoguesBiomeFilter.CODEC);
        registry.registerFilter(OpenDialoguesUnobstructedFilter.TYPE, OpenDialoguesUnobstructedFilter.class, OpenDialoguesUnobstructedFilter.CODEC);
        registry.registerFilter(OpenDialoguesNearCharacterFilter.TYPE, OpenDialoguesNearCharacterFilter.class, OpenDialoguesNearCharacterFilter.CODEC);

        registry.registerTrait(OpenDialoguesDialogueTrait.TYPE, OpenDialoguesDialogueTrait.class, OpenDialoguesDialogueTrait.CODEC);
        registry.registerTrait(OpenDialoguesNameTrait.TYPE, OpenDialoguesNameTrait.class, OpenDialoguesNameTrait.CODEC);
        registry.registerTrait(OpenDialoguesEpithetTrait.TYPE, OpenDialoguesEpithetTrait.class, OpenDialoguesEpithetTrait.CODEC);

        registry.registerSelector(OpenDialoguesSequenceSelector.TYPE, OpenDialoguesSequenceSelector.class, OpenDialoguesSequenceSelector.CODEC);
        registry.registerSelector(OpenDialoguesWeightedSelector.TYPE, OpenDialoguesWeightedSelector.class, OpenDialoguesWeightedSelector.CODEC);

        historyType = getEntityStoreRegistry().registerComponent(DialogueHistory.class, "OpenDialoguesHistory", DialogueHistory.CODEC);
        historyRecorder = new DialogueHistoryRecorder(historyType);
        identityType = getEntityStoreRegistry().registerComponent(OpenDialoguesNPCIdentity.class, "OpenDialoguesNPCIdentity", OpenDialoguesNPCIdentity.CODEC);
        translatedNameplateType = getEntityStoreRegistry().registerComponent(TranslatedNameplate.class, "OpenDialoguesTranslatedNameplate", TranslatedNameplate.CODEC);
        getEntityStoreRegistry().registerSystem(new TranslatedNameplateSystem(EntityTrackerSystems.Visible.getComponentType(), translatedNameplateType));
        getEntityStoreRegistry().registerSystem(new TranslatedNameplateRemoval(EntityTrackerSystems.Visible.getComponentType(), translatedNameplateType));
        uniqueCharactersType = getEntityStoreRegistry().registerResource(UniqueCharacters.class, "OpenDialoguesUniqueCharacters", UniqueCharacters.CODEC);
        universeCharactersType = Universe.registerResource(UniverseCharacters.class, "OpenDialoguesUniqueCharacters", UniverseCharacters.CODEC);
        releasedNpcsType = Universe.registerResource(ReleasedNpcs.class, "OpenDialoguesReleasedNpcs", ReleasedNpcs.CODEC);
        CharacterAssets characterAssets = CharacterAssets.live();
        characterService = new CharacterService(characterAssets, NpcEligibility::of, HytaleServer.get().getEventBus(), THREAD_RANDOM, (message, error) -> getLogger().atWarning().withCause(error).log("%s", message), identityType, uniqueCharactersType, this::universeCharacters, this::releasedNpcs);
        ResourceType<EntityStore, CharacterPositions> positionsType = getEntityStoreRegistry().registerResource(CharacterPositions.class, "OpenDialoguesCharacterPositions", CharacterPositions.CODEC);
        CharacterPositionsAccess positions = characterPositions = new CharacterPositionsAccess(positionsType, characterService);
        characterMarkers = new CharacterMarkerProvider(positions, player -> historyRecorder.history(player), characterAssets::character);
        getEntityStoreRegistry().registerSystem(new CharacterScanSystem(characterSettings::get, characterService, positions));
        CharacterWaitlist<Waiter> waitlist = new CharacterWaitlist<>();
        getEntityStoreRegistry().registerSystem(new CharacterSpawnSystem(characterSettings::get, characterService, positions, waitlist, characterAssets));
        CharacterVacancyListener vacancies = new CharacterVacancyListener(characterAssets, new CharacterVacancies<>(waitlist, new WorldRedraws(characterSettings::get, characterService, characterAssets, positions)));
        getEventRegistry().registerGlobal(CharacterEvent.Released.class, vacancies::onReleased);
        getEventRegistry().registerGlobal(RemoveWorldEvent.class, event -> waitlist.forgetIf(waiter -> waiter.world() == event.getWorld()));
        characterService.onUnanswered(NothingToSay::open);
        getEntityStoreRegistry().registerSystem(new CharacterTalkSystem(characterService, identityType));
        getEntityStoreRegistry().registerSystem(new CharacterHintSystem(characterService, identityType));
        getEntityStoreRegistry().registerSystem(new CharacterDeathSystem(characterService, identityType));
        getEntityStoreRegistry().registerSystem(new CharacterRemovalSystem(characterService, identityType));
        resolver = new DialogueResolver(OpenDialogueAsset::getDialogue, OpenDialogueRouterAsset::getRouter, THREAD_RANDOM);
        dialoguePreview = new DialoguePreview(resolver, OpenDialogueCharacterAsset::getCharacter);
        dialogueService = new DialogueService(registry, displayRules::get, ChatDisplay.ID, resolver, player -> ConditionContext.of(player, historyRecorder.history(player)), HytaleServer.get().getEventBus(), OpenDialogueCharacterAsset::getCharacter);
        registry.registerDisplay(ChatDisplay.ID, new ChatDisplay());
        registry.registerDisplay(PageDisplay.ID, new PageDisplay(dialogueService, DialogueCustomPage::new));
        if (DialogueSettingsMigration.migrate(displayRules.get(), OpenSettings.get()) | displayRules.get().orderByIndex()) displayRules.save();
        DialogueSettings.declare(OpenSettings.get(), Options.of(() -> List.copyOf(registry.getDisplayIds()), id -> null), displayRules);

        getAssetRegistry().register(HytaleAssetStore.builder(OpenDialogueAsset.class, new DefaultAssetMap<>())
                                                    .setPath("OpenDialogues/Dialogues/")
                                                    .setCodec(OpenDialogueAsset.CODEC)
                                                    .setKeyFunction(OpenDialogueAsset::getId)
                                                    .loadsAfter(Item.class, EntityEffect.class)
                                                    .build());
        getAssetRegistry().register(HytaleAssetStore.builder(OpenDialogueRouterAsset.class, new DefaultAssetMap<>())
                                                    .setPath("OpenDialogues/Routers/")
                                                    .setCodec(OpenDialogueRouterAsset.CODEC)
                                                    .setKeyFunction(OpenDialogueRouterAsset::getId)
                                                    .loadsAfter(Item.class, EntityEffect.class)
                                                    .build());
        getAssetRegistry().register(HytaleAssetStore.builder(OpenDialogueTextListAsset.class, new DefaultAssetMap<>())
                                                    .setPath("OpenDialogues/TextLists/")
                                                    .setCodec(OpenDialogueTextListAsset.CODEC)
                                                    .setKeyFunction(OpenDialogueTextListAsset::getId)
                                                    .build());
        getAssetRegistry().register(HytaleAssetStore.builder(OpenDialogueCharacterAsset.class, new DefaultAssetMap<>())
                                                    .setPath("OpenDialogues/Characters/")
                                                    .setCodec(OpenDialogueCharacterAsset.CODEC)
                                                    .setKeyFunction(OpenDialogueCharacterAsset::getId)
                                                    .loadsAfter(Item.class, EntityEffect.class)
                                                    .build());
        getAssetRegistry().register(HytaleAssetStore.builder(OpenDialogueCharacterDistributionAsset.class, new DefaultAssetMap<>())
                                                    .setPath("OpenDialogues/CharacterDistributions/")
                                                    .setCodec(OpenDialogueCharacterDistributionAsset.CODEC)
                                                    .setKeyFunction(OpenDialogueCharacterDistributionAsset::getId)
                                                    .build());

        onLoaded(OpenDialogueAsset.class, this::validateRouters);
        onLoaded(OpenDialogueAsset.class, this::validateAnswers);
        onLoaded(OpenDialogueRouterAsset.class, this::validateRouters);
        onLoaded(OpenDialogueCharacterAsset.class, this::validateRouters);
        onLoaded(OpenDialogueCharacterAsset.class, this::validateAnswers);
        onLoaded(OpenDialogueCharacterAsset.class, this::validateCharacters);
        onLoaded(OpenDialogueCharacterAsset.class, () -> characterService.forgetFailures());
        onLoaded(OpenDialogueCharacterDistributionAsset.class, this::validateCharacters);
        getEventRegistry().register(BootEvent.class, event -> {
            booted = true;
            validateRouters();
            validateAnswers();
            validateCharacters();
        });

        getEventRegistry().registerGlobal(DialogueEvent.Opened.class, historyRecorder::onOpened);
        getEventRegistry().registerGlobal(DialogueEvent.Answered.class, historyRecorder::onAnswered);
        getEventRegistry().registerGlobal(CharacterEvent.Released.class, CharacterDeathAnnouncer::onReleased);
        getEventRegistry().registerGlobal(CharacterEvent.Released.class, event -> historyRecorder.forgetNpc(event.getUuid(), characterService::releasedAt));
        getEventRegistry().registerGlobal(PlayerConnectEvent.class, event -> historyRecorder.forgetReleased(event.getHolder(), characterService::releasedAt));
        getEventRegistry().registerGlobal(EventPriority.LAST, RemoveWorldEvent.class, characterService.worldClosing(world -> positions.npcs(world.getEntityStore().getStore()))::onRemoveWorld);

        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> dialogueService.forget(event.getPlayerRef()));
        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> characterMarkers.forget(event.getPlayerRef().getUuid()));
        getEventRegistry().registerGlobal(DialogueEvent.Closed.class, event -> characterMarkers.invalidate(event.getPlayer().getUuid()));
        getEventRegistry().registerGlobal(CharacterEvent.Released.class, event -> positions.positions(event.getNpc().getStore()).forget(event.getUuid()));
        getEventRegistry().registerGlobal(AddWorldEvent.class, event -> event.getWorld().getWorldMapManager().addMarkerProvider(CharacterMarkerProvider.ID, characterMarkers));
        mapWatcher = PacketAdapters.registerInbound((PlayerPacketWatcher) (player, packet) -> {
            if (packet instanceof UpdateWorldMapVisible visible) characterMarkers.setMapOpen(player.getUuid(), visible.visible);
        });
        getEventRegistry().register(AssetEditorFetchAutoCompleteDataEvent.class, DialogueRegistry.DISPLAYS_DATA_SET, event -> suggest(event, registry.getDisplayIds()));
        getEventRegistry().register(AssetEditorFetchAutoCompleteDataEvent.class, DialogueRegistry.DIALOGUES_DATA_SET, event -> suggest(event, OpenDialogueAsset.getAssetStore().getAssetMap().getAssetMap().keySet()));

        getCommandRegistry().registerCommand(new DialogueCommand(dialogueService, registry, displayRules, historyRecorder));
        getCommandRegistry().registerCommand(new AnswerCommand("oda", dialogueService));
        getCommandRegistry().registerCommand(new CharacterCommand(characterService, characterSettings));
    }

    @Override
    protected void shutdown() {
        if (mapWatcher != null) PacketAdapters.deregisterInbound(mapWatcher);
        if (characterMarkers != null && Universe.get() != null) Universe.get().getWorlds().values().forEach(world -> world.getWorldMapManager().getMarkerProviders().remove(CharacterMarkerProvider.ID, characterMarkers));
        super.shutdown();
    }

    /**
     * The event is keyed by asset class, which its generic signature cannot express to the registry.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void onLoaded(@Nonnull Class<?> assetClass, @Nonnull Runnable action) {
        getEventRegistry().register((Class) LoadedAssetsEvent.class, assetClass, event -> action.run());
    }

    /**
     * Either store may load or reload first, so every router is checked again against both.
     */
    private void validateRouters() {
        Map<String, String> errors = resolver.validate(OpenDialogueRouterAsset.getAssetStore().getAssetMap().getAssetMap().keySet());
        if (booted) errors.forEach((routerId, error) -> getLogger().atSevere().log("Router '%s' leads nowhere: %s", routerId, error));
        resolver.setInvalidRouters(errors.keySet());
    }

    /**
     * Only logged: a broken answer condition is still judged, as an unknown id never holds.
     */
    private void validateAnswers() {
        if (!booted) return;
        for (OpenDialogueAsset dialogue : OpenDialogueAsset.getAssetStore().getAssetMap().getAssetMap().values()) {
            String error = dialogue.findConditionError(OpenDialogueAsset::getDialogue);
            if (error != null) getLogger().atSevere().log("Dialogue '%s' has a broken answer condition: %s", dialogue.getId(), error);
            String characterError = dialogue.findCharacterError(OpenDialogueCharacterAsset::getCharacter);
            if (characterError != null) getLogger().atSevere().log("Dialogue '%s': %s", dialogue.getId(), characterError);
        }
    }

    /**
     * Only logged: a character leading nowhere still names its NPC, pressing F just opens nothing.
     */
    private void validateCharacters() {
        if (!booted) return;
        for (String problem : CharacterValidator.validate(CharacterAssets.live())) getLogger().atSevere().log("%s", problem);
    }

    private static void suggest(@Nonnull AssetEditorFetchAutoCompleteDataEvent event, @Nonnull Collection<String> ids) {
        String query = event.getQuery().toLowerCase(Locale.ROOT);
        event.setResults(ids.stream().filter(id -> id.toLowerCase(Locale.ROOT).contains(query)).sorted().toArray(String[]::new));
    }

    /**
     * @return where actions, conditions and displays are registered.
     */
    @Nonnull
    public DialogueRegistry getRegistry() {
        return registry;
    }

    @Nonnull
    public DialogueService getDialogueService() {
        return dialogueService;
    }

    /**
     * @return the persisted history of what each player opened and answered, for mods reading it
     * through their own component access, online or offline.
     */
    @Nonnull
    public ComponentType<EntityStore, DialogueHistory> getHistoryType() {
        return historyType;
    }

    /**
     * @return who each NPC became, saved on the NPC, for bridges finding a given NPC's character.
     */
    @Nonnull
    public ComponentType<EntityStore, OpenDialoguesNPCIdentity> getIdentityType() {
        return identityType;
    }

    /**
     * @return the nameplate shown to each viewer in their language, for any entity.
     */
    @Nonnull
    public ComponentType<EntityStore, TranslatedNameplate> getTranslatedNameplateType() {
        return translatedNameplateType;
    }

    /**
     * @return the unique characters each world gave away, saved with the world.
     */
    @Nonnull
    public ResourceType<EntityStore, UniqueCharacters> getUniqueCharactersType() {
        return uniqueCharactersType;
    }

    /**
     * Read from the universe each time, which loads its resources only after the plugins' setup;
     * every change is saved at once, a crash would otherwise hand a lost character out again.
     */
    @Nonnull
    private UniverseCharacters universeCharacters() {
        UniverseCharacters characters = Universe.get().getResource(universeCharactersType);
        characters.setOnChange(() -> Universe.get().flushResource(universeCharactersType));
        return characters;
    }

    /**
     * Read like {@link #universeCharacters()}; releases older than the retention are dropped on the
     * first read after the server starts. Kept long: a player away longer is never swept, and their
     * quests aimed at such an NPC no longer fail on load.
     */
    @Nonnull
    private ReleasedNpcs releasedNpcs() {
        ReleasedNpcs released = Universe.get().getResource(releasedNpcsType);
        released.setOnChange(() -> Universe.get().flushResource(releasedNpcsType));
        if (!releasedNpcsPruned) {
            releasedNpcsPruned = true;
            released.pruneBefore(Instant.now().minus(RELEASED_NPC_RETENTION));
        }
        return released;
    }

    /**
     * @return puts characters on the map, for mods adding a status or telling a player's markers changed.
     */
    @Nonnull
    public CharacterMarkerProvider getCharacterMarkers() {
        return characterMarkers;
    }

    /**
     * @return where each world's NPCs carrying a character stand, for bridges asking who is near.
     */
    @Nonnull
    public CharacterPositionsAccess getCharacterPositions() {
        return characterPositions;
    }

    /**
     * @return gives, applies and takes back NPC characters, for bridges and commands, on the world thread.
     */
    @Nonnull
    public CharacterService getCharacterService() {
        return characterService;
    }

    /**
     * @return foresees what pressing F on an NPC would offer, for bridges marking such NPCs.
     */
    @Nonnull
    public DialoguePreview getDialoguePreview() {
        return dialoguePreview;
    }
}
