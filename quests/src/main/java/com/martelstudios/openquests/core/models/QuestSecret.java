package com.martelstudios.openquests.core.models;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Shows a listed quest as a question mark until a given moment. {@link QuestVisibility} says when
 * the quest appears, this says when it can be read.
 */
public final class QuestSecret {

    /**
     * What a secret may leave readable.
     */
    public enum Part {
        ICON,
        TITLE,
        DESCRIPTION,
        /** The short description included, which names them. */
        OBJECTIVES,
        CONDITIONS,
        REWARDS
    }

    private static final Part[] NONE = new Part[0];

    public static final BuilderCodec<QuestSecret> CODEC =
        BuilderCodec.builder(QuestSecret.class, QuestSecret::new)
                    .append(new KeyedCodec<>("Until", new EnumCodec<>(QuestVisibility.class)), (secret, until) -> { if (until != null) secret.until = until; }, secret -> secret.until)
                    .documentation("When the quest is revealed, WhenStarted by default. Always is refused.")
                    .add()
                    .append(new KeyedCodec<>("Show", new ArrayCodec<>(new EnumCodec<>(Part.class), Part[]::new)), (secret, show) -> { if (show != null) secret.show = show; }, secret -> secret.show)
                    .documentation("Parts left readable meanwhile, none by default.")
                    .add()
                    .append(new KeyedCodec<>("HintKey", Codec.STRING), (secret, key) -> secret.hintKey = key, secret -> secret.hintKey)
                    .documentation("Translation key of a hint shown meanwhile, omitted by default.")
                    .add()
                    .documentation("Shows the quest as a question mark until a given moment.")
                    .build();

    private QuestVisibility until = QuestVisibility.WHEN_STARTED;
    private Part[] show = NONE;

    @Nullable
    private String hintKey;

    private QuestSecret() {}

    public QuestSecret(@Nonnull QuestVisibility until, @Nullable String hintKey, @Nonnull Part... show) {
        this.until = until;
        this.hintKey = hintKey;
        this.show = show;
    }

    /**
     * @return when the quest stops being a secret.
     */
    @Nonnull
    public QuestVisibility getUntil() {
        return until;
    }

    /**
     * @return whether that part stays readable while the quest is a secret.
     */
    public boolean shows(@Nonnull Part part) {
        return Arrays.asList(show).contains(part);
    }

    /**
     * @return the translation key of the hint, or {@code null} for none.
     */
    @Nullable
    public String getHintKey() {
        return hintKey;
    }

    /**
     * @return what is wrong with this secret, {@code null} when nothing is.
     */
    @Nullable
    public String findError() {
        return until == QuestVisibility.ALWAYS ? "has a Secret until Always, so never a secret" : null;
    }
}
