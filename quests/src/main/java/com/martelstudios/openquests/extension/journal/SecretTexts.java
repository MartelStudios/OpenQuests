package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestSecret;

import javax.annotation.Nonnull;

/**
 * What the journal says of a quest still a secret, in place of its own words.
 */
final class SecretTexts {

    static final String STATUS_KEY = "openquests.page.status.secret";

    private static final String HINT_COLOR = "#e8c67a";
    private static final String SUMMARY_COLOR = "#c9d4e5";

    private SecretTexts() {}

    /**
     * @return the name of a quest whose own must not be read.
     */
    @Nonnull
    static Message unknown() {
        return Message.translation("openquests.page.secret.title");
    }

    @Nonnull
    static Message title(@Nonnull OpenQuestAsset asset, @Nonnull QuestSecret secret) {
        return secret.shows(QuestSecret.Part.TITLE) ? AbstractQuestProgression.titleOf(asset) : unknown();
    }

    /**
     * @return the hint, then what to do where the secret shows it, empty without either.
     */
    @Nonnull
    static Message summary(@Nonnull OpenQuestAsset asset, @Nonnull QuestSecret secret) {
        Message task = secret.shows(QuestSecret.Part.OBJECTIVES) ? AbstractQuestProgression.shortDescriptionOf(asset) : Message.raw("");
        if (secret.getHintKey() == null) return task;

        Message hint = Message.translation(secret.getHintKey()).color(HINT_COLOR);
        return task.getMessageId() == null ? hint : hint.insert("\n").insert(task.color(SUMMARY_COLOR));
    }

    @Nonnull
    static Message description(@Nonnull OpenQuestAsset asset, @Nonnull QuestSecret secret) {
        return secret.shows(QuestSecret.Part.DESCRIPTION) ? AbstractQuestProgression.descriptionOf(asset) : Message.raw("");
    }
}
