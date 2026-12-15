package com.martelstudios.openquests.dialogues;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.dialogues.actions.QuestActionsFeature;
import com.martelstudios.openquests.dialogues.conditions.QuestConditionsFeature;
import com.martelstudios.openquests.dialogues.constraints.NearCharacterFeature;
import com.martelstudios.openquests.dialogues.givers.CharacterGiver;
import com.martelstudios.openquests.dialogues.givers.GiverQuestRecorder;
import com.martelstudios.openquests.dialogues.givers.ReleasedGiverQuests;
import com.martelstudios.openquests.dialogues.quests.LostCharacterQuests;
import com.martelstudios.openquests.dialogues.map.OpenQuestsDialoguesOverheadMarkers;
import com.martelstudios.openquests.dialogues.map.QuestOfferMarkers;
import com.martelstudios.openquests.dialogues.map.TurnInMarkers;
import com.martelstudios.openquests.dialogues.quests.deliver.DeliverFeature;
import com.martelstudios.openquests.dialogues.quests.dialogue.DialogueFeature;

import javax.annotation.Nonnull;

/**
 * Bridge between OpenQuests and OpenDialogues, so neither mod has to know the other. Each piece is a
 * feature registering itself, so this class only lists them.
 */
public class OpenQuestsDialoguesPlugin extends JavaPlugin {

    public OpenQuestsDialoguesPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        super.setup();

        // Set up by OpenQuests, which this plugin depends on and which sets up first
        OpenQuestsServices services = OpenQuestsServices.installed();

        CharacterGiver.register();

        DialogueFeature.register(this, services);
        DeliverFeature.register(this, services);
        LostCharacterQuests.register(this, services);
        ReleasedGiverQuests.register(this, services);
        GiverQuestRecorder.register(this);
        TurnInMarkers turnIns = TurnInMarkers.register(this, services);
        QuestOfferMarkers offers = QuestOfferMarkers.register(this, services);
        OpenQuestsDialoguesOverheadMarkers.register(this, offers, turnIns);
        QuestActionsFeature.register();
        QuestConditionsFeature.register();
        NearCharacterFeature.register();
    }
}
