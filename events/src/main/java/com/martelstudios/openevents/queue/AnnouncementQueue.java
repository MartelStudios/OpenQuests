package com.martelstudios.openevents.queue;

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

    private enum State { WAITING, SHOWING, DONE }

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
        show(next);
        return () -> next.turn.start(() -> finish(next));
    }

    private void resume() {
        Runnable effect;
        synchronized (this) {
            effect = advance();
        }
        effect.run();
    }

    private void show(@Nonnull Entry entry) {
        current = entry;
        entry.state = State.SHOWING;
        endIn(entry, entry.durationMillis);
    }

    private void endIn(@Nonnull Entry entry, long delayMillis) {
        entry.endsAt = scheduler.now() + delayMillis;
        scheduler.schedule(() -> finish(entry), delayMillis);
    }

    private void finish(@Nonnull Entry entry) {
        Runnable effect;
        synchronized (this) {
            if (current != entry) return;
            entry.state = State.DONE;
            current = null;
            effect = advance();
        }
        effect.run();
    }

    private void dropExpired() {
        while (!waiting.isEmpty() && scheduler.now() - waiting.peek().submittedAt > MAX_WAIT_MILLIS) {
            waiting.poll().state = State.DONE;
        }
    }

    private final class Entry implements Ticket {
        /** {@code null} for something shown outside the queue. */
        private final Turn turn;
        private final long durationMillis;
        private final long submittedAt;
        private final long readyAt;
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
            synchronized (AnnouncementQueue.this) {
                if (state == State.WAITING) {
                    waiting.remove(this);
                    state = State.DONE;
                }
                if (state == State.DONE) return;
            }
            if (turn != null) turn.stop();
            finish(this);
        }

        @Override
        public void endAfter(long delayMillis) {
            synchronized (AnnouncementQueue.this) {
                if (state == State.SHOWING && scheduler.now() + delayMillis < endsAt) endIn(this, delayMillis);
            }
        }

        @Override
        public boolean isWaiting() {
            synchronized (AnnouncementQueue.this) {
                return state == State.WAITING;
            }
        }

        @Override
        public boolean isDone() {
            synchronized (AnnouncementQueue.this) {
                return state == State.DONE;
            }
        }
    }
}
