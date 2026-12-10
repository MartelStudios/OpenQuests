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
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnInMarkersTest {

    private static final ContextMenuItem ENTRY = new ContextMenuItem("Quest", "open");
    private static final Function<QuestTargets.Running, ContextMenuItem> MENU = quest -> ENTRY;

    @Test
    void statusesMergeTrackedAcrossQuests() {
        Map<String, CharacterMapStatus> statuses = TurnInMarkers.statuses(List.of(
            running(new QuestTarget.Character("farmer"), false),
            running(new QuestTarget.Character("farmer"), true),
            running(new QuestTarget.Character("mage"), false)), MENU);

        assertEquals(new CharacterMapStatus(TurnInMarkers.IMAGE, TurnInMarkers.PRIORITY, true, List.of(ENTRY)), statuses.get("farmer"));
        assertEquals(new CharacterMapStatus(TurnInMarkers.IMAGE, TurnInMarkers.PRIORITY, false, List.of(ENTRY)), statuses.get("mage"));
    }

    @Test
    void everyQuestOfACharacterHasItsEntry() {
        Map<String, CharacterMapStatus> statuses = TurnInMarkers.statuses(List.of(
            running(new QuestTarget.Character("farmer"), false),
            running(new QuestTarget.Character("farmer"), true)), quest -> new ContextMenuItem("Quest", quest.quest().getId().toString()));

        assertEquals(2, statuses.get("farmer").menu().size());
    }

    @Test
    void npcTargetsGiveNpcStatuses() {
        UUID giver = UUID.randomUUID();
        List<QuestTargets.Running> running = List.of(running(new QuestTarget.Npc(giver, "farmer"), false), running(new QuestTarget.Npc(giver, "farmer"), true));

        assertEquals(Map.of(giver, new CharacterMapStatus(TurnInMarkers.IMAGE, TurnInMarkers.PRIORITY, true, List.of(ENTRY))), TurnInMarkers.npcStatuses(running, MENU));
        assertTrue(TurnInMarkers.statuses(running, MENU).isEmpty());
    }

    @Test
    void locationTargetsIgnored() {
        assertTrue(TurnInMarkers.statuses(List.of(running(new QuestTarget.Location(new Vector3d()), true)), MENU).isEmpty());
    }

    private static QuestTargets.Running running(QuestTarget target, boolean tracked) {
        return new QuestTargets.Running(new Leaf(), target, tracked);
    }

    static final class Leaf extends AbstractQuestProgression<Leaf> {}
}
