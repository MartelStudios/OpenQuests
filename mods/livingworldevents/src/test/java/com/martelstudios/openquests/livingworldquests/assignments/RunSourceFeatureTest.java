package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.component.ComponentRegistry;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.assignments.Arrival;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.livingworldquests.FakeLweSource;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;
import com.martelstudios.openquests.livingworldquests.run.RunJoin;
import com.martelstudios.openquests.livingworldquests.run.RunLifecycleListener;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot.StepKey;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunSourceFeatureTest {

    private final UUID player = UUID.randomUUID();
    private final EntityComponents components = EntityComponents.of(new ComponentRegistry<EntityStore>().newHolder());

    @Test
    void triggerHandsOutOncePerToken() throws IOException {
        var first = run(41, "test", Map.of());
        var second = run(42, "test", Map.of());
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"TEST\"}"));
        var feature = feature(assignments, first, second);

        feature.onStarted(first);
        feature.onStarted(first);
        feature.onStarted(second);

        assertEquals(List.of(key(first), key(second)), assignments.offers.stream().map(occasion -> occasion.keyFor(false)).toList());
    }

    @Test
    void staleRunDoesNotOfferEvenWhenAnotherRunOfTheEventIsLive() throws IOException {
        var stale = run(41, "test", Map.of());
        var live = run(42, "test", Map.of());
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"TEST\"}"));

        feature(assignments, live).onStarted(stale);

        assertTrue(assignments.offers.isEmpty());
    }

    @Test
    void connectingParticipantIsOfferedTheLiveRun() throws Exception {
        var earlier = run(41, "test", Map.of(new StepKey(RunStep.WAVE_SURVIVED, null), "3"));
        var active = run(42, "test", Map.of(new StepKey(RunStep.WAVE_SURVIVED, null), "4"));
        var wrongEvent = run(43, "other", Map.of(new StepKey(RunStep.WAVE_SURVIVED, null), "4"));
        var assignments = new RecordingAssignments(trigger(
            """
            {"Event":"test","Step":"WaveSurvived","MinValue":4}
            """));
        feature(assignments, earlier, active, wrongEvent).registerArrivals(assignments);

        assignments.arrive(connect(player));

        assertEquals(List.of(key(active)), assignments.offers.stream().map(occasion -> occasion.keyFor(false)).toList());
        assertEquals(player, assignments.offers.getFirst().getPlayerId());
        assertSame(components, assignments.offers.getFirst().getPlayer());
    }

    @Test
    void connectingOutsiderIsOfferedNothing() throws Exception {
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"test\"}"));
        feature(assignments, run(42, "test", Map.of())).registerArrivals(assignments);

        assignments.arrive(connect(UUID.randomUUID()));

        assertTrue(assignments.offers.isEmpty());
    }

    @Test
    void reconnectingDuringTheRunOffersItOnce() throws Exception {
        var active = run(42, "test", Map.of());
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"test\"}"));
        feature(assignments, active).registerArrivals(assignments);

        assignments.arrive(connect(player));
        assignments.arrive(connect(player));

        assertEquals(List.of(key(active), key(active)), assignments.attempts.stream().map(occasion -> occasion.keyFor(false)).toList());
        assertEquals(List.of(key(active)), assignments.offers.stream().map(occasion -> occasion.keyFor(false)).toList());
    }

    @Test
    void enteringAWorldOffersNoRun() throws Exception {
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"test\"}"));
        feature(assignments, run(42, "test", Map.of())).registerArrivals(assignments);

        assignments.arrive(new Arrival(player, components, null, Arrival.Kind.ENTER_WORLD));

        assertTrue(assignments.offers.isEmpty());
    }

    @Test
    void stepOffersOnlyAfterItsMinimum() throws IOException {
        var active = run(42, "test", Map.of());
        var assignments = new RecordingAssignments(trigger("{\"Step\":\"WaveSurvived\",\"MinValue\":4}"));
        var feature = feature(assignments, active);

        feature.onStep(new RunStepReached(active, RunStep.STAGE, null, "4", "3"));
        feature.onStep(new RunStepReached(active, RunStep.WAVE_SURVIVED, null, "3", "2"));
        feature.onStep(new RunStepReached(active, RunStep.WAVE_SURVIVED, null, "4", "3"));

        assertEquals(List.of(key(active)), assignments.offers.stream().map(occasion -> occasion.keyFor(false)).toList());
    }

    @Test
    void bossTriggerOffersLateJoinerOnlyWhileThatBossLives() throws Exception {
        var made = new StepKey(RunStep.BOSS_MADE, "champion");
        var alive = run(41, "blood_moon", Map.of(made, "true"));
        var slain = run(42, "blood_moon", Map.of(made, "true", new StepKey(RunStep.BOSS_DEAD, "champion"), "true"));
        var otherSlain = run(43, "blood_moon", Map.of(made, "true", new StepKey(RunStep.BOSS_DEAD, "herald"), "true"));
        var trigger = trigger("{\"Event\":\"blood_moon\",\"Step\":\"BossMade\",\"Boss\":\"champion\"}");

        assertTrue(trigger.matches(alive));
        assertFalse(trigger.matches(slain));
        assertTrue(trigger.matches(otherSlain));
        assertTrue(trigger.matches(new RunStepReached(alive, RunStep.BOSS_MADE, "champion", "true", null)));
        assertFalse(trigger.matches(new RunStepReached(alive, RunStep.BOSS_MADE, "herald", "true", null)));

        var assignments = new RecordingAssignments(trigger);
        feature(assignments, slain).registerArrivals(assignments);
        assignments.arrive(connect(player));
        assertTrue(assignments.offers.isEmpty());
    }

    @Test
    void bossNeedsABossStep() throws IOException {
        assertNull(trigger("{\"Step\":\"BossDead\",\"Boss\":\"champion\"}").findInconsistency());
        assertNotNull(trigger("{\"Step\":\"Stage\",\"Boss\":\"champion\"}").findInconsistency());
        assertNotNull(trigger("{\"Boss\":\"champion\"}").findInconsistency());
    }

    @Test
    void joinOffersQuestBeforeCreditEvenWhenCreditSubscribesFirst() throws IOException {
        var active = run(42, "test", Map.of());
        var assignments = new RecordingAssignments(trigger("{\"Event\":\"TEST\"}"));
        var events = new RunEvents();
        var offersSeenByCredit = new ArrayList<String>();
        events.subscribe(new RunLifecycleListener() {
            /** Records the offers visible when the objective would credit the join. */
            @Override
            public void onJoined(RunJoin join) {
                assignments.offers.stream().map(occasion -> occasion.keyFor(false)).forEach(offersSeenByCredit::add);
            }
        });
        feature(assignments, active).subscribe(events);

        events.joined(new RunJoin(active, player));

        assertEquals(List.of(key(active)), offersSeenByCredit);
    }

    private RunSourceFeature feature(RecordingAssignments assignments, RunSnapshot... runs) {
        return new RunSourceFeature(assignments, new LocalPlayer(), new FakeLweSource(List.of(runs)), world -> null);
    }

    private RunSnapshot run(long token, String event, Map<StepKey, String> steps) {
        return new RunSnapshot("Arena", event, "Test Event", token, "running", 0, null, List.of(player), steps, null);
    }

    private Arrival connect(UUID playerId) {
        return new Arrival(playerId, components, null, Arrival.Kind.CONNECT);
    }

    private static String key(RunSnapshot run) {
        return Occasion.pushed(RunOccasion.keyOf(run.identity())).keyFor(false);
    }

    private static LivingWorldQuestsRunStartedSource trigger(String json) throws IOException {
        try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return LivingWorldQuestsRunStartedSource.CODEC.decodeJson(reader, new ExtraInfo());
        }
    }

    private final class LocalPlayer implements Players {
        /** Keeps the participant available on the test thread. */
        @Override
        public boolean isOnline(UUID id) {
            return player.equals(id);
        }

        /** Supplies the player's identity without a universe. */
        @Override
        public Collection<UUID> online() {
            return List.of(player);
        }

        /** Runs the offer against a real, empty entity holder. */
        @Override
        public void update(UUID id, Consumer<EntityComponents> action) {
            action.accept(components);
        }
    }
}
