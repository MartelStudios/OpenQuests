package com.martelstudios.opendialogues.services;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opendialogues.TestPlayers;
import com.martelstudios.opendialogues.CodecJson;
import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.actions.impl.command.OpenDialoguesCommandAction;
import com.martelstudios.opendialogues.actions.impl.open.OpenDialoguesOpenAction;
import com.martelstudios.opendialogues.api.DialogueRegistry;
import com.martelstudios.opendialogues.characters.CharacterFixtures;
import com.martelstudios.opendialogues.characters.OpenDialogueCharacterAsset;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.ConditionFixtures;
import com.martelstudios.opendialogues.dialogues.DialogueFixtures;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.history.DialogueHistory;
import com.martelstudios.opendialogues.routers.OpenDialogueRouterAsset;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;
import com.martelstudios.opendialogues.routers.impl.sequence.OpenDialoguesSequenceSelector;
import com.martelstudios.opendialogues.routers.impl.weighted.OpenDialoguesWeightedSelector;
import com.martelstudios.opendialogues.sessions.DialogueSource;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialoguePreviewTest {

    private static final String GIVE = "{ \"Text\": \"take this\", \"Actions\": [ { \"Type\": \"Command\", \"Command\": \"give\" } ] }";

    private static final Predicate<DialogueAction> GIVES = action -> action instanceof OpenDialoguesCommandAction;

    static {
        ConditionFixtures.registerConditions();
        CharacterFixtures.registerFilters();
        DialogueRegistry registry = new DialogueRegistry();
        registry.registerAction(OpenDialoguesCommandAction.TYPE, OpenDialoguesCommandAction.class, OpenDialoguesCommandAction.CODEC);
        registry.registerAction(OpenDialoguesOpenAction.TYPE, OpenDialoguesOpenAction.class, OpenDialoguesOpenAction.CODEC);
        registry.registerSelector(OpenDialoguesSequenceSelector.TYPE, OpenDialoguesSequenceSelector.class, OpenDialoguesSequenceSelector.CODEC);
        registry.registerSelector(OpenDialoguesWeightedSelector.TYPE, OpenDialoguesWeightedSelector.class, OpenDialoguesWeightedSelector.CODEC);
    }

    private final Map<String, OpenDialogueAsset> dialogues = new HashMap<>();
    private final Map<String, OpenDialogueRouterAsset> routers = new HashMap<>();
    private final Map<String, OpenDialogueCharacterAsset> characters = new HashMap<>();
    private final DialogueHistory history = new DialogueHistory();
    private final DialogueResolver resolver = new DialogueResolver(dialogues::get, routers::get, new Random(0));
    private final DialoguePreview preview = new DialoguePreview(resolver, characters::get);

    private void dialogue(String id, String responses) {
        dialogues.put(id, DialogueFixtures.dialogue(id, "{ \"Responses\": [ " + responses + " ] }"));
    }

    private void router(String id, String selector) {
        routers.put(id, CodecJson.decode(OpenDialogueRouterAsset.BODY_CODEC, "{ \"Selector\": " + selector + " }"));
    }

    private void elderOpens(String target) {
        characters.put("Elder", CharacterFixtures.character("Elder", "{ \"Traits\": [ { \"Type\": \"Dialogue\", \"Dialogue\": " + target + " } ] }"));
    }

    private ConditionContext talkingToElder(UUID playerId) {
        PlayerRef player = TestPlayers.player(playerId);
        return new ConditionContext(player, null, null, history, new DialogueSource(UUID.randomUUID(), "Elder", null, null));
    }

    private boolean elderGives() {
        return preview.offers(talkingToElder(UUID.randomUUID()), GIVES);
    }

    @Test
    void findsTheActionInTheFirstDialogue() {
        dialogue("Hello", GIVE);
        elderOpens("{ \"Dialogue\": \"Hello\" }");

        assertTrue(elderGives());
    }

    @Test
    void ignoresAnAnswerThePlayerWouldNotSee() {
        dialogue("Hello", "{ \"Text\": \"take this\", \"When\": { \"Type\": \"Opened\", \"Dialogue\": \"Hello\" }, \"Actions\": [ { \"Type\": \"Command\", \"Command\": \"give\" } ] }");
        elderOpens("{ \"Dialogue\": \"Hello\" }");

        assertFalse(elderGives());
    }

    @Test
    void followsAnOpenToTheNextDialogue() {
        dialogue("Hello", "{ \"Text\": \"more\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Dialogue\": \"Errand\" } } ] }");
        dialogue("Errand", GIVE);
        elderOpens("{ \"Dialogue\": \"Hello\" }");

        assertTrue(elderGives());
    }

    @Test
    void aRouterAfterAnOpenSeesTheDialogueAndAnswerBehindIt() {
        dialogue("Hello", "{ \"Id\": \"Ask\", \"Text\": \"more\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Router\": \"Next\" } } ] }");
        dialogue("Errand", GIVE);
        dialogue("Plain", "{ \"Text\": \"bye\" }");
        router("Next", "{ \"Type\": \"Sequence\", \"Routes\": [ { \"When\": { \"Type\": \"Composite\", \"Conditions\": [ "
                + "{ \"Type\": \"Opened\", \"Dialogue\": \"Hello\" }, { \"Type\": \"Answered\", \"Dialogue\": \"Hello\", \"Answer\": \"Ask\" } ] }, "
                + "\"Then\": { \"Dialogue\": \"Errand\" } } ], \"Default\": { \"Dialogue\": \"Plain\" } }");
        elderOpens("{ \"Dialogue\": \"Hello\" }");

        assertTrue(elderGives());
        assertEquals(0, history.count(null, null, null, null), "the player's own history stays untouched");
    }

    @Test
    void foreseesTheWeightedDrawPressingFWillMake() {
        dialogue("Errand", GIVE);
        dialogue("Plain", "{ \"Text\": \"bye\" }");
        router("Elder", "{ \"Type\": \"Weighted\", \"Entries\": [ { \"Then\": { \"Dialogue\": \"Errand\" } }, { \"Then\": { \"Dialogue\": \"Plain\" } } ] }");
        elderOpens("{ \"Router\": \"Elder\" }");

        Set<Boolean> outcomes = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            ConditionContext context = talkingToElder(UUID.randomUUID());
            boolean drawsErrand = resolver.resolve(OpenDialoguesTarget.of(null, "Elder"), context) == dialogues.get("Errand");
            assertEquals(drawsErrand, preview.offers(context, GIVES));
            outcomes.add(drawsErrand);
        }
        assertEquals(2, outcomes.size());
    }

    @Test
    void aLoopOfOpensEnds() {
        dialogue("Ping", "{ \"Text\": \"again\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Dialogue\": \"Pong\" } } ] }");
        dialogue("Pong", "{ \"Text\": \"again\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Dialogue\": \"Ping\" } } ] }");
        elderOpens("{ \"Dialogue\": \"Ping\" }");

        assertFalse(elderGives());
    }

    @Test
    void mayOfferWalksEveryRouteWhateverItsCondition() {
        dialogue("Hello", "{ \"Text\": \"more\", \"When\": { \"Type\": \"Opened\", \"Dialogue\": \"Hello\" }, \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Router\": \"Next\" } } ] }");
        dialogue("Errand", GIVE);
        dialogue("Plain", "{ \"Text\": \"bye\" }");
        router("Next", "{ \"Type\": \"Sequence\", \"Routes\": [ { \"When\": { \"Type\": \"Opened\", \"Dialogue\": \"Errand\" }, \"Then\": { \"Dialogue\": \"Errand\" } } ], \"Default\": { \"Dialogue\": \"Plain\" } }");
        elderOpens("{ \"Dialogue\": \"Hello\" }");

        assertTrue(preview.mayOffer("Elder", GIVES));
        assertFalse(elderGives());
    }

    @Test
    void mayOfferIsFalseWithoutTheActionAnywhere() {
        dialogue("Ping", "{ \"Text\": \"again\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Dialogue\": \"Pong\" } } ] }");
        dialogue("Pong", "{ \"Text\": \"again\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Dialogue\": \"Ping\" } } ] }");
        elderOpens("{ \"Dialogue\": \"Ping\" }");

        assertFalse(preview.mayOffer("Elder", GIVES));
        assertFalse(preview.mayOffer("Nobody", GIVES));
    }
}
