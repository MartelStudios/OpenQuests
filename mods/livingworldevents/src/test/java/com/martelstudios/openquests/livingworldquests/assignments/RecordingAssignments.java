package com.martelstudios.openquests.livingworldquests.assignments;

import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.QuestAssignmentService;
import com.martelstudios.openquests.core.assignments.repeat.AssignmentHistory;
import com.martelstudios.openquests.core.assignments.repeat.AssignmentRepeat;
import com.martelstudios.openquests.core.assignments.repeat.OnceRepeat;
import com.martelstudios.openquests.core.assignments.trigger.AssignmentTrigger;
import com.martelstudios.openquests.core.models.AssignmentRecord;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** One assignment holding a single trigger, handing out once per occasion key as the core would. */
final class RecordingAssignments extends QuestAssignmentService {

    final List<Occasion> offers = new ArrayList<>();
    private final AssignmentTrigger trigger;
    private AssignmentRecord record;

    RecordingAssignments(AssignmentTrigger trigger) {
        super(null, null, null, null, null, null, Clock.systemUTC(), null);
        this.trigger = trigger;
    }

    /** Uses the core's repeat decision without a loaded assignment asset store. */
    @Override
    public <T extends AssignmentTrigger> void occur(Class<T> type, Function<T, Optional<Occasion>> occasionOf) {
        if (!type.isInstance(trigger)) return;

        var occasion = occasionOf.apply(type.cast(trigger));
        occasion.ifPresent(this::offer);
    }

    private void offer(Occasion occasion) {
        var history = new AssignmentHistory(record, occasion.keyFor(false), occasion.isTracked(),
            () -> new AssignmentHistory.Line(false, List.of()));
        if (new OnceRepeat().decide(history) == AssignmentRepeat.Decision.HAND_OUT) {
            offers.add(occasion);
            record = AssignmentRecord.next(record, occasion.keyFor(false), Instant.EPOCH);
        }
    }
}
