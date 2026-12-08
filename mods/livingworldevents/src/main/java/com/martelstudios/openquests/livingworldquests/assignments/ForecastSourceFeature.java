package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.assignments.Arrival;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.QuestAssignmentService;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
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
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Offers forecast assignments to the players of the world whose outlook starts to match. */
public final class ForecastSourceFeature implements ForecastListener {

    private final QuestAssignmentService assignments;
    private final Players players;
    private final LweSource source;
    private final Function<String, World> worlds;
    private final BiConsumer<World, Runnable> worldThread;
    private final ForecastEpisodes episodes;

    /** Keeps world lookup and the world-thread hop injectable so offers can be tested without a universe. */
    public ForecastSourceFeature(QuestAssignmentService assignments, Players players, LweSource source,
                                 Function<String, World> worlds, BiConsumer<World, Runnable> worldThread,
                                 ForecastEpisodes episodes) {
        this.assignments = assignments;
        this.players = players;
        this.source = source;
        this.worlds = worlds;
        this.worldThread = worldThread;
        this.episodes = episodes;
    }

    /** Makes authored assignments decodable before the live event bridge starts. */
    public void registerCodec() {
        AssignmentSource.CODEC.register("LivingWorldQuestsForecastChanged", LivingWorldQuestsForecastChangedSource.class,
            LivingWorldQuestsForecastChangedSource.CODEC);
    }

    /** Hears outlook changes from the bridge. */
    public void subscribe(RunEvents events) {
        events.subscribe(this);
    }

    /** Hands a player entering a world the forecast episode already under way there. */
    public void registerArrivals(QuestAssignmentService assignments) {
        assignments.onArrival(LivingWorldQuestsForecastChangedSource.class, (source, arrival, offer) -> {
            World world = arrival.world();
            if (arrival.kind() != Arrival.Kind.ENTER_WORLD || world == null) return;

            // Forecasts are readable on the world thread only, and the holder may have moved on by then.
            worldThread.accept(world, () -> {
                Collection<Forecast> forecasts = this.source.forecast(world).values();
                players.update(arrival.playerId(), player -> {
                    for (var forecast : forecasts) {
                        episodes.keyOf(world.getName(), source.spec(), forecast)
                            .ifPresent(key -> offer.accept(Occasion.pushed(key).concerning(arrival.playerId(), player).in(world)));
                    }
                });
            });
        });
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
            players.update(playerId, player -> offer(change, world, playerId, player));
        }
    }

    private void offer(ForecastChange change, @Nullable World world, UUID playerId, EntityComponents player) {
        assignments.occur(LivingWorldQuestsForecastChangedSource.class, source -> {
            if (source.spec().test(change.previous())) return Optional.empty();

            return episodes.keyOf(change.world(), source.spec(), change.forecast()).map(key -> {
                var targeted = Occasion.pushed(key).concerning(playerId, player);
                return world == null ? targeted : targeted.in(world);
            });
        });
    }
}
