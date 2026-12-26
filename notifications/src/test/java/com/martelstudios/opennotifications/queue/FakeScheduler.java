package com.martelstudios.opennotifications.queue;

import java.util.Comparator;
import java.util.PriorityQueue;

/** Runs tasks in time order on demand. */
public final class FakeScheduler implements Scheduler {

    private record Task(Runnable action, long at, int order) {}

    private final PriorityQueue<Task> tasks = new PriorityQueue<>(Comparator.comparingLong(Task::at).thenComparingInt(Task::order));
    private long now;
    private int order;

    @Override
    public long now() {
        return now;
    }

    @Override
    public void schedule(Runnable task, long delayMillis) {
        tasks.add(new Task(task, now + delayMillis, order++));
    }

    /** Moves the clock forward, running what comes due on the way. */
    public void advance(long millis) {
        long end = now + millis;
        while (!tasks.isEmpty() && tasks.peek().at() <= end) {
            Task task = tasks.poll();
            now = task.at();
            task.action().run();
        }
        now = end;
    }
}
