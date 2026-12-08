package com.martelstudios.openquests.livingworldquests;

import com.hypixel.hytale.server.core.event.events.BootEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.scopes.world.WorldQuestService;
import com.martelstudios.openquests.livingworldquests.assignments.ForecastEpisodes;
import com.martelstudios.openquests.livingworldquests.assignments.ForecastSourceFeature;
import com.martelstudios.openquests.livingworldquests.assignments.RunSourceFeature;
import com.martelstudios.openquests.livingworldquests.conditions.ConditionsFeature;
import com.martelstudios.openquests.livingworldquests.constraints.DuringRunFeature;
import com.martelstudios.openquests.livingworldquests.constraints.RunQuestEnder;
import com.martelstudios.openquests.livingworldquests.constraints.RunQuestGate;
import com.martelstudios.openquests.livingworldquests.editor.EditorFeature;
import com.martelstudios.openquests.livingworldquests.lwe.LweApiSource;
import com.martelstudios.openquests.livingworldquests.lwe.LweEventBridge;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.lwe.LweTranslator;
import com.martelstudios.openquests.livingworldquests.quests.EventTitles;
import com.martelstudios.openquests.livingworldquests.quests.LwePlayerMoments;
import com.martelstudios.openquests.livingworldquests.quests.playeraction.PlayerActionFeature;
import com.martelstudios.openquests.livingworldquests.quests.rewardspaid.RewardsPaidFeature;
import com.martelstudios.openquests.livingworldquests.quests.runended.RunEndedFeature;
import com.martelstudios.openquests.livingworldquests.quests.runjoined.RunJoinedFeature;
import com.martelstudios.openquests.livingworldquests.quests.runstep.RunStepFeature;
import com.martelstudios.openquests.livingworldquests.run.EndedRuns;
import com.martelstudios.openquests.livingworldquests.run.RunEndSettlement;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;
import com.martelstudios.openquests.livingworldquests.validation.LweReferenceValidator;
import com.martelstudios.openquests.livingworldquests.validation.RunQuestValidator;

import javax.annotation.Nonnull;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/** Composes the bridge after its required plugins have initialized. */
public final class LivingWorldQuestsPlugin extends JavaPlugin {

    // Give LWE several resume checks before reconciling quests that may still have a live run.
    private static final long BOOT_RECONCILE_DELAY_SECONDS = 15;

    private LweSource source;
    private RunEndSettlement settlement;
    private EventTitles titles;
    private LweReferenceValidator references;
    private LweEventBridge bridge;
    private Runnable scheduleBootReconcile;
    private RunSourceFeature runSource;
    private ForecastSourceFeature forecastSource;
    private DuringRunFeature duringRun;

    /** Gives Hytale ownership of the bridge's lifecycle and registrations. */
    public LivingWorldQuestsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        super.setup();

        var services = OpenQuestsServices.installed();
        var platform = services.getPlatform();
        var progression = services.getQuestProgressionService();
        var assignments = services.getQuestAssignmentService();
        var questStore = platform.components().questStore();
        var players = platform.players();
        var scheduler = platform.scheduler();
        Function<String, World> worlds = name -> Universe.get().getWorld(name);

        var translator = new LweTranslator();
        source = new LweApiSource(translator);
        var events = new RunEvents();
        settlement = new RunEndSettlement();
        bridge = new LweEventBridge(translator, events);
        titles = new EventTitles(source);
        references = new LweReferenceValidator(source, getLogger());
        var validator = new RunQuestValidator(getLogger());

        var moments = new LwePlayerMoments(players, questStore, progression, new RunQuestGate());
        var runEnded = new RunEndedFeature(moments);
        var runStep = new RunStepFeature(moments);
        var playerAction = new PlayerActionFeature(moments);
        var runJoined = new RunJoinedFeature(moments);
        var rewardsPaid = new RewardsPaidFeature(moments);
        var conditions = new ConditionsFeature(source);
        var editor = new EditorFeature(source);

        runSource = new RunSourceFeature(assignments, players, source, worlds);
        forecastSource = new ForecastSourceFeature(assignments, players, source, worlds, WorldQuestService::onThreadOf,
            new ForecastEpisodes(Clock.systemUTC()));
        var endedRuns = new EndedRuns(getDataDirectory().resolve("ended-runs.json"), Clock.systemUTC());
        endedRuns.load();
        var ender = new RunQuestEnder(progression, players, source, settlement, endedRuns,
            task -> services.getQuestSyncService().execute("Living World Events run quests", task));
        duringRun = new DuringRunFeature(ender, questStore);
        scheduleBootReconcile = () -> scheduler.schedule(() -> {
            duringRun.reconcileAfterBoot();
            runSource.catchUpOnline();
        }, BOOT_RECONCILE_DELAY_SECONDS, TimeUnit.SECONDS);

        var registry = getEventRegistry();
        runSource.registerCodec();
        runSource.subscribe(events);
        forecastSource.registerCodec();
        forecastSource.subscribe(events);
        events.subscribe(settlement);
        duringRun.registerCodec();
        registry.register(BootEvent.class, event -> validator.validate());

        runEnded.register(progression, settlement);
        runStep.register(progression, events);
        playerAction.register(progression, events);
        runJoined.register(progression, events);
        rewardsPaid.register(progression, events);
        titles.register(registry);
        conditions.register();
        editor.register(registry);
        references.register(registry);
    }

    @Override
    protected void start() {
        super.start();

        // LWE installs its API in setup. Check it at start, after codec registration and asset loading.
        if (!source.ready()) {
            getLogger().atWarning().log("Living World Events integration API version 1 is unavailable.");
            return;
        }

        titles.refresh();
        references.validateWhenReady();
        var registry = getEventRegistry();
        var assignments = OpenQuestsServices.installed().getQuestAssignmentService();
        runSource.registerArrivals(assignments);
        forecastSource.registerArrivals(assignments);
        duringRun.listen(settlement, registry);
        bridge.register(registry);
        registry.register(BootEvent.class, event -> scheduleBootReconcile.run());
    }
}
