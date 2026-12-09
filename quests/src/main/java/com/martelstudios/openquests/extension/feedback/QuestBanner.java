package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.Message;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * What a quest banner says, whatever theme draws it.
 *
 * @param kind     what happened, which picks the banner's dressing
 * @param status   the line naming it, such as "Quest completed"
 * @param title    the quest's name
 * @param subtitle an extra line, or {@code null} to leave it out
 */
public record QuestBanner(@Nonnull QuestBannerKind kind, @Nonnull Message status, @Nonnull Message title, @Nullable Message subtitle) {
}
