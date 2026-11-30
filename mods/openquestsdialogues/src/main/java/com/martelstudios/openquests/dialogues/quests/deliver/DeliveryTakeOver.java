package com.martelstudios.openquests.dialogues.quests.deliver;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opendialogues.characters.OpenDialogueCharacterAsset;
import com.martelstudios.opendialogues.characters.events.CharacterEvent;
import com.martelstudios.opendialogues.characters.traits.CharacterTrait;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;
import com.martelstudios.opendialogues.sessions.DialogueSource;
import com.martelstudios.opendialogues.triggers.DialogueTriggers;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.targets.QuestTarget;
import com.martelstudios.openquests.dialogues.givers.TargetMode;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Takes F over on a character a running delivery targets, when the player carries something it
 * still misses, and shows the delivery screen before the character's normal behaviour.
 */
public final class DeliveryTakeOver {

    private final QuestProgressionService progression;

    /**
     * @param progression where the running deliveries are looked up on each press.
     */
    public DeliveryTakeOver(@Nonnull QuestProgressionService progression) {
        this.progression = progression;
    }

    /**
     * Picks the first running delivery the press is for; a later F reaches the next one.
     */
    public void onUsing(@Nonnull CharacterEvent.Using event) {
        PlayerRef player = event.getPlayer();
        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid() || !ref.getStore().isInThread()) return;

        List<DeliverQuestProgression> quests = running(player.getUuid());
        if (quests.isEmpty()) return;
        DeliveryInventory inventory = DeliveryInventory.of(ref.getStore(), ref);

        List<QuestTarget> targets = new ArrayList<>();
        List<int[]> missing = new ArrayList<>();
        List<int[]> covered = new ArrayList<>();
        List<Boolean> partial = new ArrayList<>();
        for (DeliverQuestProgression quest : quests) {
            OpenQuestsDeliverAsset asset = quest.getAsset();
            int[] questMissing = Deliveries.missing(quest);
            targets.add(asset.target(quest));
            missing.add(questMissing);
            covered.add(DeliveryTake.take(inventory.ids, inventory.quantities, DeliveryInventory.filters(asset.getItems()), questMissing).perItem());
            partial.add(asset.isPartial());
        }

        int picked = pick(targets, missing, covered, partial, event.getCharacter(), event.getUuid());
        if (picked < 0) return;
        event.setCancelled(true);

        DeliverQuestProgression quest = quests.get(picked);
        DialogueSource source = new DialogueSource(event.getUuid(), event.getCharacter(), event.getName(), event.getEpithet());
        OpenDialoguesTarget dialogue = quest.getAsset().getDialogue();
        if (dialogue != null) DialogueTriggers.openFor(player, dialogue, source, "Delivery quest '" + quest.getAssetId() + "'");
        else DeliveryScreen.open(player, quest, source, answersF(event.getCharacter()), Deliveries.givable(quest, inventory));
    }

    /**
     * Lets the character answer F while some delivery to it, or to one of its NPCs, runs, so a name
     * only character can receive one.
     */
    public boolean demanded(@Nonnull String characterId) {
        for (UUID questId : progression.getQuestIdsForType(DeliverQuestProgression.class)) {
            if (progression.getLiveQuest(questId) instanceof DeliverQuestProgression quest && !quest.isOver() && quest.getAsset() != null && characterId.equals(TargetMode.characterOf(quest.getAsset().target(quest)))) return true;
        }
        return false;
    }

    /**
     * @param missing per quest, what each item still misses.
     * @param covered per quest, how many of each item a delivery would take now.
     * @param partial per quest, whether it accepts part of its items, else it waits for all of them.
     * @return the index of the first quest aimed at that NPC that a delivery would feed now, -1 for none.
     */
    static int pick(@Nonnull List<QuestTarget> targets, @Nonnull List<int[]> missing, @Nonnull List<int[]> covered, @Nonnull List<Boolean> partial, @Nonnull String characterId, @Nonnull UUID npc) {
        for (int quest = 0; quest < targets.size(); quest++) {
            if (!TargetMode.accepts(targets.get(quest), characterId, npc)) continue;
            int[] questMissing = missing.get(quest);
            int[] questCovered = covered.get(quest);
            if (!partial.get(quest)) {
                if (DeliveryTake.whole(questCovered, questMissing)) return quest;
                continue;
            }
            for (int item = 0; item < questMissing.length; item++) {
                if (questMissing[item] > 0 && questCovered[item] > 0) return quest;
            }
        }
        return -1;
    }

    /**
     * Leaves out a quest whose constraints refuse this player's progress now, such as a step a
     * composite has not reached yet, since its screen would take nothing.
     */
    @Nonnull
    private List<DeliverQuestProgression> running(@Nonnull UUID playerId) {
        List<DeliverQuestProgression> running = new ArrayList<>();
        for (UUID questId : progression.getQuestIdsForType(DeliverQuestProgression.class)) {
            if (progression.getLiveQuest(questId) instanceof DeliverQuestProgression quest && !quest.isOver() && quest.getAsset() != null && quest.getPlayers().contains(playerId) && quest.allowsProgress(playerId)) running.add(quest);
        }
        return running;
    }

    private static boolean answersF(@Nonnull String characterId) {
        OpenDialogueCharacterAsset character = OpenDialogueCharacterAsset.getCharacter(characterId);
        if (character == null) return false;
        for (CharacterTrait trait : character.getTraits()) {
            if (trait.consumesUse()) return true;
        }
        return false;
    }
}
