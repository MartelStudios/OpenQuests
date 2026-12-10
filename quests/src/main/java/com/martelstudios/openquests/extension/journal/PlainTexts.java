package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.core.util.MessageUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Messages as plain text, for what the client does not translate by itself.
 */
public final class PlainTexts {

    private PlainTexts() {}

    /**
     * @return the message as the player reads it, translated into their language where it can be.
     */
    @Nonnull
    public static String of(@Nonnull Message message, @Nullable String language) {
        String messageId = message.getMessageId();
        if (messageId == null || language == null) return message.getAnsiMessage();

        String translated = I18nModule.get().getMessage(language, messageId);
        if (translated == null) return message.getAnsiMessage();

        FormattedMessage formatted = message.getFormattedMessage();
        return MessageUtil.formatText(translated, formatted.params, formatted.messageParams);
    }
}
