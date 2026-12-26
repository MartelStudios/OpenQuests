package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennotifications.api.Announcement;
import com.martelstudios.opennotifications.api.AnnouncementHandle;
import com.martelstudios.opennotifications.api.OpenNotifications;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * Has every outcome wait for its turn among the announcements of all mods. The only class that knows
 * OpenNotifications, so that it is never loaded on a server without it.
 */
public final class QueuedOutcomeStage implements OutcomeStage {

    private final Supplier<OpenNotifications> notifications;

    /**
     * Queues in the running OpenNotifications.
     */
    public QueuedOutcomeStage() {
        this(OpenNotifications::get);
    }

    QueuedOutcomeStage(@Nonnull Supplier<OpenNotifications> notifications) {
        this.notifications = notifications;
    }

    @Nonnull
    @Override
    public Submission submit(@Nonnull QuestOutcome outcome) {
        AnnouncementHandle handle = notifications.get().announce(outcome.player().getUuid(), new OutcomeAnnouncement(outcome));

        return new Submission() {
            @Override
            public void withdraw() {
                handle.cancel();
            }

            @Override
            public boolean isDone() {
                return handle.isDone();
            }
        };
    }

    private record OutcomeAnnouncement(@Nonnull QuestOutcome outcome) implements Announcement {

        /** A theme sets the length of its banner and knows nothing of the bounds of the queue. */
        @Override
        public long durationMillis() {
            return Math.clamp(outcome.announcer().durationMillis(), 1, MAX_DURATION_MILLIS);
        }

        @Override
        public void show(@Nonnull PlayerRef player) {
            outcome.play();
        }

        @Override
        public void hide(@Nonnull PlayerRef player) {
            outcome.hide();
        }
    }
}
