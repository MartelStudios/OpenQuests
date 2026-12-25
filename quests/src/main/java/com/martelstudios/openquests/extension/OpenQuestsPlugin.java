package com.martelstudios.openquests.extension;

import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.modules.entitystats.asset.EntityStatType;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.asset.LoadAssetEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.plugin.PluginManager;
import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.server.core.util.Config;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.Platform;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.assignments.pick.OpenQuestsAllPick;
import com.martelstudios.openquests.core.assignments.pick.AssignmentPick;
import com.martelstudios.openquests.core.assignments.pick.OpenQuestsOnePick;
import com.martelstudios.openquests.core.assignments.scope.AssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsChainAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsPlayerAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsTeamAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsUniverseAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsWorldAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsWorldsAssignmentScope;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsEnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsOnDemandSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsScheduleSource;
import com.martelstudios.openquests.core.chapters.OpenQuestChapter;
import com.martelstudios.openquests.core.chapters.OpenQuestChapterGroup;
import com.martelstudios.openquests.core.commands.QuestCommand;
import com.martelstudios.openquests.core.config.LegacyCore;
import com.martelstudios.openquests.core.config.OpenQuestsConfig;
import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.openquests.extension.settings.QuestSettingsMigration;
import com.martelstudios.openquests.extension.themes.OpenQuestHudTheme;
import com.martelstudios.openquests.extension.themes.OpenQuestJournalTheme;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.openquests.core.constraints.QuestConstraintValidator;
import com.martelstudios.openquests.extension.visibility.VisibilityFeature;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestSecretValidator;
import com.martelstudios.openquests.core.models.OpenQuestCategory;
import com.martelstudios.openquests.core.models.QuestScope;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import com.martelstudios.openquests.core.persistence.QuestStorageException;
import com.martelstudios.openquests.core.persistence.QuestStorageProvider;
import com.martelstudios.openquests.core.persistence.disk.DiskQuestStorage;
import com.martelstudios.openquests.core.persistence.disk.DiskQuestStorageProvider;
import com.martelstudios.openquests.core.persistence.jdbc.JdbcQuestStorage;
import com.martelstudios.openquests.core.persistence.jdbc.JdbcQuestStorageProvider;
import com.martelstudios.openquests.core.persistence.migration.V6Migration;
import com.martelstudios.openquests.core.rewards.stores.PendingRewardStoreComponent;
import com.martelstudios.openquests.core.scopes.team.TeamQuestScope;
import com.martelstudios.openquests.core.scopes.universe.UniverseQuestScope;
import com.martelstudios.openquests.core.scopes.world.WorldQuestScope;
import com.martelstudios.openquests.core.scopes.world.WorldsQuestScope;
import com.martelstudios.openquests.core.stores.PlayerComponentTypes;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.teams.OpenQuestTeamType;
import com.martelstudios.openquests.core.teams.TeamTypes;
import com.martelstudios.openquests.core.utils.ServerPlayers;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.martelstudios.openquests.extension.assign.OpenQuestsAssignInteraction;
import com.martelstudios.openquests.extension.constraints.condition.ConditionConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.death.DeathConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.location.LocationConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.players.PlayersConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.repeat.RepeatConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.time.TimeConstraintsFeature;
import com.martelstudios.openquests.extension.feedback.FeedbackFeature;
import com.martelstudios.openquests.extension.hud.HudFeature;
import com.martelstudios.openquests.extension.journal.JournalFeature;
import com.martelstudios.openquests.extension.listener.ListenerFeature;
import com.martelstudios.openquests.extension.quests.breakblock.BreakBlockFeature;
import com.martelstudios.openquests.extension.quests.composite.CompositeFeature;
import com.martelstudios.openquests.extension.quests.castspell.CastSpellFeature;
import com.martelstudios.openquests.extension.quests.consumeitem.ConsumeItemFeature;
import com.martelstudios.openquests.extension.quests.craft.CraftFeature;
import com.martelstudios.openquests.extension.quests.dropitem.DropItemFeature;
import com.martelstudios.openquests.extension.quests.enterworld.EnterWorldFeature;
import com.martelstudios.openquests.extension.quests.gather.GatherFeature;
import com.martelstudios.openquests.extension.quests.interactivelypickup.InteractivelyPickupFeature;
import com.martelstudios.openquests.extension.quests.hit.HitFeature;
import com.martelstudios.openquests.extension.quests.kill.KillFeature;
import com.martelstudios.openquests.extension.quests.loot.LootFeature;
import com.martelstudios.openquests.extension.quests.movement.MovementFeature;
import com.martelstudios.openquests.extension.quests.playertick.PlayerTickFeature;
import com.martelstudios.openquests.extension.quests.wait.WaitFeature;
import com.martelstudios.openquests.extension.quests.stat.LoseStatFeature;
import com.martelstudios.openquests.extension.quests.noop.NoOpFeature;
import com.martelstudios.openquests.extension.quests.pickupitem.PickupItemFeature;
import com.martelstudios.openquests.extension.quests.openpage.OpenPageFeature;
import com.martelstudios.openquests.extension.quests.placeblock.PlaceBlockFeature;
import com.martelstudios.openquests.extension.quests.quantity.QuantityFeature;
import com.martelstudios.openquests.extension.quests.queststate.QuestStateFeature;
import com.martelstudios.openquests.extension.quests.reachlocation.ReachLocationFeature;
import com.martelstudios.openquests.extension.quests.reachvalue.ReachValueFeature;
import com.martelstudios.openquests.extension.quests.triggervolume.TriggerVolumeFeature;
import com.martelstudios.openquests.extension.quests.useblock.UseBlockFeature;
import com.martelstudios.openquests.extension.quests.useentity.UseEntityFeature;
import com.martelstudios.openquests.extension.rewards.choice.ChoiceRewardFeature;
import com.martelstudios.openquests.extension.rewards.command.CommandRewardFeature;
import com.martelstudios.openquests.extension.rewards.droplist.DroplistRewardFeature;
import com.martelstudios.openquests.extension.rewards.effect.EffectRewardFeature;
import com.martelstudios.openquests.extension.rewards.grantquest.GrantQuestRewardFeature;
import com.martelstudios.openquests.extension.rewards.item.ItemRewardFeature;
import com.martelstudios.openquests.extension.rewards.random.RandomRewardFeature;
import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.extension.themes.ThemesFeature;
import com.martelstudios.openquests.extension.track.QuestTrackService;
import com.martelstudios.openquests.extension.map.MapFeature;
import com.martelstudios.openquests.extension.map.QuestTargets;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * OpenQuests: the quest system (definitions as assets, per-instance runtime progression, scopes
 * and rewards), then the quest and reward types it ships. Each feature registers itself, so this
 * class only lists them, which is also the shape another plugin should copy to add its own.
 */
public class OpenQuestsPlugin extends JavaPlugin {

    /**
     * Names a config file outside the plugin data directory. The system property wins over the
     * environment variable, and either replaces {@code config.json} whole.
     */
    private static final String CONFIG_PATH_PROPERTY = "openquests.config";

    private static final String CONFIG_PATH_ENVIRONMENT = "OPENQUESTS_CONFIG";

    private final Config<OpenQuestsConfig> config;

    private OpenQuestsConfig settings;

    private QuestStorage questStorage;
    private OpenQuestsServices services;

    private boolean savedKeysMigrated;

    private static OpenQuestsPlugin instance;

    private QuestTrackService tracks;

    private MapFeature map;
    private Runnable removeJournalTab;

    private QuestThemes themes;

    public OpenQuestsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        // Before the config is read, since what it names under "Storage" is resolved through this
        QuestStorageProvider.CODEC.register(DiskQuestStorage.ID, DiskQuestStorageProvider.class, DiskQuestStorageProvider.CODEC);
        QuestStorageProvider.CODEC.register(JdbcQuestStorage.ID, JdbcQuestStorageProvider.class, JdbcQuestStorageProvider.CODEC);

        // Here, since the server reads every config before setup
        LegacyCore.carryOver(getDataDirectory());
        config = withConfig(OpenQuestsConfig.CODEC);
        instance = this;
    }

    /**
     * @return the loaded plugin, for mods reaching its services.
     */
    public static OpenQuestsPlugin get() {
        return instance;
    }

    /**
     * @return which quests each player tracks, for mods drawing them.
     */
    @Nonnull
    public QuestTrackService getTrackService() {
        return tracks;
    }

    /**
     * @return where each player's running quests lead, for mods showing it.
     */
    @Nonnull
    public QuestTargets getQuestTargets() {
        return map.targets();
    }

    /**
     * @return the journal and HUD displays and the themes they are drawn with, for mods adding a display.
     */
    @Nonnull
    public QuestThemes getThemes() {
        return themes;
    }

    @Override
    protected void setup() {
        super.setup();
        LegacyCore.refuseBeside(PluginManager.get().getPlugin(new PluginIdentifier("MartelStudios", "OpenQuestsCore")));

        settings = readSettings();

        getLogger().atInfo().log("Quest storage: %s", settings.getStorage());
        questStorage = settings.getStorage().create();
        questStorage.start();

        // Both indexes are rebuilt from the storage on connection and on world entry, so neither
        // is written to the entity files the server saves for us
        PlayerComponentTypes components = new PlayerComponentTypes(
            getEntityStoreRegistry().registerComponent(QuestStoreComponent.class, QuestStoreComponent::new),
            getEntityStoreRegistry().registerComponent(PendingRewardStoreComponent.class, PendingRewardStoreComponent::new));

        Platform platform = new Platform(HytaleServer.get().getEventBus(), Clock.systemUTC(), getTaskRegistry(), new ServerPlayers(), components, new TeamTypes() {
            @Override
            public OpenQuestTeamType get(@Nonnull String id) {
                return OpenQuestTeamType.getAsset(id);
            }

            @Nonnull
            @Override
            public Collection<OpenQuestTeamType> all() {
                // A copy, as a pack reload replaces the map while a caller walks it
                return List.copyOf(OpenQuestTeamType.getAssetStore().getAssetMap().getAssetMap().values());
            }
        });
        services = new OpenQuestsServices(questStorage, settings.getSyncSeconds(), Duration.ofHours(settings.getTeamInvitationHours()), platform);
        services.install();

        QuestScope.CODEC.register(WorldQuestScope.TYPE, WorldQuestScope.class, WorldQuestScope.CODEC);
        QuestScope.CODEC.register(WorldsQuestScope.TYPE, WorldsQuestScope.class, WorldsQuestScope.CODEC);
        QuestScope.CODEC.register(UniverseQuestScope.TYPE, UniverseQuestScope.class, UniverseQuestScope.CODEC);
        QuestScope.CODEC.register(TeamQuestScope.TYPE, TeamQuestScope.class, TeamQuestScope.CODEC);

        AssignmentSource.CODEC.register(OpenQuestsConnectSource.TYPE, OpenQuestsConnectSource.class, OpenQuestsConnectSource.CODEC);
        AssignmentSource.CODEC.register(OpenQuestsEnterWorldSource.TYPE, OpenQuestsEnterWorldSource.class, OpenQuestsEnterWorldSource.CODEC);
        AssignmentSource.CODEC.register(OpenQuestsScheduleSource.TYPE, OpenQuestsScheduleSource.class, OpenQuestsScheduleSource.CODEC);
        AssignmentSource.CODEC.register(OpenQuestsOnDemandSource.TYPE, OpenQuestsOnDemandSource.class, OpenQuestsOnDemandSource.CODEC);
        AssignmentScope.CODEC.register(OpenQuestsPlayerAssignmentScope.TYPE, OpenQuestsPlayerAssignmentScope.class, OpenQuestsPlayerAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(OpenQuestsWorldAssignmentScope.TYPE, OpenQuestsWorldAssignmentScope.class, OpenQuestsWorldAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(OpenQuestsWorldsAssignmentScope.TYPE, OpenQuestsWorldsAssignmentScope.class, OpenQuestsWorldsAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(OpenQuestsUniverseAssignmentScope.TYPE, OpenQuestsUniverseAssignmentScope.class, OpenQuestsUniverseAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(OpenQuestsTeamAssignmentScope.TYPE, OpenQuestsTeamAssignmentScope.class, OpenQuestsTeamAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(OpenQuestsChainAssignmentScope.TYPE, OpenQuestsChainAssignmentScope.class, OpenQuestsChainAssignmentScope.CODEC);
        AssignmentPick.CODEC.register(OpenQuestsAllPick.TYPE, OpenQuestsAllPick.class, OpenQuestsAllPick.CODEC);
        AssignmentPick.CODEC.register(OpenQuestsOnePick.TYPE, OpenQuestsOnePick.class, OpenQuestsOnePick.CODEC);

        services.listen(getEventRegistry());
        services.listenToAssets(getEventRegistry());

        getCommandRegistry().registerCommand(new QuestCommand(services));

        getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestCategory.class, new DefaultAssetMap<>())
                                                    .setPath("OpenQuests/Categories/")
                                                    .setCodec(OpenQuestCategory.CODEC)
                                                    .setKeyFunction(OpenQuestCategory::getId)
                                                    .build());

        getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestTeamType.class, new DefaultAssetMap<>())
                                                    .setPath("OpenQuests/TeamTypes/")
                                                    .setCodec(OpenQuestTeamType.CODEC)
                                                    .setKeyFunction(OpenQuestTeamType::getId)
                                                    .build());

        // After the categories, items and stats, which the quests name and are checked against, even from the same pack
        getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestAsset.class, new DefaultAssetMap<>())
                                                    .setPath("OpenQuests/Quests/")
                                                    .setCodec(OpenQuestAsset.CODEC)
                                                    .setKeyFunction(OpenQuestAsset::getId)
                                                    .loadsAfter(OpenQuestCategory.class, Item.class, EntityStatType.class)
                                                    .build());

        // After the quests and the team types, which the assignments name and are checked against
        getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestAssignment.class, new DefaultAssetMap<>())
                                                    .setPath("OpenQuests/Assignments/")
                                                    .setCodec(OpenQuestAssignment.CODEC)
                                                    .setKeyFunction(OpenQuestAssignment::getId)
                                                    .loadsAfter(OpenQuestAsset.class, OpenQuestTeamType.class)
                                                    .build());

        getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestChapterGroup.class, new DefaultAssetMap<>())
                                                    .setPath("OpenQuests/ChapterGroups/")
                                                    .setCodec(OpenQuestChapterGroup.CODEC)
                                                    .setKeyFunction(OpenQuestChapterGroup::getId)
                                                    .build());

        // After the quests and the groups, which the chapters name and are checked against
        getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestChapter.class, new DefaultAssetMap<>())
                                                    .setPath("OpenQuests/Chapters/")
                                                    .setCodec(OpenQuestChapter.CODEC)
                                                    .setKeyFunction(OpenQuestChapter::getId)
                                                    .loadsAfter(OpenQuestAsset.class, OpenQuestChapterGroup.class)
                                                    .build());

        getEventRegistry().registerGlobal(LoadAssetEvent.PRIORITY_LOAD_LATE, LoadAssetEvent.class, QuestConstraintValidator::handleLoadAsset);
        getEventRegistry().registerGlobal(LoadAssetEvent.PRIORITY_LOAD_LATE, LoadAssetEvent.class, QuestSecretValidator::handleLoadAsset);
        // Worlds start before this plugin does, so the saved keys are rewritten as soon as the assignments load
        getEventRegistry().registerGlobal(LoadAssetEvent.PRIORITY_LOAD_LATE, LoadAssetEvent.class, event -> {
            try {
                migrateSavedKeys();
            } catch (RuntimeException e) {
                // The dispatcher only logs a throw: failing the event is what stops the boot
                getLogger().atSevere().withCause(e).log("The v6 save migration failed");
                event.failed(true, "OpenQuests could not migrate its saves to v6: " + e.getMessage());
            }
        });

        // Before the features reading them: what OpenQuests 5 kept itself now lives in OpenSettings
        QuestSettingsMigration.migrateServer(getDataDirectory(), OpenSettings.get());
        themes = ThemesFeature.register(this, services);
        QuestSettings.declare(OpenSettings.get(), Options.of(() -> List.copyOf(OpenQuestJournalTheme.getAssetMap().getAssetMap().keySet()), id -> null),
                              Options.of(() -> List.copyOf(OpenQuestHudTheme.getAssetMap().getAssetMap().keySet()), id -> null));

        // Shared machinery, before the types that declare themselves to it
        ListenerFeature.register(this, services);
        tracks = new QuestTrackService(services.getQuestProgressionService(), services.getQuestPlayerStateService(), services.events());

        // Quests
        GatherFeature.register(this, services);
        InteractivelyPickupFeature.register(this, services);
        DropItemFeature.register(this, services);
        PickupItemFeature.register(this, services);
        ReachLocationFeature.register(this, services);
        EnterWorldFeature.register(this, services);
        OpenPageFeature.register(this, services);
        ReachValueFeature.register(this, services);
        TriggerVolumeFeature.register(this, services);
        CompositeFeature.register(this, services);
        HudFeature.register(this, services, tracks, themes);
        var journal = JournalFeature.register(this, services, tracks, themes, player -> map.isMapOpen(player));
        var menu = PluginManager.get().getPlugin(new PluginIdentifier("MartelStudios", "OpenMenu"));
        if (menu != null && menu.isEnabled()) removeJournalTab = JournalTab.register(journal);
        map = new MapFeature(this, services, tracks, themes);
        FeedbackFeature.register(this, services, themes);
        KillFeature.register(this, services);
        LootFeature.register(this, services);
        HitFeature.register(this, services);
        CraftFeature.register(this, services);
        UseBlockFeature.register(this, services);
        BreakBlockFeature.register(this, services);
        PlaceBlockFeature.register(this, services);
        ConsumeItemFeature.register(this, services);
        CastSpellFeature.register(this, services);
        UseEntityFeature.register(this, services);
        QuestStateFeature.register(this, services);
        MovementFeature.register(this, services);
        WaitFeature.register(this, services);
        PlayerTickFeature.register(this, services);
        LoseStatFeature.register(this, services);
        QuantityFeature.register(this, services);
        NoOpFeature.register(this, services);

        // Rewards
        ItemRewardFeature.register(this, services);
        GrantQuestRewardFeature.register(this, services);
        CommandRewardFeature.register(this, services);
        RandomRewardFeature.register(this, services);
        ChoiceRewardFeature.register(this, services);
        EffectRewardFeature.register(this, services);
        DroplistRewardFeature.register(this, services);

        // Items handing quests out
        getCodecRegistry(Interaction.CODEC).register(OpenQuestsAssignInteraction.TYPE, OpenQuestsAssignInteraction.class, OpenQuestsAssignInteraction.CODEC);

        // Constraints
        TimeConstraintsFeature.register(this, services);
        VisibilityFeature.register(this);
        LocationConstraintsFeature.register(this, services);
        ConditionConstraintsFeature.register(this, services);
        PlayersConstraintsFeature.register(this, services);
        DeathConstraintsFeature.register(this, services);
        RepeatConstraintsFeature.register(this, services);
    }

    @Override
    protected void start() {
        // Done already at asset load; run here only when that was skipped, a throw stopping the start
        if (migrateSavedKeys()) {
            getLogger().atWarning().log("The v6 save migration ran at start, not at asset load: worlds may have preloaded saved keys before it");
        }
        services.getUniverseQuestService().loadQuests();
        services.getWorldGroupIndex().preload(groupsOfAssignments());
        services.getQuestAssignmentService().start();

        long interval = settings.getSaveIntervalMinutes();

        getTaskRegistry().scheduleWithFixedDelay(() -> saveEverything(false), interval, interval, TimeUnit.MINUTES);

        services.getQuestSyncService().start();
    }

    /**
     * Once per process, after the assignments load and before anything reads a saved key.
     *
     * @return whether this call ran it, {@code false} when an earlier one had
     */
    private boolean migrateSavedKeys() {
        if (savedKeysMigrated) return false;
        V6Migration.run(questStorage, OpenQuestAssignment.getAssetMap().getAssetMap().values(), OpenQuestAssignment.refusedAsV5());
        savedKeysMigrated = true;
        return true;
    }

    /**
     * @return the groups of worlds the assignments gather, read back as the server starts.
     */
    @Nonnull
    private Set<String> groupsOfAssignments() {
        Set<String> groups = new HashSet<>();
        for (OpenQuestAssignment assignment : OpenQuestAssignment.getAssetMap().getAssetMap().values()) {
            if (assignment.getScope() instanceof OpenQuestsWorldsAssignmentScope) groups.add(assignment.getId());
        }
        return groups;
    }

    @Override
    protected void shutdown() {
        if (removeJournalTab != null) removeJournalTab.run();
        if (map != null) map.shutdown();

        saveEverything(true);

        // After the last pass, which hands the shared quests to the storage thread to write
        if (services != null) services.getQuestSyncService().stop();

        if (questStorage != null) questStorage.close();
    }

    /**
     * The quests first, then the indexes naming them: an index written before the quest it points
     * at would name one that is not there yet if the server stopped in between.
     */
    private void saveEverything(boolean force) {
        save("quests", () -> services.getQuestProgressionStore().saveAll());
        save("player records", () -> services.getQuestPlayerStateService().saveAllOnline(force));
        save("the quest indexes", () -> services.getScopeIndexes().flushAll());
    }

    /**
     * One step of the pass, on its own, so that a step that throws does not take the rest with it.
     */
    private void save(@Nonnull String what, @Nonnull Runnable step) {
        try {
            step.run();
        } catch (RuntimeException e) {
            getLogger().atWarning().withCause(e).log("Failed to save %s", what);
        }
    }

    /**
     * The config, from {@code config.json} unless something names another file. An override is
     * needed where the data directory is no place to leave one: the Gradle workspace re-links it
     * on every {@code runAllMods}, and a password has no business in the mods directory.
     */
    @Nonnull
    private OpenQuestsConfig readSettings() {
        String override = System.getProperty(CONFIG_PATH_PROPERTY);
        if (override == null || override.isBlank()) override = System.getenv(CONFIG_PATH_ENVIRONMENT);

        if (override == null || override.isBlank()) {
            writeDefaultConfig();
            return config.get();
        }

        Path path = Paths.get(override).toAbsolutePath();
        try {
            OpenQuestsConfig read = RawJsonReader.readSync(path, OpenQuestsConfig.CODEC, getLogger());
            if (read == null) throw new IOException("the file is empty");

            getLogger().atInfo().log("Quest config read from %s", path);
            return read;
        } catch (IOException e) {
            // A server told to use a database and quietly given files looks fine until it restarts
            throw new QuestStorageException("Failed to read the quest config at " + path, e);
        }
    }

    /**
     * Writes the defaults out the first time, so a server owner has the shape of the file in front
     * of them rather than a page of documentation.
     */
    private void writeDefaultConfig() {
        if (Files.exists(getDataDirectory().resolve("config.json"))) return;

        config.save();
    }
}
