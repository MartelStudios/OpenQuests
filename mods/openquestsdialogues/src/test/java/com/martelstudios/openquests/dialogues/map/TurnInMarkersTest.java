package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.protocol.packets.worldmap.ContextMenuItem;
import com.martelstudios.opendialogues.map.CharacterMapStatus;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.targets.QuestTarget;
import com.martelstudios.openquests.extension.map.QuestTargets;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnInMarkersTest {

    private static final ContextMenuItem ENTRY = new ContextMenuItem("Quest", "open");
    private static final Function<QuestTargets.Running, ContextMenuItem> MENU = quest -> ENTRY;
    private static final Predicate<AbstractQuestProgression<?>> READY = quest -> true;

    @Test
    void statusesMergeTrackedAcrossQuests() {
        Map<String, CharacterMapStatus> statuses = TurnInMarkers.statuses(List.of(
            running(new QuestTarget.Character("farmer"), false),
            running(new QuestTarget.Character("farmer"), true),
            running(new QuestTarget.Character("mage"), false)), MENU, READY);

        assertEquals(new CharacterMapStatus(TurnInMarkers.IMAGE, TurnInMarkers.PRIORITY, true, List.of(ENTRY)), statuses.get("farmer"));
        assertEquals(new CharacterMapStatus(TurnInMarkers.IMAGE, TurnInMarkers.PRIORITY, false, List.of(ENTRY)), statuses.get("mage"));
    }

    @Test
    void everyQuestOfACharacterHasItsEntry() {
        Map<String, CharacterMapStatus> statuses = TurnInMarkers.statuses(List.of(
            running(new QuestTarget.Character("farmer"), false),
            running(new QuestTarget.Character("farmer"), true)), quest -> new ContextMenuItem("Quest", quest.quest().getId().toString()), READY);

        assertEquals(2, statuses.get("farmer").menu().size());
    }

    @Test
    void npcTargetsGiveNpcStatuses() {
        UUID giver = UUID.randomUUID();
        List<QuestTargets.Running> running = List.of(running(new QuestTarget.Npc(giver, "farmer"), false), running(new QuestTarget.Npc(giver, "farmer"), true));

        assertEquals(Map.of(giver, new CharacterMapStatus(TurnInMarkers.IMAGE, TurnInMarkers.PRIORITY, true, List.of(ENTRY))), TurnInMarkers.npcStatuses(running, MENU, READY));
        assertTrue(TurnInMarkers.statuses(running, MENU, READY).isEmpty());
    }

    @Test
    void locationTargetsIgnored() {
        assertTrue(TurnInMarkers.statuses(List.of(running(new QuestTarget.Location(new Vector3d()), true)), MENU, READY).isEmpty());
    }

    @Test
    void aQuestNotReadyShowsGreyBelowOffers() {
        Map<String, CharacterMapStatus> statuses = TurnInMarkers.statuses(List.of(running(new QuestTarget.Character("farmer"), false)), MENU, quest -> false);

        assertEquals(new CharacterMapStatus(TurnInMarkers.PENDING_IMAGE, TurnInMarkers.PENDING_PRIORITY, false, List.of(ENTRY)), statuses.get("farmer"));
        assertTrue(TurnInMarkers.PENDING_PRIORITY < QuestOfferMarkers.PRIORITY);
    }

    @Test
    void aReadyQuestTurnsTheCharacterGolden() {
        QuestTargets.Running pending = running(new QuestTarget.Character("farmer"), false);
        QuestTargets.Running ready = running(new QuestTarget.Character("farmer"), false);

        Map<String, CharacterMapStatus> statuses = TurnInMarkers.statuses(List.of(pending, ready), MENU, quest -> quest == ready.quest());

        assertEquals(TurnInMarkers.IMAGE, statuses.get("farmer").image());
    }

    @Test
    void onlyGoldenTargetsAreReady() {
        QuestTargets.Running pending = running(new QuestTarget.Character("farmer"), false);
        QuestTargets.Running ready = running(new QuestTarget.Character("mage"), false);

        Map<String, CharacterMapStatus> statuses = TurnInMarkers.statuses(List.of(pending, ready), MENU, quest -> quest == ready.quest());

        assertEquals(Set.of("mage"), TurnInMarkers.ready(statuses));
    }

    private static QuestTargets.Running running(QuestTarget target, boolean tracked) {
        return new QuestTargets.Running(new Leaf(), target, tracked);
    }

    static final class Leaf extends AbstractQuestProgression<Leaf> {}
}
