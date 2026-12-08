package com.martelstudios.openquests.core;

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
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.assignments.pick.AllPick;
import com.martelstudios.openquests.core.assignments.pick.AssignmentPick;
import com.martelstudios.openquests.core.assignments.pick.OnePick;
import com.martelstudios.openquests.core.assignments.scope.AssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.ChainAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.PlayerAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.TeamAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.UniverseAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.WorldAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.WorldsAssignmentScope;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.ConnectSource;
import com.martelstudios.openquests.core.assignments.source.EnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.OnDemandSource;
import com.martelstudios.openquests.core.assignments.source.ScheduleSource;
import com.martelstudios.openquests.core.chapters.OpenQuestChapter;
import com.martelstudios.openquests.core.chapters.OpenQuestChapterGroup;
import com.martelstudios.openquests.core.commands.QuestCommand;
import com.martelstudios.openquests.core.config.LegacyCore;
import com.martelstudios.openquests.core.config.OpenQuestsConfig;
import com.martelstudios.openquests.core.constraints.QuestConstraintValidator;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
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
 * The quest system itself: definitions as assets, per-instance runtime progression, scopes and
 * rewards. Ships no quest type of its own: {@code OpenQuestsPlugin} extends it with its own, and
 * any other plugin registers more through {@link OpenQuestsServices#installed()}.
 */
public class OpenQuestsCorePlugin extends JavaPlugin {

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

    public OpenQuestsCorePlugin(@Nonnull JavaPluginInit init) {
        super(init);
        // Before the config is read, since what it names under "Storage" is resolved through this
        QuestStorageProvider.CODEC.register(DiskQuestStorage.ID, DiskQuestStorageProvider.class, DiskQuestStorageProvider.CODEC);
        QuestStorageProvider.CODEC.register(JdbcQuestStorage.ID, JdbcQuestStorageProvider.class, JdbcQuestStorageProvider.CODEC);

        // Here, since the server reads every config before setup
        LegacyCore.carryOver(getDataDirectory());
        config = withConfig(OpenQuestsConfig.CODEC);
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

        Platform platform = new Platform(HytaleServer.get().getEventBus(), Clock.systemUTC(), HytaleServer.SCHEDULED_EXECUTOR, new ServerPlayers(), components, new TeamTypes() {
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

        AssignmentSource.CODEC.register(ConnectSource.TYPE, ConnectSource.class, ConnectSource.CODEC);
        AssignmentSource.CODEC.register(EnterWorldSource.TYPE, EnterWorldSource.class, EnterWorldSource.CODEC);
        AssignmentSource.CODEC.register(ScheduleSource.TYPE, ScheduleSource.class, ScheduleSource.CODEC);
        AssignmentSource.CODEC.register(OnDemandSource.TYPE, OnDemandSource.class, OnDemandSource.CODEC);
        AssignmentScope.CODEC.register(PlayerAssignmentScope.TYPE, PlayerAssignmentScope.class, PlayerAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(WorldAssignmentScope.TYPE, WorldAssignmentScope.class, WorldAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(WorldsAssignmentScope.TYPE, WorldsAssignmentScope.class, WorldsAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(UniverseAssignmentScope.TYPE, UniverseAssignmentScope.class, UniverseAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(TeamAssignmentScope.TYPE, TeamAssignmentScope.class, TeamAssignmentScope.CODEC);
        AssignmentScope.CODEC.register(ChainAssignmentScope.TYPE, ChainAssignmentScope.class, ChainAssignmentScope.CODEC);
        AssignmentPick.CODEC.register(AllPick.TYPE, AllPick.class, AllPick.CODEC);
        AssignmentPick.CODEC.register(OnePick.TYPE, OnePick.class, OnePick.CODEC);

        services.listen(getEventRegistry());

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

        HytaleServer.SCHEDULED_EXECUTOR.scheduleWithFixedDelay(() -> saveEverything(false), interval, interval, TimeUnit.MINUTES);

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
            if (assignment.getScope() instanceof WorldsAssignmentScope) groups.add(assignment.getId());
        }
        return groups;
    }

    @Override
    protected void shutdown() {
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
