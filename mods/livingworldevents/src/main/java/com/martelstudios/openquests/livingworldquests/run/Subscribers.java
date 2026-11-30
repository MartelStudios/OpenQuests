package com.martelstudios.openquests.livingworldquests.run;

import com.hypixel.hytale.logger.HytaleLogger;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Listeners of one kind, each behind its own failure boundary: one that throws is logged once and
 * never keeps the others from hearing the moment.
 *
 * @param <T> the listener interface
 */
final class Subscribers<T> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final List<Subscription<T>> subscriptions = new CopyOnWriteArrayList<>();

    void add(T listener) {
        subscriptions.add(new Subscription<>(listener));
    }

    void each(Consumer<T> deliver) {
        for (var subscription : subscriptions) {
            try {
                deliver.accept(subscription.listener());
            } catch (RuntimeException failure) {
                if (subscription.warned().compareAndSet(false, true)) {
                    LOGGER.atWarning().withCause(failure).log("Living World Events listener %s failed",
                        subscription.listener().getClass().getName());
                }
            }
        }
    }

    private record Subscription<T>(T listener, AtomicBoolean warned) {
        private Subscription(T listener) {
            this(listener, new AtomicBoolean());
        }
    }
}
