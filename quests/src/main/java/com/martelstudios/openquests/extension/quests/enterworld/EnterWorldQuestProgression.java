package com.martelstudios.openquests.extension.quests.enterworld;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.utils.WorldNamePattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Quest completed by entering a world whose name matches the pattern.
 */
public class EnterWorldQuestProgression extends AbstractQuestProgression<EnterWorldQuestProgression> {

    public static final BuilderCodec<EnterWorldQuestProgression> CODEC = BuilderCodec.builder(EnterWorldQuestProgression.class, EnterWorldQuestProgression::new, AbstractQuestProgression.BASE_CODEC)
                                                                                     .append(new KeyedCodec<>("WorldNamePattern", WorldNamePattern.CODEC), (quest, pattern) -> quest.worldNamePattern = pattern, quest -> quest.worldNamePattern)
                                                                                     .documentation("Overrides the world name pattern for this instance, falling back to the asset when omitted.")
                                                                                     .add()
                                                                                     .documentation("Stores progress for a quest about entering a matching world.")
                                                                                     .build();

    /**
     * Overrides the asset's pattern for this instance alone.
     */
    @Nullable
    private WorldNamePattern worldNamePattern;

    @Override
    public OpenQuestsEnterWorldAsset getAsset() {
        return (OpenQuestsEnterWorldAsset) super.getAsset();
    }

    /**
     * @return this instance's pattern if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public WorldNamePattern getWorldNamePattern() {
        return worldNamePattern != null ? worldNamePattern : getAsset().getWorldNamePattern();
    }

    protected EnterWorldQuestProgression() {}

    /**
     * Sets up an enter world quest, whose pattern can be overridden for that quest alone.
     */
    public static final class Builder extends AbstractQuestProgression.Builder<EnterWorldQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsEnterWorldAsset asset) {
            super(new EnterWorldQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's pattern for this quest alone, matched against the whole world name.
         */
        public Builder worldNamePattern(@Nullable String worldNamePattern) {
            quest().worldNamePattern = WorldNamePattern.ofNullable(worldNamePattern);
            return this;
        }
    }

    /**
     * @return {@code true} when the whole world name matches this quest's pattern.
     */
    public boolean matchesWorld(@Nonnull String worldName) {
        return getWorldNamePattern().matches(worldName);
    }

    @Nonnull
    @Override
    public Message getDefaultTitle() {
        return Message.translation("openquests.quest.default.enter-world")
                      .param("world", getWorldNamePattern().getSource());
    }
}
