package com.martelstudios.openquests.extension.rewards.random;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.utils.EntityComponents;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Grants one of its rewards, drawn by weight. Weights are relative, so they need not add up to
 * anything: 3 and 1 is three chances in four.
 */
public class OpenQuestsRandomReward extends QuestReward {

    public static final BuilderCodec<OpenQuestsRandomReward> CODEC = BuilderCodec.builder(OpenQuestsRandomReward.class, OpenQuestsRandomReward::new, QuestReward.BASE_CODEC)
                                                                       .append(new KeyedCodec<>("Rewards", new ArrayCodec<>(OpenQuestsRandomEntry.CODEC, OpenQuestsRandomEntry[]::new), true), (reward, entries) -> reward.entries = entries, reward -> reward.entries)
                                                                       .addValidator(Validators.nonEmptyArray())
                                                                       .documentation("Weighted entries eligible for the draw, empty by default.")
                                                                       .add()
                                                                       .documentation("Draws one reward from a weighted list.")
                                                                       .build();

    protected OpenQuestsRandomEntry[] entries = new OpenQuestsRandomEntry[0];

    private OpenQuestsRandomReward() {}

    /**
     * Draws again on every attempt: a reward that failed granted nothing, so nothing was won yet.
     */
    @Override
    public boolean grant(@Nonnull OpenQuestsServices services, @Nonnull UUID sourceQuestId, @Nonnull EntityComponents playerComponents) {
        return draw().reward.grant(services, sourceQuestId, playerComponents);
    }

    /**
     * @return the rewards it draws from, in the order written.
     */
    @Nonnull
    public OpenQuestsRandomEntry[] getEntries() {
        return entries;
    }

    /**
     * @return the sum of every weight, what each entry's chance is out of.
     */
    public double getTotalWeight() {
        double total = 0;
        for (OpenQuestsRandomEntry entry : entries) total += entry.weight;
        return total;
    }

    @Nonnull
    private OpenQuestsRandomEntry draw() {
        double roll = ThreadLocalRandom.current().nextDouble(getTotalWeight());
        for (OpenQuestsRandomEntry entry : entries) {
            roll -= entry.weight;
            if (roll < 0) return entry;
        }
        // Only reached through rounding on the last entry
        return entries[entries.length - 1];
    }

    /**
     * One reward of the draw and its weight, 1 when left out.
     */
    public static class OpenQuestsRandomEntry {

        public static final BuilderCodec<OpenQuestsRandomEntry> CODEC = BuilderCodec.builder(OpenQuestsRandomEntry.class, OpenQuestsRandomEntry::new)
                                                                    .append(new KeyedCodec<>("Reward", QuestReward.CODEC, true), (entry, reward) -> entry.reward = reward, entry -> entry.reward)
                                                                    .addValidator(Validators.nonNull())
                                                                    .documentation("Reward granted when this entry is drawn.")
                                                                    .add()
                                                                    .append(new KeyedCodec<>("Weight", Codec.DOUBLE), (entry, weight) -> entry.weight = weight, entry -> Double.valueOf(entry.weight))
                                                                    .addValidator(Validators.greaterThan(0.0))
                                                                    .documentation("Relative chance of drawing this entry, defaulting to one.")
                                                                    .add()
                                                                    .documentation("Defines one weighted entry in a random reward.")
                                                                    .build();

        protected QuestReward reward;

        protected double weight = 1;

        private OpenQuestsRandomEntry() {}

        /**
         * @return the reward granted when this entry is drawn.
         */
        @Nonnull
        public QuestReward getReward() {
            return reward;
        }

        /**
         * @return its weight, relative to the others of the draw.
         */
        public double getWeight() {
            return weight;
        }
    }
}
