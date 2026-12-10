package com.martelstudios.opendialogues.services;

import com.hypixel.hytale.event.EventBus;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opendialogues.TestPlayers;
import com.martelstudios.opendialogues.actions.impl.close.OpenDialoguesCloseAction;
import com.martelstudios.opendialogues.actions.impl.open.OpenDialoguesOpenAction;
import com.martelstudios.opendialogues.api.DialogueRegistry;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.ConditionFixtures;
import com.martelstudios.opendialogues.conditions.SourceRecordingCondition;
import com.martelstudios.opendialogues.CodecJson;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.dialogues.OpenDialoguesResponse;
import com.martelstudios.opendialogues.characters.OpenDialogueCharacterAsset;
import com.martelstudios.opendialogues.dialogues.SpeakerView;
import com.martelstudios.opendialogues.displays.DialogueDisplay;
import com.martelstudios.opendialogues.displays.DisplayRules;
import com.martelstudios.opendialogues.events.DialogueEvent;
import com.martelstudios.opendialogues.history.DialogueHistory;
import com.martelstudios.opendialogues.routers.OpenDialogueRouterAsset;
import com.martelstudios.opendialogues.routers.impl.sequence.OpenDialoguesSequenceSelector;
import com.martelstudios.opendialogues.services.DialogueService.AnswerResult;
import com.martelstudios.opendialogues.sessions.DialogueSession;
import com.martelstudios.opendialogues.sessions.DialogueSource;
import org.junit.jupiter.api.Test;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static com.martelstudios.opendialogues.dialogues.DialogueFixtures.dialogue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogueServiceTest {

    private static final String DISPLAY = "Test";

    private static final String UNTIL_WELCOME = "\"When\": { \"Type\": \"Opened\", \"Dialogue\": \"Elder_Welcome\", \"Min\": 1, \"Not\": true }";

    private static final String AFTER_WELCOME = "\"When\": { \"Type\": \"Opened\", \"Dialogue\": \"Elder_Welcome\", \"Min\": 1 }";

    private static final String CLOSE = "\"Actions\": [ { \"Type\": \"Close\" } ]";

    /**
     * Keeps what it was asked to draw.
     */
    private static final class RecordingDisplay implements DialogueDisplay {

        final List<DialogueSession> shown = new ArrayList<>();
        final List<DialogueSession> refreshed = new ArrayList<>();
        final List<DialogueSession> closed = new ArrayList<>();

        @Override
        public void show(@Nonnull PlayerRef player, @Nonnull DialogueSession session) {
            shown.add(session);
        }

        @Override
        public void refresh(@Nonnull PlayerRef player, @Nonnull DialogueSession session) {
            refreshed.add(session);
        }

        @Override
        public void close(@Nonnull PlayerRef player, @Nonnull DialogueSession session) {
            closed.add(session);
        }
    }

    private final PlayerRef player = TestPlayers.player(UUID.randomUUID());
    private final DialogueHistory history = new DialogueHistory();
    // Built before any dialogue is read, which needs the conditions the fixtures register
    private final ConditionContext context = ConditionFixtures.context(history);
    private final RecordingDisplay display = new RecordingDisplay();
    private final Map<String, OpenDialogueAsset> dialogues = new HashMap<>();
    private final Map<String, OpenDialogueRouterAsset> routers = new HashMap<>();
    private final Map<String, OpenDialogueCharacterAsset> characters = new HashMap<>();
    private final EventBus bus = new EventBus(false);
    private final List<DialogueEvent> events = new ArrayList<>();
    private final DialogueService service;

    DialogueServiceTest() {
        DialogueRegistry registry = new DialogueRegistry();
        registry.registerAction(OpenDialoguesCloseAction.TYPE, OpenDialoguesCloseAction.class, OpenDialoguesCloseAction.CODEC);
        registry.registerAction(OpenDialoguesOpenAction.TYPE, OpenDialoguesOpenAction.class, OpenDialoguesOpenAction.CODEC);
        registry.registerSelector(OpenDialoguesSequenceSelector.TYPE, OpenDialoguesSequenceSelector.class, OpenDialoguesSequenceSelector.CODEC);
        registry.registerCondition(SourceRecordingCondition.TYPE, SourceRecordingCondition.class, SourceRecordingCondition.CODEC);
        registry.registerDisplay(DISPLAY, display);
        DialogueResolver resolver = new DialogueResolver(dialogues::get, routers::get, new Random(0));
        // No rule, so every dialogue falls back to the test display without asking the asset store for its pack
        DisplayRules rules = new DisplayRules() {
            @Override
            public List<Choice> choices(@Nonnull OpenDialogueAsset dialogue) {
                return List.of();
            }
        };
        bus.registerGlobal(DialogueEvent.Opened.class, events::add);
        bus.registerGlobal(DialogueEvent.Answered.class, events::add);
        bus.registerGlobal(DialogueEvent.Closed.class, events::add);
        service = new DialogueService(registry, () -> rules, DISPLAY, resolver, p -> context, bus, characters::get);
    }

    private List<String> eventNames() {
        return events.stream().map(event -> event.getClass().getSimpleName()).toList();
    }

    private static List<String> texts(DialogueSession session) {
        return session.responses().stream().map(OpenDialoguesResponse::getText).toList();
    }

    @Test
    void routerSeesTheConversationSource() {
        DialogueSource mira = new DialogueSource(UUID.randomUUID(), "Herbalist", "npc.mira", "npc.herbalist");
        dialogues.put("Herbs", dialogue("Herbs", "{ \"Responses\": [ { \"Text\": \"bye\" } ] }"));
        routers.put("Router", CodecJson.decode(OpenDialogueRouterAsset.BODY_CODEC, "{ \"Selector\": { \"Type\": \"Sequence\", \"Routes\": [ { \"When\": { \"Type\": \"TestRecordsSource\" }, \"Then\": { \"Dialogue\": \"Herbs\" } } ] } }"));
        SourceRecordingCondition.SEEN.clear();

        service.open(player, "Router", mira);

        assertEquals(List.of(mira), SourceRecordingCondition.SEEN);
    }

    @Test
    void openActionCarriesSource() {
        DialogueSource mira = new DialogueSource(UUID.randomUUID(), "Herbalist", "npc.mira", "npc.herbalist");
        dialogues.put("Herbs", dialogue("Herbs", "{ \"Responses\": [ { \"Text\": \"bye\" } ] }"));
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Dialogue\": \"Herbs\" } } ] } ] }"), mira);

        service.answer(player, "Elder", 1);

        assertEquals("Herbs", display.shown.getLast().dialogueId());
        assertEquals(mira, display.shown.getLast().source());
    }

    @Test
    void sessionCarriesSpeakerViewBuiltAtOpen() {
        characters.put("Villager", CodecJson.decodeUnvalidated(OpenDialogueCharacterAsset.CODEC, "{ \"Name\": \"npc.villager\" }"));
        characters.put("Herbalist", CodecJson.decodeUnvalidated(OpenDialogueCharacterAsset.CODEC, "{ \"Portrait\": \"Icons/Mira.png\" }"));
        DialogueSource mira = new DialogueSource(UUID.randomUUID(), "Herbalist", "npc.mira", "npc.herbalist");

        service.open(player, dialogue("Elder", "{ \"Character\": \"Villager\", \"UseSourceCharacter\": true, \"Responses\": [ { \"Text\": \"a\" } ] }"), mira);

        assertEquals(new SpeakerView("npc.mira", "npc.herbalist", "Icons/Mira.png"), display.shown.getLast().speaker());
    }

    @Test
    void chainKeepsSourceSpeaker() {
        DialogueSource mira = new DialogueSource(UUID.randomUUID(), "Herbalist", "npc.mira", "npc.herbalist");
        dialogues.put("Herbs", dialogue("Herbs", "{ \"UseSourceCharacter\": true, \"Responses\": [ { \"Text\": \"bye\" } ] }"));
        service.open(player, dialogue("Elder", "{ \"UseSourceCharacter\": true, \"Responses\": [ { \"Text\": \"a\", \"Actions\": [ { \"Type\": \"Open\", \"Target\": { \"Dialogue\": \"Herbs\" } } ] } ] }"), mira);

        service.answer(player, "Elder", 1);

        assertEquals("npc.mira", display.shown.getLast().speaker().name());
    }

    @Test
    void plainOpenDropsSource() {
        dialogues.put("Herbs", dialogue("Herbs", "{ \"Responses\": [ { \"Text\": \"bye\" } ] }"));
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" } ] }"), new DialogueSource(UUID.randomUUID(), "Herbalist", "npc.mira", "npc.herbalist"));

        service.open(player, "Herbs", null);

        assertNull(display.shown.getLast().source());
    }

    @Test
    void openingShowsOnlyTheAnswersWhoseWhenHolds() {
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" }, { \"Text\": \"b\", " + AFTER_WELCOME + " }, { \"Text\": \"c\" } ] }"), null);

        assertEquals(List.of("a", "c"), texts(display.shown.getFirst()));
        assertEquals(List.of("Opened"), eventNames());
    }

    @Test
    void anAnswerRunsItsActionsAfterAnnouncingIt() {
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\", " + CLOSE + " } ] }"), null);

        assertEquals(AnswerResult.ANSWERED, service.answer(player, "Elder", 1));

        assertEquals(List.of("Opened", "Answered", "Closed"), eventNames());
        assertEquals(1, display.closed.size());
        assertEquals(AnswerResult.NO_DIALOGUE, service.answer(player, null, 1));
    }

    @Test
    void aStaleAnswerRefreshesTheAnswersWithoutRunningAnything() {
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" }, { \"Text\": \"b\", " + UNTIL_WELCOME + ", " + CLOSE + " } ] }"), null);
        history.recordOpened("Elder_Welcome");

        assertEquals(AnswerResult.REFRESHED, service.answer(player, null, 2));

        assertEquals(List.of("Opened"), eventNames());
        assertEquals(1, display.shown.size());
        assertEquals(List.of("a"), texts(display.refreshed.getLast()));
        assertTrue(display.closed.isEmpty());
        assertEquals(AnswerResult.NO_SUCH_ANSWER, service.answer(player, null, 2));
    }

    @Test
    void aDialogueWithoutVisibleAnswerEndsAsSoonAsShown() {
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"b\", " + AFTER_WELCOME + " } ] }"), null);

        assertEquals(List.of("Opened", "Closed"), eventNames());
        assertEquals(1, display.shown.size());
        assertTrue(display.closed.isEmpty());
        assertEquals(AnswerResult.NO_DIALOGUE, service.answer(player, null, 1));
    }

    @Test
    void openingAnotherDialogueClosesTheOneOpen() {
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" } ] }"), null);
        service.open(player, dialogue("Smith", "{ \"Responses\": [ { \"Text\": \"a\" } ] }"), null);

        assertEquals(List.of("Opened", "Closed", "Opened"), eventNames());
        assertEquals("Elder", display.closed.getFirst().dialogueId());
        assertEquals(AnswerResult.NO_DIALOGUE, service.answer(player, "Elder", 1));
    }

    @Test
    void anAnswerNeedsTheDialogueNamedAndAnAnswerShown() {
        assertEquals(AnswerResult.NO_DIALOGUE, service.answer(player, null, 1));

        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" } ] }"), null);

        assertEquals(AnswerResult.NO_DIALOGUE, service.answer(player, "Smith", 1));
        assertEquals(AnswerResult.NO_SUCH_ANSWER, service.answer(player, "Elder", 0));
        assertEquals(AnswerResult.NO_SUCH_ANSWER, service.answer(player, "Elder", 2));
        assertEquals(List.of("Opened"), eventNames());
    }

    @Test
    void eventsReachOnlyTheListenersOfTheirDialogue() {
        List<DialogueEvent> elder = new ArrayList<>();
        List<DialogueEvent> smith = new ArrayList<>();
        bus.register(DialogueEvent.Opened.class, "Elder", elder::add);
        bus.register(DialogueEvent.Opened.class, "Smith", smith::add);

        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" } ] }"), null);

        assertEquals(1, elder.size());
        assertTrue(smith.isEmpty());
    }

    @Test
    void anIdOpensTheDialogueItLeadsTo() {
        dialogues.put("Elder", dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" } ] }"));

        assertTrue(service.open(player, "Elder", null));
        assertFalse(service.open(player, "Missing", null));

        assertEquals(1, display.shown.size());
        assertEquals(List.of("Opened"), eventNames());
    }

    @Test
    void aPlayerLeavingEndsTheDialogueWithoutDrawing() {
        service.open(player, dialogue("Elder", "{ \"Responses\": [ { \"Text\": \"a\" } ] }"), null);

        service.forget(player);

        assertEquals(List.of("Opened", "Closed"), eventNames());
        assertTrue(display.closed.isEmpty());
        assertEquals(AnswerResult.NO_DIALOGUE, service.answer(player, null, 1));
    }

    @Test
    void aGeneratedDialogueOpensAndAnswers() {
        OpenDialogueAsset dialogue = OpenDialogueAsset.generated("Generated_Test", null, false, new String[]{"Hello there."},
            new OpenDialoguesResponse[]{OpenDialoguesResponse.generated("Bye", "Goodbye.", new OpenDialoguesCloseAction())});

        service.open(player, dialogue, null);

        assertEquals("Generated_Test", display.shown.getLast().dialogueId());
        assertEquals(List.of("Goodbye."), texts(display.shown.getLast()));
        assertEquals(AnswerResult.ANSWERED, service.answer(player, "Generated_Test", 1));
        assertEquals(List.of("Opened", "Answered", "Closed"), eventNames());
    }
}
