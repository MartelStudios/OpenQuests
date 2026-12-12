package com.martelstudios.openquests.extension.visibility;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestVisibility;
import com.martelstudios.openquests.core.time.Period;
import com.martelstudios.openquests.extension.constraints.time.OpenQuestsPeriodConstraint;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Clock;
import java.time.Instant;

/**
 * Lists a quest only inside a period, and only a run started in the current occurrence, so last
 * year's event stays out of sight when the next one opens. Without dates of its own, it follows
 * the quest's {@code Period} constraint.
 */
public final class PeriodVisibility extends QuestVisibility {

    public static final String TYPE = "Period";

    public static final BuilderCodec<PeriodVisibility> CODEC = BuilderCodec.builder(PeriodVisibility.class, PeriodVisibility::new)
                                                                           .append(new KeyedCodec<>("Period", Period.CODEC), (visibility, period) -> visibility.period = period, visibility -> visibility.period)
                                                                           .documentation("Days the quest is listed, in the server time zone; omitted, those of its Period constraint.")
                                                                           .add()
                                                                           .documentation("Lists the quest only inside a period, and only a run started in the current occurrence.")
                                                                           .build();

    @Nullable
    private Period period;

    // shortcut: reads the system clock, not the progression environment; inject it if a test needs world time
    private Clock clock = Clock.systemDefaultZone();

    private PeriodVisibility() {}

    PeriodVisibility(@Nullable Period period, @Nonnull Clock clock) {
        this.period = period;
        this.clock = clock;
    }

    @Override
    public boolean isReachedBy(@Nullable AbstractQuestProgression<?> quest) {
        Period.Occurrence occurrence = current();
        if (occurrence == null) return false;
        if (quest == null) return true;

        Instant startedAt = quest.getStartedAt();
        return startedAt == null || !startedAt.isBefore(occurrence.start());
    }

    @Override
    public boolean isReachedByOutcome(@Nullable QuestState outcome) {
        return current() != null;
    }

    @Override
    public boolean isReachedByNext() {
        return current() != null;
    }

    @Nonnull
    @Override
    public QuestVisibility forAsset(@Nonnull OpenQuestAsset asset) {
        if (period != null) return this;

        OpenQuestsPeriodConstraint constraint = constraintOf(asset);
        return constraint != null ? new PeriodVisibility(constraint.getPeriod(), clock) : this;
    }

    @Nullable
    @Override
    public String validate(@Nonnull OpenQuestAsset asset) {
        if (period != null || constraintOf(asset) != null) return null;
        return "a Period visibility needs a Period of its own or a Period constraint on the quest";
    }

    /**
     * An unresolved visibility, one with no dates, lists nothing: validation stops it at boot.
     */
    @Nullable
    private Period.Occurrence current() {
        return period != null ? period.occurrenceAt(clock.instant(), clock.getZone()) : null;
    }

    @Nullable
    private static OpenQuestsPeriodConstraint constraintOf(@Nonnull OpenQuestAsset asset) {
        for (QuestConstraint constraint : asset.getConstraints()) {
            if (constraint instanceof OpenQuestsPeriodConstraint periodConstraint) return periodConstraint;
        }
        return null;
    }
}
