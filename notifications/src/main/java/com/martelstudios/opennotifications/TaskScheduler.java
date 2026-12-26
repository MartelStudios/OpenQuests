package com.martelstudios.opennotifications;

import com.hypixel.hytale.server.core.task.TaskRegistry;
import com.martelstudios.opennotifications.queue.Scheduler;

import javax.annotation.Nonnull;
import java.util.concurrent.TimeUnit;

/**
 * Runs on the tasks of the plugin, which end with it.
 */
final class TaskScheduler implements Scheduler {

    private final TaskRegistry tasks;

    TaskScheduler(@Nonnull TaskRegistry tasks) {
        this.tasks = tasks;
    }

    @Override
    public long now() {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
    }

    @Override
    public void schedule(@Nonnull Runnable task, long delayMillis) {
        tasks.schedule(task, delayMillis, TimeUnit.MILLISECONDS);
    }
}
