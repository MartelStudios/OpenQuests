package com.martelstudios.opendialogues.services;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opendialogues.TestPlayers;
import com.martelstudios.opendialogues.CodecJson;
import com.martelstudios.opendialogues.api.DialogueRegistry;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.ConditionFixtures;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.history.DialogueHistory;
import com.martelstudios.opendialogues.routers.OpenDialogueRouterAsset;
import com.martelstudios.opendialogues.routers.impl.sequence.OpenDialoguesSequenceSelector;
import com.martelstudios.opendialogues.routers.impl.weighted.OpenDialoguesWeightedSelector;
import com.martelstudios.opendialogues.sessions.DialogueSource;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogueResolverTest {

    private static final String OPENED_WELCOME = "{ \"Type\": \"Opened\", \"Dialogue\": \"Welcome\" }";

    static {
        ConditionFixtures.registerConditions();
        DialogueRegistry registry = new DialogueRegistry();
        registry.registerSelector(OpenDialoguesSequenceSelector.TYPE, OpenDialoguesSequenceSelector.class, OpenDialoguesSequenceSelector.CODEC);
        registry.registerSelector(OpenDialoguesWeightedSelector.TYPE, OpenDialoguesWeightedSelector.class, OpenDialoguesWeightedSelector.CODEC);
    }

    private final Map<String, OpenDialogueAsset> dialogues = new HashMap<>();
    private final Map<String, OpenDialogueRouterAsset> routers = new HashMap<>();
    private final DialogueHistory history = new DialogueHistory();

    private OpenDialogueAsset dialogue(String id) {
        OpenDialogueAsset dialogue = CodecJson.decode(OpenDialogueAsset.BODY_CODEC, "{ \"Title\": \"" + id + "\" }");
        dialogues.put(id, dialogue);
        return dialogue;
    }

    private void router(String id, String selector) {
        OpenDialogueRouterAsset router = CodecJson.decode(OpenDialogueRouterAsset.BODY_CODEC, "{ \"Selector\": " + selector + " }");
        if (router == null) throw new IllegalArgumentException("Unreadable router " + selector);
        routers.put(id, router);
    }

    private DialogueResolver resolver(long seed) {
        return new DialogueResolver(dialogues::get, routers::get, new Random(seed));
    }

    private OpenDialogueAsset resolve(String id) {
        return resolver(0).resolve(id, ConditionFixtures.context(history));
    }

    @Test
    void aDialogueWinsOverARouterOfTheSameId() {
        OpenDialogueAsset elder = dialogue("Elder");
        dialogue("Other");
        router("Elder", "{ \"Type\": \"Sequence\", \"Default\": { \"Dialogue\": \"Other\" } }");

        assertSame(elder, resolve("Elder"));
    }

    @Test
    void sequenceTakesTheFirstHoldingRoute() {
        dialogue("Welcome");
        OpenDialogueAsset again = dialogue("Again");
        router("Elder", "{ \"Type\": \"Sequence\", \"Routes\": [ { \"When\": " + OPENED_WELCOME + ", \"Then\": { \"Dialogue\": \"Again\" } } ], \"Default\": { \"Dialogue\": \"Welcome\" } }");
        history.recordOpened("Welcome");

        assertSame(again, resolve("Elder"));
    }

    @Test
    void sequenceUsesTheFallbackWhileItsTriggerDialogueIsOnCooldown() {
        var welcome = dialogue("Welcome");
        var waiting = dialogue("Waiting");
        router("Elder", """
                {"Type":"Sequence","Routes":[
                    {"When":{"Type":"Cooldown","Dialogue":"Welcome","Seconds":600},
                     "Then":{"Dialogue":"Welcome"}}
                ],"Default":{"Dialogue":"Waiting"}}
                """);

        assertSame(welcome, resolve("Elder"));
        history.recordOpened("Elder", "Welcome", Instant.EPOCH);
        assertSame(welcome, resolve("Elder"));
        history.recordOpened("Elder", "Welcome");
        assertSame(waiting, resolve("Elder"));
    }

    @Test
    void sequenceFallsBackToDefault() {
        OpenDialogueAsset welcome = dialogue("Welcome");
        dialogue("Again");
        router("Elder", "{ \"Type\": \"Sequence\", \"Routes\": [ { \"When\": " + OPENED_WELCOME + ", \"Then\": { \"Dialogue\": \"Again\" } } ], \"Default\": { \"Dialogue\": \"Welcome\" } }");

        assertSame(welcome, resolve("Elder"));
    }

    @Test
    void sequenceFallsThroughAnEmptyNestedRouter() {
        OpenDialogueAsset welcome = dialogue("Welcome");
        router("Empty", "{ \"Type\": \"Sequence\", \"Routes\": [] }");
        router("Elder", "{ \"Type\": \"Sequence\", \"Routes\": [ { \"Then\": { \"Router\": \"Empty\" } }, { \"Then\": { \"Dialogue\": \"Welcome\" } } ] }");

        assertSame(welcome, resolve("Elder"));
    }

    @Test
    void weightedOnlyDrawsEligibleEntries() {
        dialogue("Welcome");
        OpenDialogueAsset plain = dialogue("Plain");
        router("Elder", "{ \"Type\": \"Weighted\", \"Entries\": [ { \"Weight\": 100, \"When\": " + OPENED_WELCOME + ", \"Then\": { \"Dialogue\": \"Welcome\" } }, { \"Weight\": 1, \"Then\": { \"Dialogue\": \"Plain\" } } ] }");

        for (long seed = 0; seed < 20; seed++) {
            assertSame(plain, resolver(seed).resolve("Elder", ConditionFixtures.context(history)));
        }
    }

    @Test
    void weightedDrawsByWeight() {
        OpenDialogueAsset common = dialogue("Common");
        dialogue("Rare");
        router("Elder", "{ \"Type\": \"Weighted\", \"Entries\": [ { \"Weight\": 9, \"Then\": { \"Dialogue\": \"Common\" } }, { \"Weight\": 1, \"Then\": { \"Dialogue\": \"Rare\" } } ] }");

        int commons = 0;
        DialogueResolver resolver = resolver(42);
        for (int i = 0; i < 1000; i++) {
            if (resolver.resolve("Elder", ConditionFixtures.context(history)) == common) commons++;
        }
        assertTrue(commons > 850 && commons < 950, "Common drawn " + commons + " times out of 1000");
    }

    @Test
    void weightedRedrawsWhenATargetLeadsNowhere() {
        OpenDialogueAsset plain = dialogue("Plain");
        router("Empty", "{ \"Type\": \"Sequence\", \"Routes\": [] }");
        router("Elder", "{ \"Type\": \"Weighted\", \"Entries\": [ { \"Weight\": 100, \"Then\": { \"Router\": \"Empty\" } }, { \"Weight\": 1, \"Then\": { \"Dialogue\": \"Plain\" } } ] }");

        for (long seed = 0; seed < 20; seed++) {
            assertSame(plain, resolver(seed).resolve("Elder", ConditionFixtures.context(history)));
        }
    }

    @Test
    void weightedGivesNothingWhenEveryEntryLeadsNowhere() {
        router("Empty", "{ \"Type\": \"Sequence\", \"Routes\": [] }");
        router("Elder", "{ \"Type\": \"Weighted\", \"Entries\": [ { \"Weight\": 1, \"Then\": { \"Router\": \"Empty\" } }, { \"Weight\": 1, \"When\": " + OPENED_WELCOME + ", \"Then\": { \"Router\": \"Empty\" } } ] }");

        assertNull(resolve("Elder"));
    }

    @Test
    void depthLimitStopsARunawayChain() {
        router("Loop", "{ \"Type\": \"Sequence\", \"Default\": { \"Router\": \"Loop\" } }");

        assertNull(resolve("Loop"));
    }

    @Test
    void aBranchingCycleLeadingNowhereEndsAtOnce() {
        router("Loop", "{ \"Type\": \"Sequence\", \"Routes\": [ " + "{ \"Then\": { \"Router\": \"Loop\" } }, ".repeat(3) + "{ \"Then\": { \"Router\": \"Loop\" } } ] }");

        assertNull(assertTimeoutPreemptively(Duration.ofSeconds(1), () -> resolve("Loop")));
    }

    @Test
    void validationFindsACycle() {
        dialogue("Welcome");
        router("A", "{ \"Type\": \"Sequence\", \"Default\": { \"Router\": \"B\" } }");
        router("B", "{ \"Type\": \"Sequence\", \"Routes\": [ { \"Then\": { \"Router\": \"A\" } } ], \"Default\": { \"Dialogue\": \"Welcome\" } }");

        Map<String, String> errors = resolver(0).validate(routers.keySet());

        assertTrue(errors.containsKey("A") && errors.containsKey("B"), errors.toString());
    }

    @Test
    void validationFindsAMissingDialogue() {
        router("Elder", "{ \"Type\": \"Sequence\", \"Routes\": [ { \"When\": " + OPENED_WELCOME + ", \"Then\": { \"Dialogue\": \"Nowhere\" } } ] }");

        Map<String, String> errors = resolver(0).validate(routers.keySet());

        assertTrue(errors.containsKey("Elder"), errors.toString());
    }

    @Test
    void anInvalidRouterResolvesToNothing() {
        dialogue("Welcome");
        router("Elder", "{ \"Type\": \"Sequence\", \"Default\": { \"Dialogue\": \"Welcome\" } }");
        DialogueResolver resolver = resolver(0);

        resolver.setInvalidRouters(Set.of("Elder"));

        assertNull(resolver.resolve("Elder", ConditionFixtures.context(history)));
    }

    @Test
    void weightedDrawsTheSameForTheSameConversationWhateverTheRandom() {
        weightedPair();
        ConditionContext context = fromNpc();

        OpenDialogueAsset first = resolver(0).resolve("Elder", context);
        for (long seed = 1; seed < 20; seed++) {
            assertSame(first, resolver(seed).resolve("Elder", context));
        }
    }

    @Test
    void weightedDrawsAnewOnceTheCharacterShowedAnotherDialogue() {
        weightedPair();
        ConditionContext context = fromNpc();

        Set<OpenDialogueAsset> drawn = new HashSet<>();
        for (int shown = 0; shown < 20; shown++) {
            drawn.add(resolver(0).resolve("Elder", context));
            history.recordOpened("Elder", "Other");
        }
        assertEquals(2, drawn.size());
    }

    private void weightedPair() {
        dialogue("Heads");
        dialogue("Tails");
        router("Elder", "{ \"Type\": \"Weighted\", \"Entries\": [ { \"Then\": { \"Dialogue\": \"Heads\" } }, { \"Then\": { \"Dialogue\": \"Tails\" } } ] }");
    }

    private ConditionContext fromNpc() {
        PlayerRef player = TestPlayers.player(UUID.randomUUID());
        return new ConditionContext(player, null, null, history, new DialogueSource(UUID.randomUUID(), "Elder", null, null));
    }
}
