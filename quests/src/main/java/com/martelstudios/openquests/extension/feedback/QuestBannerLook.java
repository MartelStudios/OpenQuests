package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * How a HUD theme draws the banner a quest ends on: the documents shown while it fades in and holds,
 * then while it fades out, how many pre-tinted copies of the text each holds, and how long each phase lasts.
 *
 * @param in            document drawn while the banner fades in and holds
 * @param out           document drawn while it fades out
 * @param textLevels    number of {@code #Text{n}} copies in both documents, from faintest to opaque
 * @param fadeInMillis  time to step through every level on the way in
 * @param holdMillis    time the opaque banner stays
 * @param fadeOutMillis time to step back down before the banner is removed
 */
public record QuestBannerLook(@Nonnull String in, @Nonnull String out, int textLevels, long fadeInMillis, long holdMillis, long fadeOutMillis) {

    static final int DEFAULT_FADE_IN_MILLIS = 300;
    static final int DEFAULT_HOLD_MILLIS = 3000;
    static final int DEFAULT_FADE_OUT_MILLIS = 600;

    public static final BuilderCodec<Declaration> CODEC = BuilderCodec.builder(Declaration.class, Declaration::new)
                                                                      .append(new KeyedCodec<>("In", Codec.STRING), (banner, in) -> banner.in = in, banner -> banner.in)
                                                                      .addValidator(Validators.nonNull())
                                                                      .documentation("UI document drawn while the banner fades in and holds.")
                                                                      .add()
                                                                      .append(new KeyedCodec<>("Out", Codec.STRING), (banner, out) -> banner.out = out, banner -> banner.out)
                                                                      .addValidator(Validators.nonNull())
                                                                      .documentation("UI document drawn while the banner fades out.")
                                                                      .add()
                                                                      .append(new KeyedCodec<>("TextLevels", Codec.INTEGER), (banner, levels) -> banner.textLevels = levels, banner -> banner.textLevels)
                                                                      .addValidator(Validators.nonNull())
                                                                      .addValidator(Validators.min(1))
                                                                      .documentation("Number of #Text1 to #TextN copies in both documents, from faintest to opaque.")
                                                                      .add()
                                                                      .append(new KeyedCodec<>("FadeInMillis", Codec.INTEGER), (banner, millis) -> banner.fadeInMillis = millis, banner -> banner.fadeInMillis)
                                                                      .addValidator(Validators.min(0))
                                                                      .documentation("Milliseconds the banner takes to fade in, 300 when unset.")
                                                                      .add()
                                                                      .append(new KeyedCodec<>("HoldMillis", Codec.INTEGER), (banner, millis) -> banner.holdMillis = millis, banner -> banner.holdMillis)
                                                                      .addValidator(Validators.min(0))
                                                                      .documentation("Milliseconds the opaque banner stays, 3000 when unset.")
                                                                      .add()
                                                                      .append(new KeyedCodec<>("FadeOutMillis", Codec.INTEGER), (banner, millis) -> banner.fadeOutMillis = millis, banner -> banner.fadeOutMillis)
                                                                      .addValidator(Validators.min(0))
                                                                      .documentation("Milliseconds the banner takes to fade out, 600 when unset.")
                                                                      .add()
                                                                      .documentation("The banner a quest ends on, drawn instead of the native title.")
                                                                      .build();

    public QuestBannerLook {
        Objects.requireNonNull(in, "in");
        Objects.requireNonNull(out, "out");
        if (textLevels < 1) throw new IllegalArgumentException("A banner needs at least one text level");
        if (fadeInMillis < 0 || holdMillis < 0 || fadeOutMillis < 0) throw new IllegalArgumentException("A banner duration cannot be negative");
    }

    /**
     * The banner as a theme writes it, read by {@link #CODEC}.
     */
    public static final class Declaration {
        String in;
        String out;
        Integer textLevels;
        Integer fadeInMillis;
        Integer holdMillis;
        Integer fadeOutMillis;

        /**
         * @return the look, or {@code null} when {@link #problem()} names one.
         */
        @Nullable
        public QuestBannerLook toLook() {
            return problem() == null ? build() : null;
        }

        /**
         * @return why this banner cannot be drawn, or {@code null} when it can.
         */
        @Nullable
        public String problem() {
            List<String> missing = new ArrayList<>();
            if (in == null) missing.add("In");
            if (out == null) missing.add("Out");
            if (textLevels == null) missing.add("TextLevels");
            if (!missing.isEmpty()) return String.join(missing.size() > 2 ? ", " : " and ", missing) + (missing.size() == 1 ? " is required" : " are required");
            try {
                build();
                return null;
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }
        }

        @Nonnull
        private QuestBannerLook build() {
            return new QuestBannerLook(in, out, textLevels,
                                       Objects.requireNonNullElse(fadeInMillis, DEFAULT_FADE_IN_MILLIS),
                                       Objects.requireNonNullElse(holdMillis, DEFAULT_HOLD_MILLIS),
                                       Objects.requireNonNullElse(fadeOutMillis, DEFAULT_FADE_OUT_MILLIS));
        }
    }
}
