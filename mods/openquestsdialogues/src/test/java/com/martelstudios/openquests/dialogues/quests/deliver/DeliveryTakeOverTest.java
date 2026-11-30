package com.martelstudios.openquests.dialogues.quests.deliver;

import com.martelstudios.openquests.core.targets.QuestTarget;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeliveryTakeOverTest {

    private static final QuestTarget FARMER = new QuestTarget.Character("Farmer");

    private static final List<Boolean> PARTIALS = List.of(true, true);

    @Test
    void a_whole_only_quest_is_skipped_while_part_is_missing() {
        assertEquals(-1, DeliveryTakeOver.pick(List.of(FARMER), List.of(new int[]{1, 1}), List.of(new int[]{1, 0}), List.of(false), "Farmer", UUID.randomUUID()));
    }

    @Test
    void a_whole_only_quest_is_picked_once_everything_is_carried() {
        assertEquals(0, DeliveryTakeOver.pick(List.of(FARMER), List.of(new int[]{1, 1}), List.of(new int[]{1, 1}), List.of(false), "Farmer", UUID.randomUUID()));
    }

    @Test
    void the_first_matching_quest_wins() {
        assertEquals(0, DeliveryTakeOver.pick(List.of(FARMER, FARMER), List.of(new int[]{5}, new int[]{5}), List.of(new int[]{1}, new int[]{1}), PARTIALS, "Farmer", UUID.randomUUID()));
    }

    @Test
    void a_quest_with_nothing_missing_is_skipped() {
        assertEquals(1, DeliveryTakeOver.pick(List.of(FARMER, FARMER), List.of(new int[]{0}, new int[]{3}), List.of(new int[]{4}, new int[]{4}), PARTIALS, "Farmer", UUID.randomUUID()));
    }

    @Test
    void a_quest_whose_items_are_not_carried_is_skipped() {
        assertEquals(1, DeliveryTakeOver.pick(List.of(FARMER, FARMER), List.of(new int[]{5, 2}, new int[]{5}), List.of(new int[]{0, 0}, new int[]{2}), PARTIALS, "Farmer", UUID.randomUUID()));
    }

    @Test
    void another_character_quest_is_skipped() {
        assertEquals(-1, DeliveryTakeOver.pick(List.of(new QuestTarget.Character("Mage")), List.of(new int[]{5}), List.of(new int[]{5}), PARTIALS, "Farmer", UUID.randomUUID()));
    }

    @Test
    void a_carried_item_that_is_complete_does_not_count() {
        assertEquals(-1, DeliveryTakeOver.pick(List.of(FARMER), List.of(new int[]{0, 3}), List.of(new int[]{6, 0}), PARTIALS, "Farmer", UUID.randomUUID()));
    }
}
