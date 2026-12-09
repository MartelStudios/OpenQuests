package com.martelstudios.openquests.livingworldquests.assignments;

import com.martelstudios.openquests.core.assignments.Arrival;
import com.martelstudios.openquests.core.assignments.ArrivalHandler;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.QuestAssignmentService;
import com.martelstudios.openquests.core.assignments.policy.AssignmentHistory;
import com.martelstudios.openquests.core.assignments.policy.OpenQuestsAssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.Decision;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.models.AssignmentRecord;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** One assignment holding a single source, handing out once per occasion key as the core would. */
final class RecordingAssignments extends QuestAssignmentService {

    final List<Occasion> attempts = new ArrayList<>();
    final List<Occasion> offers = new ArrayList<>();
    private final AssignmentSource source;
    private AssignmentRecord record;

    RecordingAssignments(AssignmentSource source) {
        super(null, null, null, null, null, null, Clock.systemUTC(), null);
        this.source = source;
    }

    /** Uses the core's policy decision without a loaded assignment asset store. */
    @Override
    public <T extends AssignmentSource> void occur(Class<T> type, Function<T, Optional<Occasion>> occasionOf) {
        if (!type.isInstance(source)) return;

        var occasion = occasionOf.apply(type.cast(source));
        occasion.ifPresent(this::offer);
    }

    /** Replays an arrival through the handlers registered with onArrival, which the core keeps package-private. */
    @SuppressWarnings("unchecked")
    void arrive(Arrival arrival) throws ReflectiveOperationException {
        var field = QuestAssignmentService.class.getDeclaredField("arrivalHandlers");
        field.setAccessible(true);
        var handlers = (Map<Class<?>, List<ArrivalHandler<?>>>) field.get(this);
        handlers.forEach((type, registered) -> {
            if (!type.isInstance(source)) return;
            for (var handler : registered) ((ArrivalHandler<AssignmentSource>) handler).arrive(source, arrival, this::offer);
        });
    }

    private void offer(Occasion occasion) {
        attempts.add(occasion);
        // The identity is the key of a holder that does not move, read without a running world.
        var key = occasion.getIdentity();
        var history = new AssignmentHistory(record, key, !source.instant(), () -> new AssignmentHistory.Line(false, List.of()));
        if (new OpenQuestsAssignmentPolicy().decide(history) == Decision.HAND_OUT) {
            offers.add(occasion);
            record = AssignmentRecord.next(record, key, Instant.EPOCH);
        }
    }
}
