package com.martelstudios.openquests.core.assignments.source;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.assignments.Occasion;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * On a date, or from it on every period: {@code At} is the first, an ISO date and time with its
 * offset, {@code Every} an ISO duration. Each period is one occasion, handed to the holders online
 * as it begins and to those reached while it lasts, a player as they connect: nobody is handed a
 * period they were away for.
 */
public class OpenQuestsScheduleSource extends AssignmentSource {

    public static final String TYPE = "Schedule";

    private static final String PERIOD_PREFIX = "period:";

    public static final BuilderCodec<OpenQuestsScheduleSource> CODEC = BuilderCodec.builder(OpenQuestsScheduleSource.class, OpenQuestsScheduleSource::new, AssignmentSource.BASE_CODEC)
                                                                         .append(new KeyedCodec<>("At", Codec.STRING), OpenQuestsScheduleSource::setAt, source -> source.at)
                                                                         .addValidator(Validators.nonNull())
                                                                         .documentation("Start date and time in ISO 8601 format with an offset.")
                                                                         .add()
                                                                         .append(new KeyedCodec<>("Every", Codec.STRING), OpenQuestsScheduleSource::setEvery, source -> source.every)
                                                                         .documentation("ISO 8601 duration between occasions, omitted for a schedule without recurring periods.")
                                                                         .add()
                                                                         .documentation("Offers quests from a specified time and optionally repeats on a fixed schedule.")
                                                                         .build();

    private String at;

    @Nullable
    private String every;

    @Nullable
    private Instant start;

    @Nullable
    private Duration period;

    @Nullable
    private String error;

    public OpenQuestsScheduleSource() {}

    public OpenQuestsScheduleSource(@Nonnull String at, @Nullable String every) {
        setAt(this, at);
        setEvery(this, every);
    }

    /**
     * @return the start of the period that moment falls in, {@code null} before the first one.
     * Without {@code Every}, the one date, which lasts for good once reached.
     */
    @Nullable
    public Instant currentPeriod(@Nonnull Instant now) {
        if (start == null || now.isBefore(start)) return null;
        if (period == null) return start;

        long elapsed = Duration.between(start, now).toMillis() / period.toMillis();
        return start.plus(period.multipliedBy(elapsed));
    }

    /**
     * Asked as the schedule ticks and as a player connects, so a period reaches holders while it lasts.
     *
     * @return the period running then, concerning nobody yet; empty before the first one.
     */
    @Nonnull
    public Optional<Occasion> occasionAt(@Nonnull Instant now) {
        return Optional.ofNullable(currentPeriod(now)).map(current -> Occasion.of(PERIOD_PREFIX + current));
    }

    /** A period lasts until the next one begins. */
    @Override
    public boolean instant() {
        return false;
    }

    /** Refuses a malformed date or duration as the assignment loads. */
    @Nullable
    @Override
    public String findInconsistency() {
        if (error != null) return error;
        if (period != null && (period.isZero() || period.isNegative())) return "Every must be a positive duration";
        return null;
    }

    private static void setAt(@Nonnull OpenQuestsScheduleSource source, @Nullable String at) {
        source.at = at;
        if (at == null) return;

        try {
            source.start = OffsetDateTime.parse(at).toInstant();
        } catch (DateTimeParseException e) {
            source.error = "At is not an ISO date and time with its offset: " + at;
        }
    }

    private static void setEvery(@Nonnull OpenQuestsScheduleSource source, @Nullable String every) {
        source.every = every;
        if (every == null) return;

        try {
            source.period = Duration.parse(every);
        } catch (DateTimeParseException e) {
            source.error = "Every is not an ISO duration: " + every;
        }
    }
}
