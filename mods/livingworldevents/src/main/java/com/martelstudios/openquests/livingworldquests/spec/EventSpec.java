package com.martelstudios.openquests.livingworldquests.spec;

import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;

import javax.annotation.Nullable;

/** Shares event ID matching between run snapshots and delayed rewards. */
public record EventSpec(@Nullable String eventId) {

    /** Applies the event filter to objectives that retain their run. */
    public boolean test(RunSnapshot run) {
        return matchesId(run.eventId());
    }

    /** Applies the same filter when a payout has only the event ID. */
    public boolean matchesId(String actualEventId) {
        return AnyValue.matches(eventId, actualEventId);
    }
}
