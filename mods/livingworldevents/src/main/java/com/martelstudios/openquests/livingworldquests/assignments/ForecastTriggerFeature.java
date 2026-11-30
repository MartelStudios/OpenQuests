package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.event.IEventRegistry;
import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.QuestAssignmentService;
import com.martelstudios.openquests.core.assignments.trigger.AssignmentTrigger;
import com.martelstudios.openquests.core.scopes.world.WorldQuestService;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastChange;
import com.martelstudios.openquests.livingworldquests.run.ForecastListener;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/** Offers forecast assignments to the players of the world whose outlook starts to match. */
public final class ForecastTriggerFeature implements ForecastListener {

    private final QuestAssignmentService assignments;
    private final Players players;
    private final LweSource source;
    private final Function<String, World> worlds;
    private final ForecastEpisodes episodes;

    /** Keeps world lookup injectable so offers can be tested without a universe. */
    public ForecastTriggerFeature(QuestAssignmentService assignments, Players players, LweSource source,
                                  Function<String, World> worlds, ForecastEpisodes episodes) {
        this.assignments = assignments;
        this.players = players;
        this.source = source;
        this.worlds = worlds;
        this.episodes = episodes;
    }

    /** Makes authored assignments decodable before the live event bridge starts. */
    public void registerCodec() {
        AssignmentTrigger.CODEC.register("LivingWorldQuestsForecastChanged", LivingWorldQuestsForecastChangedTrigger.class,
            LivingWorldQuestsForecastChangedTrigger.CODEC);
    }

    /** Hears outlook changes from the bridge. */
    public void subscribe(RunEvents events) {
        events.subscribe(this);
    }

    /** Reaches players entering a world while a matching forecast holds. */
    public void listenForArrivals(IEventRegistry registry) {
        registry.registerGlobal(EventPriority.LATE, AddPlayerToWorldEvent.class, this::onArrival);
    }

    /** Runs on the world thread inside LWE's tick, so the offers themselves are deferred per player. */
    @Override
    public void onForecastChange(ForecastChange change) {
        episodes.observe(change.world(), change.forecast());
        World world = worlds.apply(change.world());
        if (world == null) return;

        offerChange(change, world, world.getPlayerRefs().stream().map(PlayerRef::getUuid).toList());
    }

    void offerChange(ForecastChange change, @Nullable World world, Collection<UUID> present) {
        for (UUID playerId : present) {
            players.update(playerId, player -> offer(change.world(), world, playerId, player, change.forecast(),
                trigger -> !trigger.spec().test(change.previous())));
        }
    }

    private void onArrival(AddPlayerToWorldEvent event) {
        var playerRef = event.getHolder().getComponent(PlayerRef.getComponentType());
        if (playerRef == null) return;

        World world = event.getWorld();
        UUID playerId = playerRef.getUuid();
        // Forecasts are readable on the world thread only.
        WorldQuestService.onThreadOf(world, () -> {
            var forecasts = source.forecast(world).values();
            players.update(playerId, player -> offerCurrent(world.getName(), world, playerId, player, forecasts));
        });
    }

    void offerCurrent(String worldName, @Nullable World world, UUID playerId, EntityComponents player,
                      Collection<Forecast> forecasts) {
        for (var forecast : forecasts) offer(worldName, world, playerId, player, forecast, trigger -> true);
    }

    private void offer(String worldName, @Nullable World world, UUID playerId, EntityComponents player, Forecast forecast,
                       Predicate<LivingWorldQuestsForecastChangedTrigger> accepts) {
        assignments.occur(LivingWorldQuestsForecastChangedTrigger.class, trigger -> {
            if (!accepts.test(trigger)) return Optional.empty();

            return episodes.keyOf(worldName, trigger.spec(), forecast).map(key -> {
                var targeted = Occasion.pushed(key).concerning(playerId, player);
                return world == null ? targeted : targeted.in(world);
            });
        });
    }
}
