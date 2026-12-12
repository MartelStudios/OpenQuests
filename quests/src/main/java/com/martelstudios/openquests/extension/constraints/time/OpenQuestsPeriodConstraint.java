package com.martelstudios.openquests.extension.constraints.time;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.constraints.AssignmentRequest;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.time.Period;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Keeps quests from the asset to a period, such as a winter event every December: handed out and
 * played only inside it, and ended with the occurrence they started in.
 */
public class OpenQuestsPeriodConstraint extends ExpiringConstraint {

    public static final BuilderCodec<OpenQuestsPeriodConstraint> CODEC = BuilderCodec.builder(OpenQuestsPeriodConstraint.class, OpenQuestsPeriodConstraint::new, ExpiringConstraint.BASE_CODEC)
                                                                           .append(new KeyedCodec<>("Period", Period.CODEC, true), (constraint, period) -> constraint.period = period, constraint -> constraint.period)
                                                                           .addValidator(Validators.nonNull())
                                                                           .documentation("Days the quest can be handed out and played, in the server time zone.")
                                                                           .add()
                                                                           .documentation("Allows the quest only inside a period, ending a running quest when its occurrence closes.")
                                                                           .build();

    protected Period period;

    private Clock clock = Clock.systemDefaultZone();

    protected OpenQuestsPeriodConstraint() {}

    @Override
    public boolean allowsAssignment(@Nonnull AssignmentRequest request) {
        return period.contains(request.getNow(), clock.getZone());
    }

    @Override
    public boolean allowsProgress(@Nonnull AbstractQuestProgression<?> quest, @Nonnull UUID actorId) {
        return period.contains(clock.instant(), clock.getZone());
    }

    /**
     * The end of the occurrence the quest started in, already past for one started last year.
     */
    @Nullable
    @Override
    public Instant getDeadline(@Nonnull AbstractQuestProgression<?> quest) {
        Instant startedAt = quest.getStartedAt();
        if (startedAt == null) return null;

        Period.Occurrence occurrence = period.occurrenceAt(startedAt, clock.getZone());
        return occurrence != null ? occurrence.end() : startedAt;
    }

    /**
     * @return the days quests from the asset are kept to.
     */
    @Nonnull
    public Period getPeriod() {
        return period;
    }

    /**
     * @return the time and zone the period is read in.
     */
    @Nonnull
    Clock getClock() {
        return clock;
    }

    OpenQuestsPeriodConstraint withClock(@Nonnull Clock clock) {
        this.clock = clock;
        return this;
    }
}
