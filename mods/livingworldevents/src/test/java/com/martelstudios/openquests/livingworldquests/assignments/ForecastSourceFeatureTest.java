package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.component.ComponentRegistry;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.assignments.Arrival;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.livingworldquests.FakeLweSource;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastChange;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastSourceFeatureTest {

    private static final String CALLED_ONLY = "{\"Event\":\"blood_moon\",\"Kinds\":[\"Called\"]}";

    private final UUID player = UUID.randomUUID();
    private final UUID arriving = UUID.randomUUID();
    private final EntityComponents components = EntityComponents.of(new ComponentRegistry<EntityStore>().newHolder());
    private final MovingClock clock = new MovingClock();
    private final Forecast chance = forecast(ForecastKind.CHANCE, 0.25);
    private final Forecast called = forecast(ForecastKind.CALLED, 1);
    private final List<Runnable> worldThread = new ArrayList<>();

    @Test
    void startingToMatchOffersToPresentPlayers() throws IOException {
        var assignments = new RecordingAssignments(source("{\"Event\":\"blood_moon\",\"Kinds\":[\"Called\",\"Overdue\"]}"));

        feature(assignments, Map.of()).offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));

        assertEquals(1, assignments.offers.size());
        assertEquals(player, assignments.offers.getFirst().getPlayerId());
        assertSame(components, assignments.offers.getFirst().getPlayer());
        assertTrue(Occasion.pushedKey(assignments.offers.getFirst().keyFor(false)).isPresent());
    }

    @Test
    void stillMatchingOrNotMatchingOffersNothing() throws IOException {
        var assignments = new RecordingAssignments(source("{\"Event\":\"blood_moon\",\"MinChance\":0.2}"));
        var feature = feature(assignments, Map.of());

        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));
        feature.offerChange(new ForecastChange("Arena", forecast(ForecastKind.OFF, Double.NaN), called), null, List.of(player));

        assertTrue(assignments.offers.isEmpty());
    }

    @Test
    void enteringAWorldWithAMatchingForecastOffersIt() throws Exception {
        var assignments = new RecordingAssignments(source(CALLED_ONLY));
        feature(assignments, Map.of("blood_moon", called)).registerArrivals(assignments);
        var holder = EntityComponents.of(new ComponentRegistry<EntityStore>().newHolder());
        World arena = world("Arena");

        assignments.arrive(new Arrival(arriving, holder, arena, Arrival.Kind.ENTER_WORLD));
        assertTrue(assignments.offers.isEmpty());

        worldThread.forEach(Runnable::run);
        assertEquals(1, assignments.offers.size());
        assertEquals(arriving, assignments.offers.getFirst().getPlayerId());
        assertSame(components, assignments.offers.getFirst().getPlayer());
        assertSame(arena, assignments.offers.getFirst().getWorld());
    }

    @Test
    void forecastArrivalReusesTheEpisodeKey() throws Exception {
        var assignments = new RecordingAssignments(source(CALLED_ONLY));
        var feature = feature(assignments, Map.of("blood_moon", called, "horde", new Forecast("horde", ForecastKind.CALLED, 1, "")));
        feature.registerArrivals(assignments);

        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));
        clock.advance();
        assignments.arrive(new Arrival(arriving, components, world("Arena"), Arrival.Kind.ENTER_WORLD));
        worldThread.forEach(Runnable::run);

        // The recording keeps one record for every holder, so a repeated key is not handed out twice.
        assertEquals(2, assignments.attempts.size());
        assertEquals(assignments.attempts.get(0).getIdentity(), assignments.attempts.get(1).getIdentity());
        assertEquals(1, assignments.offers.size());
    }

    @Test
    void laterEpisodeOffersAgain() throws IOException {
        var assignments = new RecordingAssignments(source(CALLED_ONLY));
        var feature = feature(assignments, Map.of());

        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));
        feature.onForecastChange(new ForecastChange("Arena", chance, called));
        clock.advance();
        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));

        assertEquals(2, assignments.offers.stream().map(occasion -> occasion.keyFor(false)).distinct().count());
    }

    @Test
    void arrivalWithoutMatchingForecastOffersNothing() throws Exception {
        var assignments = new RecordingAssignments(source(CALLED_ONLY));
        feature(assignments, Map.of("blood_moon", chance)).registerArrivals(assignments);

        assignments.arrive(new Arrival(arriving, components, world("Arena"), Arrival.Kind.ENTER_WORLD));
        worldThread.forEach(Runnable::run);

        assertTrue(assignments.offers.isEmpty());
    }

    @Test
    void connectingOffersNoForecast() throws Exception {
        var assignments = new RecordingAssignments(source(CALLED_ONLY));
        feature(assignments, Map.of("blood_moon", called)).registerArrivals(assignments);

        assignments.arrive(new Arrival(arriving, components, null, Arrival.Kind.CONNECT));
        worldThread.forEach(Runnable::run);

        assertTrue(assignments.offers.isEmpty());
    }

    private ForecastSourceFeature feature(RecordingAssignments assignments, Map<String, Forecast> forecasts) {
        return new ForecastSourceFeature(assignments, new LocalPlayers(), new FakeLweSource(true, List.of(), List.of(), forecasts),
            world -> null, (world, work) -> worldThread.add(work), new ForecastEpisodes(clock));
    }

    private static Forecast forecast(ForecastKind kind, double chance) {
        return new Forecast("blood_moon", kind, chance, "");
    }

    private static LivingWorldQuestsForecastChangedSource source(String json) throws IOException {
        try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return LivingWorldQuestsForecastChangedSource.CODEC.decodeJson(reader, new ExtraInfo());
        }
    }

    /** A world built without its constructor, which needs a running server: only its name is read. */
    private static World world(String name) throws ReflectiveOperationException {
        Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        World world = (World) ((Unsafe) theUnsafe.get(null)).allocateInstance(World.class);

        Field worldName = World.class.getDeclaredField("name");
        worldName.setAccessible(true);
        worldName.set(world, name);
        return world;
    }

    private final class LocalPlayers implements Players {
        /** Keeps every test player available on the test thread. */
        @Override
        public boolean isOnline(UUID id) {
            return true;
        }

        /** Supplies the players without a universe. */
        @Override
        public Collection<UUID> online() {
            return List.of(player, arriving);
        }

        /** Runs the offer against a real, empty entity holder. */
        @Override
        public void update(UUID id, Consumer<EntityComponents> action) {
            action.accept(components);
        }
    }
}
