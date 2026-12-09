package com.martelstudios.openquests.extension.quests.enterworld;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.utils.WorldNamePattern;

/**
 * Enter a world whose name matches a regular expression.
 */
public class OpenQuestsEnterWorldAsset extends OpenQuestAsset {

    public static final BuilderCodec<OpenQuestsEnterWorldAsset> CODEC =
        BuilderCodec.builder(OpenQuestsEnterWorldAsset.class, OpenQuestsEnterWorldAsset::new, OpenQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("WorldNamePattern", WorldNamePattern.CODEC, true), (asset, pattern) -> asset.worldNamePattern = pattern, asset -> asset.worldNamePattern)
                    .addValidator(Validators.nonNull())
                    .documentation("Regular expression matched against the entire name of the world entered.")
                    .add()
                    .documentation("Defines a quest for entering a matching world.")
                    .build();

    protected WorldNamePattern worldNamePattern;

    private OpenQuestsEnterWorldAsset() {}

    @Override
    public EnterWorldQuestProgression.Builder builder() {
        return new EnterWorldQuestProgression.Builder(this);
    }

    public WorldNamePattern getWorldNamePattern() {
        return worldNamePattern;
    }
}
