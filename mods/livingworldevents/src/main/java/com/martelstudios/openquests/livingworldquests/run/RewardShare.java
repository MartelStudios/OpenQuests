package com.martelstudios.openquests.livingworldquests.run;

import java.util.List;
import java.util.UUID;

/** Represents a payout that may arrive after its run has ended. */
public record RewardShare(String world, String eventId, String source, UUID player, List<RewardItem> items) {
    /** Keeps the payout immutable as it moves between listeners. */
    public RewardShare {
        items = List.copyOf(items);
    }
}
