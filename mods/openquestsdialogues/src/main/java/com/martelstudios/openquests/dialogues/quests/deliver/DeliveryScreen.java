package com.martelstudios.openquests.dialogues.quests.deliver;

import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opendialogues.actions.impl.character.OpenDialoguesUseCharacterAction;
import com.martelstudios.opendialogues.actions.impl.close.OpenDialoguesCloseAction;
import com.martelstudios.opendialogues.api.PlayerTexts;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.dialogues.OpenDialoguesResponse;
import com.martelstudios.opendialogues.sessions.DialogueSource;
import com.martelstudios.opendialogues.triggers.DialogueTriggers;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The delivery screen a quest without its own dialogue shows, written for the player in their
 * language since a dialogue built in code shows its texts as given.
 */
public final class DeliveryScreen {

    public static final String DIALOGUE_ID = "OpenQuestsDialogues_Delivery";

    private DeliveryScreen() {}

    /**
     * Names what the player can hand over or show, one button per item, or a single one for a
     * whole-only quest, whose long list would not fit a button. Progress stays in the HUD and journal.
     *
     * @param answersF whether the character has its own F to hand back to, else the screen says goodbye.
     * @param givable  how many of each item id its button would take now, in inventory order.
     */
    public static void open(@Nonnull PlayerRef player, @Nonnull DeliverQuestProgression quest, @Nonnull DialogueSource source, boolean answersF, @Nonnull Map<String, Integer> givable) {
        OpenQuestsDeliverAsset asset = quest.getAsset();
        String verb = asset.isTake() ? "give" : "show";
        List<String> lines = new ArrayList<>();
        List<OpenDialoguesResponse> responses = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : givable.entrySet()) {
            Item item = Item.getAssetMap().getAsset(entry.getKey());
            String name = item == null ? entry.getKey() : PlayerTexts.translate(player, item.getTranslationKey(), Map.of());
            String line = entry.getValue() + " " + name;
            lines.add(line);
            if (!asset.isPartial()) continue;
            responses.add(OpenDialoguesResponse.generated("Give_" + entry.getKey(), text(player, "delivery." + verb, Map.of("item", line)), new DeliveryGiveAction(quest.getAssetId(), entry.getKey(), answersF))
                                               .withIcon(item == null ? null : item.getIcon()));
        }
        if (!asset.isPartial()) responses.add(OpenDialoguesResponse.generated("GiveAll", text(player, "delivery." + verb + "All", Map.of()), new DeliveryGiveAction(quest.getAssetId(), null, answersF)));

        String page = text(player, asset.isTake() ? "delivery.list" : "delivery.showList", Map.of("items", String.join(", ", lines)));
        responses.add(answersF
                      ? OpenDialoguesResponse.generated("SomethingElse", text(player, "delivery.other", Map.of()), new OpenDialoguesUseCharacterAction())
                      : OpenDialoguesResponse.generated("Goodbye", PlayerTexts.translate(player, "opendialogues.character.goodbye", Map.of()), new OpenDialoguesCloseAction()));

        OpenDialogueAsset dialogue = OpenDialogueAsset.generated(DIALOGUE_ID, null, true, new String[]{page}, responses.toArray(OpenDialoguesResponse[]::new));
        DialogueTriggers.openFor(player, dialogue, source);
    }

    @Nonnull
    private static String text(@Nonnull PlayerRef player, @Nonnull String key, @Nonnull Map<String, String> params) {
        return PlayerTexts.translate(player, "openquestsdialogues." + key, params);
    }
}
