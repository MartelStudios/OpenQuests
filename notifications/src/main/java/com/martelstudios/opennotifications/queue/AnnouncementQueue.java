package com.martelstudios.opennotifications.queue;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * One player's announcements, given the screen one at a time in the order they came.
 */
public final class AnnouncementQueue {

    /** An announcement that waited longer is about something the player has moved on from. */
    static final long MAX_WAIT_MILLIS = 15_000;

    /** Time before a turn whose player could not be reached is started or stopped again. */
    static final long RETRY_MILLIS = 250;

    /** Time a turn has to claim the screen, a closing world dropping the tasks it was handed. */
    static final long CLAIM_MILLIS = 2_000;

    private enum State {
        WAITING,
        /** Given the screen, not drawn yet. */
        STARTING,
        SHOWING,
        /** Cancelled, still drawn. */
        STOPPING,
        /** Being wiped: the end of its turn must not hand the screen over halfway. */
        WIPING,
        DONE
    }

    private static final Runnable NOTHING = () -> {};

    private final Scheduler scheduler;
    private final Deque<Entry> waiting = new ArrayDeque<>();
    private Entry current;

    /**
     * @param scheduler ends the turns and starts the delayed ones
     */
    public AnnouncementQueue(@Nonnull Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    /**
     * Queues a turn. Its place is taken now, even when it may not start yet.
     *
     * @param delayMillis time before the turn may start, during which it can be cancelled unseen
     */
    @Nonnull
    public Ticket submit(@Nonnull Turn turn, long delayMillis) {
        Entry entry = new Entry(turn, turn.durationMillis(), scheduler.now(), delayMillis);
        Runnable effect;
        synchronized (this) {
            waiting.add(entry);
            effect = advance();
        }
        effect.run();
        return entry;
    }

    /**
     * Records that something outside the queue takes the screen now.
     *
     * @return its ticket, or {@code null} when the screen is taken or promised to a waiting turn.
     */
    @Nullable
    public synchronized Ticket occupy(long durationMillis) {
        dropExpired();
        if (current != null || !waiting.isEmpty()) return null;

        Entry entry = new Entry(null, durationMillis, scheduler.now(), 0);
        current = entry;
        show(entry);
        return entry;
    }

    /**
     * Forgets everything without touching the screen, for a player who left.
     */
    public synchronized void clear() {
        waiting.forEach(entry -> entry.state = State.DONE);
        waiting.clear();
        if (current != null) current.state = State.DONE;
        current = null;
    }

    /**
     * Gives a free screen to the first turn that may start.
     *
     * @return what to run once the lock is released, since a turn calls code of other mods.
     */
    @Nonnull
    private Runnable advance() {
        if (current != null) return NOTHING;
        dropExpired();
        Entry next = waiting.peek();
        if (next == null) return NOTHING;

        long early = next.readyAt - scheduler.now();
        if (early > 0) {
            scheduler.schedule(this::resume, early);
            return NOTHING;
        }
        waiting.poll();
        current = next;
        next.state = State.STARTING;
        return () -> {
            next.turn.start(next);
            if (next.is(State.STARTING)) scheduler.schedule(next::postpone, CLAIM_MILLIS);
        };
    }

    private void resume() {
        Runnable effect;
        synchronized (this) {
            effect = advance();
        }
        effect.run();
    }

    private void show(@Nonnull Entry entry) {
        entry.state = State.SHOWING;
        endIn(entry, entry.durationMillis);
    }

    private void endIn(@Nonnull Entry entry, long delayMillis) {
        entry.endsAt = scheduler.now() + delayMillis;
        scheduler.schedule(entry::expire, delayMillis);
    }

    private void dropExpired() {
        while (!waiting.isEmpty() && waiting.peek().isExpired()) waiting.poll().state = State.DONE;
    }

    private final class Entry implements Ticket, Slot {
        /** {@code null} for something shown outside the queue. */
        private final Turn turn;
        private final long durationMillis;
        private final long submittedAt;
        private long readyAt;
        private State state = State.WAITING;
        private long endsAt;

        private Entry(@Nullable Turn turn, long durationMillis, long now, long delayMillis) {
            this.turn = turn;
            this.durationMillis = durationMillis;
            this.submittedAt = now;
            this.readyAt = now + delayMillis;
        }

        @Override
        public void cancel() {
            if (cancelIfWaiting()) return;
            synchronized (AnnouncementQueue.this) {
                if (state != State.SHOWING) return;
                state = State.STOPPING;
            }
            if (turn == null) release();
            else turn.stop(this);
        }

        @Override
        public boolean cancelIfWaiting() {
            Runnable effect;
            synchronized (AnnouncementQueue.this) {
                if (state != State.WAITING && state != State.STARTING) return false;

                state = State.DONE;
                waiting.remove(this);
                if (current == this) current = null;
                effect = advance();
            }
            effect.run();
            return true;
        }

        @Override
        public void endAfter(long delayMillis) {
            synchronized (AnnouncementQueue.this) {
                if (state == State.SHOWING && scheduler.now() + delayMillis < endsAt) endIn(this, delayMillis);
            }
        }

        /** One cancelled counts as over while it is being wiped: nothing more can be done about it. */
        @Override
        public boolean isDone() {
            synchronized (AnnouncementQueue.this) {
                return switch (state) {
                    case WAITING -> isExpired();
                    case STARTING, SHOWING -> false;
                    case STOPPING, WIPING, DONE -> true;
                };
            }
        }

        @Override
        public boolean claim() {
            synchronized (AnnouncementQueue.this) {
                if (state != State.STARTING) return false;
                show(this);
                return true;
            }
        }

        @Override
        public boolean claimToWipe() {
            synchronized (AnnouncementQueue.this) {
                if (state != State.STOPPING) return false;
                state = State.WIPING;
                return true;
            }
        }

        @Override
        public void postponeWipe() {
            scheduler.schedule(() -> {
                if (is(State.STOPPING)) turn.stop(this);
            }, RETRY_MILLIS);
        }

        @Override
        public void release() {
            Runnable effect;
            synchronized (AnnouncementQueue.this) {
                if (current != this) return;
                state = State.DONE;
                current = null;
                effect = advance();
            }
            effect.run();
        }

        @Override
        public void postpone() {
            Runnable effect;
            synchronized (AnnouncementQueue.this) {
                if (state != State.STARTING) return;
                state = State.WAITING;
                readyAt = scheduler.now() + RETRY_MILLIS;
                current = null;
                waiting.addFirst(this);
                effect = advance();
            }
            effect.run();
        }

        private void expire() {
            synchronized (AnnouncementQueue.this) {
                if (state == State.WIPING) return;
            }
            release();
        }

        private boolean is(@Nonnull State expected) {
            synchronized (AnnouncementQueue.this) {
                return state == expected;
            }
        }

        private boolean isExpired() {
            return scheduler.now() - submittedAt > MAX_WAIT_MILLIS;
        }
    }
}
