package com.martelstudios.openquests.extension.rewards.choice;

import com.martelstudios.openquests.extension.OpenQuestsPlugin;
import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.extension.themes.Theme;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.utils.EntityComponents;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.UUID;

/**
 * Lets the player pick what they get, in a popup: {@code Choices} picks among its rewards, each
 * taken at most {@code Count} times. It stays owed until every pick is spent, so a popup closed
 * halfway reopens on the next claim with the picks that are left.
 */
public class OpenQuestsChoiceReward extends QuestReward {

    public static final BuilderCodec<OpenQuestsChoiceReward> CODEC = BuilderCodec.builder(OpenQuestsChoiceReward.class, OpenQuestsChoiceReward::new, QuestReward.BASE_CODEC)
                                                                       .append(new KeyedCodec<>("Choices", Codec.INTEGER), (reward, choices) -> reward.choices = choices, reward -> Integer.valueOf(reward.choices))
                                                                       .addValidator(Validators.min(1))
                                                                       .documentation("Number of picks the player can make, defaulting to one.")
                                                                       .add()
                                                                       .append(new KeyedCodec<>("Rewards", new ArrayCodec<>(OpenQuestsChoiceEntry.CODEC, OpenQuestsChoiceEntry[]::new), true), (reward, entries) -> reward.entries = entries, reward -> reward.entries)
                                                                       .addValidator(Validators.nonEmptyArray())
                                                                       .documentation("Entries offered to the player, empty by default.")
                                                                       .add()
                                                                       .documentation("Lets the player choose rewards from a list.")
                                                                       .build();

    protected int choices = 1;

    protected OpenQuestsChoiceEntry[] entries = new OpenQuestsChoiceEntry[0];

    private OpenQuestsChoiceReward() {}

    private OpenQuestsChoiceReward(@Nonnull OpenQuestsChoiceReward source, int choices, @Nonnull OpenQuestsChoiceEntry[] entries) {
        this.autoClaim = source.autoClaim;
        this.choices = choices;
        this.entries = entries;
    }

    /**
     * Opens the popup and grants nothing itself: the picks do, from the popup. Left owed for a
     * player out of world, who has no screen to show it on.
     */
    @Override
    public boolean grant(@Nonnull OpenQuestsServices services, @Nonnull UUID sourceQuestId, @Nonnull EntityComponents playerComponents) {
        Ref<EntityStore> reference = playerComponents.getReference();
        Player player = playerComponents.getComponent(Player.getComponentType());
        PlayerRef playerRef = playerComponents.getComponent(PlayerRef.getComponentType());
        if (reference == null || player == null || playerRef == null) return false;

        player.getPageManager().openCustomPage(reference, reference.getStore(), new ChoiceRewardPage(services, playerRef, sourceQuestId, this, journalTheme()));
        return false;
    }

    /**
     * @return the journal theme the server draws with, Classic before the plugin is up.
     */
    @Nonnull
    private static Theme journalTheme() {
        OpenQuestsPlugin plugin = OpenQuestsPlugin.get();
        return plugin == null || plugin.getThemes() == null ? QuestThemes.classicJournalTheme() : plugin.getThemes().journalTheme();
    }

    /**
     * @return how many picks are left.
     */
    public int getChoices() {
        return choices;
    }

    /**
     * @return the rewards that can still be picked, in the order written.
     */
    @Nonnull
    public OpenQuestsChoiceEntry[] getEntries() {
        return entries;
    }

    /**
     * A new instance rather than this one changed: this one may be the asset's own, shared by
     * every player it is owed to.
     *
     * @return what is left once that entry is picked, {@code null} once nothing is.
     */
    @Nullable
    OpenQuestsChoiceReward afterPicking(int index) {
        OpenQuestsChoiceEntry[] left = entries.clone();
        left[index] = new OpenQuestsChoiceEntry(left[index].reward, left[index].count - 1);
        left = Arrays.stream(left).filter(entry -> entry.count > 0).toArray(OpenQuestsChoiceEntry[]::new);

        if (choices <= 1 || left.length == 0) return null;
        return new OpenQuestsChoiceReward(this, choices - 1, left);
    }

    /**
     * One reward of the choice and how many times it can be picked, 1 when left out.
     */
    public static class OpenQuestsChoiceEntry {

        public static final BuilderCodec<OpenQuestsChoiceEntry> CODEC = BuilderCodec.builder(OpenQuestsChoiceEntry.class, OpenQuestsChoiceEntry::new)
                                                                    .append(new KeyedCodec<>("Reward", QuestReward.CODEC, true), (entry, reward) -> entry.reward = reward, entry -> entry.reward)
                                                                    .addValidator(Validators.nonNull())
                                                                    .documentation("Reward granted each time this entry is picked.")
                                                                    .add()
                                                                    .append(new KeyedCodec<>("Count", Codec.INTEGER), (entry, count) -> entry.count = count, entry -> Integer.valueOf(entry.count))
                                                                    .addValidator(Validators.min(1))
                                                                    .documentation("Maximum number of times this entry can be picked, defaulting to one.")
                                                                    .add()
                                                                    .documentation("Defines a selectable reward and its pick limit.")
                                                                    .build();

        protected QuestReward reward;

        protected int count = 1;

        private OpenQuestsChoiceEntry() {}

        private OpenQuestsChoiceEntry(@Nonnull QuestReward reward, int count) {
            this.reward = reward;
            this.count = count;
        }

        /**
         * @return the reward granted when this entry is picked.
         */
        @Nonnull
        public QuestReward getReward() {
            return reward;
        }

        /**
         * @return how many more times it can be picked.
         */
        public int getCount() {
            return count;
        }
    }
}
