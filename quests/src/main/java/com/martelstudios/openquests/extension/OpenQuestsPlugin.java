package com.martelstudios.openquests.extension;

import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.extension.assign.OpenQuestsAssignInteraction;
import com.martelstudios.openquests.extension.constraints.condition.ConditionConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.death.DeathConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.location.LocationConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.players.PlayersConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.repeat.RepeatConstraintsFeature;
import com.martelstudios.openquests.extension.constraints.time.TimeConstraintsFeature;
import com.martelstudios.openquests.extension.feedback.FeedbackFeature;
import com.martelstudios.openquests.extension.hud.HudFeature;
import com.martelstudios.openquests.extension.journal.JournalFeature;
import com.martelstudios.openquests.extension.listener.ListenerFeature;
import com.martelstudios.openquests.extension.quests.breakblock.BreakBlockFeature;
import com.martelstudios.openquests.extension.quests.composite.CompositeFeature;
import com.martelstudios.openquests.extension.quests.castspell.CastSpellFeature;
import com.martelstudios.openquests.extension.quests.consumeitem.ConsumeItemFeature;
import com.martelstudios.openquests.extension.quests.craft.CraftFeature;
import com.martelstudios.openquests.extension.quests.dropitem.DropItemFeature;
import com.martelstudios.openquests.extension.quests.enterworld.EnterWorldFeature;
import com.martelstudios.openquests.extension.quests.gather.GatherFeature;
import com.martelstudios.openquests.extension.quests.interactivelypickup.InteractivelyPickupFeature;
import com.martelstudios.openquests.extension.quests.kill.KillFeature;
import com.martelstudios.openquests.extension.quests.loot.LootFeature;
import com.martelstudios.openquests.extension.quests.movement.MovementFeature;
import com.martelstudios.openquests.extension.quests.playertick.PlayerTickFeature;
import com.martelstudios.openquests.extension.quests.wait.WaitFeature;
import com.martelstudios.openquests.extension.quests.stat.LoseStatFeature;
import com.martelstudios.openquests.extension.quests.noop.NoOpFeature;
import com.martelstudios.openquests.extension.quests.pickupitem.PickupItemFeature;
import com.martelstudios.openquests.extension.quests.placeblock.PlaceBlockFeature;
import com.martelstudios.openquests.extension.quests.quantity.QuantityFeature;
import com.martelstudios.openquests.extension.quests.queststate.QuestStateFeature;
import com.martelstudios.openquests.extension.quests.reachlocation.ReachLocationFeature;
import com.martelstudios.openquests.extension.quests.reachvalue.ReachValueFeature;
import com.martelstudios.openquests.extension.quests.triggervolume.TriggerVolumeFeature;
import com.martelstudios.openquests.extension.quests.useblock.UseBlockFeature;
import com.martelstudios.openquests.extension.quests.useentity.UseEntityFeature;
import com.martelstudios.openquests.extension.rewards.choice.ChoiceRewardFeature;
import com.martelstudios.openquests.extension.rewards.command.CommandRewardFeature;
import com.martelstudios.openquests.extension.rewards.droplist.DroplistRewardFeature;
import com.martelstudios.openquests.extension.rewards.effect.EffectRewardFeature;
import com.martelstudios.openquests.extension.rewards.grantquest.GrantQuestRewardFeature;
import com.martelstudios.openquests.extension.rewards.item.ItemRewardFeature;
import com.martelstudios.openquests.extension.rewards.random.RandomRewardFeature;
import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.extension.themes.ThemesFeature;
import com.martelstudios.openquests.extension.track.QuestTrackService;
import com.martelstudios.openquests.extension.map.MapFeature;
import com.martelstudios.openquests.extension.map.QuestTargets;

import javax.annotation.Nonnull;

/**
 * The quest and reward types shipped on top of OpenQuestsCore. Each feature registers itself, so
 * this class only lists them, which is also the shape another plugin should copy to add its own.
 */
public class OpenQuestsPlugin extends JavaPlugin {

    private static OpenQuestsPlugin instance;

    private QuestTrackService tracks;

    private MapFeature map;

    private QuestThemes themes;

    public OpenQuestsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
    }

    /**
     * @return the loaded plugin, for mods reaching its services.
     */
    public static OpenQuestsPlugin get() {
        return instance;
    }

    /**
     * @return which quests each player tracks, for mods drawing them.
     */
    @Nonnull
    public QuestTrackService getTrackService() {
        return tracks;
    }

    /**
     * @return where each player's running quests lead, for mods showing it.
     */
    @Nonnull
    public QuestTargets getQuestTargets() {
        return map.targets();
    }

    /**
     * @return the journal and HUD displays and the themes they are drawn with, for mods adding a display.
     */
    @Nonnull
    public QuestThemes getThemes() {
        return themes;
    }

    @Override
    protected void shutdown() {
        if (map != null) map.shutdown();
        super.shutdown();
    }

    @Override
    protected void setup() {
        super.setup();

        // Set up by OpenQuestsCore, which this plugin depends on and which sets up first
        OpenQuestsServices services = OpenQuestsServices.installed();

        themes = ThemesFeature.register(this, services);

        // Shared machinery, before the types that declare themselves to it
        ListenerFeature.register(this, services);
        tracks = new QuestTrackService(services.getQuestProgressionService(), services.getQuestPlayerStateService(), services.events());

        // Quests
        GatherFeature.register(this, services);
        InteractivelyPickupFeature.register(this, services);
        DropItemFeature.register(this, services);
        PickupItemFeature.register(this, services);
        ReachLocationFeature.register(this, services);
        EnterWorldFeature.register(this, services);
        ReachValueFeature.register(this, services);
        TriggerVolumeFeature.register(this, services);
        CompositeFeature.register(this, services);
        HudFeature.register(this, services, tracks, themes);
        JournalFeature.register(this, services, tracks, themes);
        map = new MapFeature(this, services, tracks);
        FeedbackFeature.register(this, services);
        KillFeature.register(this, services);
        LootFeature.register(this, services);
        CraftFeature.register(this, services);
        UseBlockFeature.register(this, services);
        BreakBlockFeature.register(this, services);
        PlaceBlockFeature.register(this, services);
        ConsumeItemFeature.register(this, services);
        CastSpellFeature.register(this, services);
        UseEntityFeature.register(this, services);
        QuestStateFeature.register(this, services);
        MovementFeature.register(this, services);
        WaitFeature.register(this, services);
        PlayerTickFeature.register(this, services);
        LoseStatFeature.register(this, services);
        QuantityFeature.register(this, services);
        NoOpFeature.register(this, services);

        // Rewards
        ItemRewardFeature.register(this, services);
        GrantQuestRewardFeature.register(this, services);
        CommandRewardFeature.register(this, services);
        RandomRewardFeature.register(this, services);
        ChoiceRewardFeature.register(this, services);
        EffectRewardFeature.register(this, services);
        DroplistRewardFeature.register(this, services);

        // Items handing quests out
        getCodecRegistry(Interaction.CODEC).register(OpenQuestsAssignInteraction.TYPE, OpenQuestsAssignInteraction.class, OpenQuestsAssignInteraction.CODEC);

        // Constraints
        TimeConstraintsFeature.register(this, services);
        LocationConstraintsFeature.register(this, services);
        ConditionConstraintsFeature.register(this, services);
        PlayersConstraintsFeature.register(this, services);
        DeathConstraintsFeature.register(this, services);
        RepeatConstraintsFeature.register(this, services);
    }
}
