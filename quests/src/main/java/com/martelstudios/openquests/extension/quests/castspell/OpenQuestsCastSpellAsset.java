package com.martelstudios.openquests.extension.quests.castspell;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

import javax.annotation.Nullable;

/**
 * Cast spells a number of times.
 */
public class OpenQuestsCastSpellAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsCastSpellAsset> CODEC =
        BuilderCodec.builder(OpenQuestsCastSpellAsset.class, OpenQuestsCastSpellAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("SpellToCast", OpenQuestsSpellFilter.CODEC), (asset, spell) -> asset.spellToCast = spell, asset -> asset.spellToCast)
                    .documentation("Filter for successful spell casts, with all spells accepted when omitted.")
                    .add()
                    .documentation("Defines a quest for casting spells.")
                    .build();

    /**
     * Left out, every spell counts.
     */
    @Nullable
    protected OpenQuestsSpellFilter spellToCast;

    private OpenQuestsCastSpellAsset() {}

    @Override
    public CastSpellQuestProgression.Builder builder() {
        return new CastSpellQuestProgression.Builder(this);
    }

    /**
     * @return the spells counted, {@code null} when every spell counts.
     */
    @Nullable
    public OpenQuestsSpellFilter getSpellToCast() {
        return spellToCast;
    }
}
