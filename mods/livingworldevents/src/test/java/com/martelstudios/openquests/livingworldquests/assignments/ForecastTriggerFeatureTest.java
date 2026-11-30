package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.component.ComponentRegistry;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.livingworldquests.FakeLweSource;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastChange;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastTriggerFeatureTest {

    private static final String CALLED_ONLY = "{\"Event\":\"blood_moon\",\"Kinds\":[\"Called\"]}";

    private final UUID player = UUID.randomUUID();
    private final UUID arriving = UUID.randomUUID();
    private final EntityComponents components = EntityComponents.of(new ComponentRegistry<EntityStore>().newHolder());
    private final MovingClock clock = new MovingClock();
    private final Forecast chance = forecast(ForecastKind.CHANCE, 0.25);
    private final Forecast called = forecast(ForecastKind.CALLED, 1);

    @Test
    void startingToMatchOffersToPresentPlayers() throws IOException {
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"blood_moon\",\"Kinds\":[\"Called\",\"Overdue\"]}"));

        feature(assignments).offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));

        assertEquals(1, assignments.offers.size());
        assertEquals(player, assignments.offers.getFirst().getPlayerId());
        assertSame(components, assignments.offers.getFirst().getPlayer());
        assertTrue(assignments.offers.getFirst().isTracked());
    }

    @Test
    void stillMatchingOrNotMatchingOffersNothing() throws IOException {
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"blood_moon\",\"MinChance\":0.2}"));
        var feature = feature(assignments);

        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));
        feature.offerChange(new ForecastChange("Arena", forecast(ForecastKind.OFF, Double.NaN), called), null, List.of(player));

        assertTrue(assignments.offers.isEmpty());
    }

    @Test
    void arrivalDuringTheEpisodeGetsTheSameKey() throws IOException {
        var assignments = new RecordingAssignments(trigger(CALLED_ONLY));
        var feature = feature(assignments);

        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));
        clock.advance();
        feature.offerCurrent("Arena", null, arriving, components,
            List.of(called, new Forecast("horde", ForecastKind.CALLED, 1, "")));

        // The recording keeps one record for every holder, so a repeated key is not handed out twice.
        assertEquals(1, assignments.offers.size());
    }

    @Test
    void laterEpisodeOffersAgain() throws IOException {
        var assignments = new RecordingAssignments(trigger(CALLED_ONLY));
        var feature = feature(assignments);

        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));
        feature.onForecastChange(new ForecastChange("Arena", chance, called));
        clock.advance();
        feature.offerChange(new ForecastChange("Arena", called, chance), null, List.of(player));

        assertEquals(2, assignments.offers.stream().map(occasion -> occasion.keyFor(false)).distinct().count());
    }

    @Test
    void arrivalWithoutMatchingForecastOffersNothing() throws IOException {
        var assignments = new RecordingAssignments(trigger(CALLED_ONLY));

        feature(assignments).offerCurrent("Arena", null, arriving, components, List.of(chance));

        assertTrue(assignments.offers.isEmpty());
    }

    private ForecastTriggerFeature feature(RecordingAssignments assignments) {
        return new ForecastTriggerFeature(assignments, new LocalPlayers(), new FakeLweSource(List.of()), world -> null,
            new ForecastEpisodes(clock));
    }

    private static Forecast forecast(ForecastKind kind, double chance) {
        return new Forecast("blood_moon", kind, chance, "");
    }

    private static LivingWorldQuestsForecastChangedTrigger trigger(String json) throws IOException {
        try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return LivingWorldQuestsForecastChangedTrigger.CODEC.decodeJson(reader, new ExtraInfo());
        }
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
