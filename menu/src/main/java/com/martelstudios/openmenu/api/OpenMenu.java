package com.martelstudios.openmenu.api;

import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Server registry shared with plugins depending on MartelStudios:OpenMenu. */
public final class OpenMenu implements AutoCloseable {
    private static final AtomicReference<OpenMenu> INSTANCE = new AtomicReference<>();
    private static final Comparator<TabSpec> ORDER = Comparator.comparingInt(TabSpec::priority)
            .thenComparing(TabSpec::id);

    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
    private final BiPredicate<PlayerRef, String> granted;
    private boolean closed;

    /** Creates the server registry with live Hytale permission checks. */
    public OpenMenu() {
        this((player, node) -> PermissionsModule.get().hasPermission(player.getUuid(), node));
    }

    OpenMenu(@Nonnull BiPredicate<PlayerRef, String> granted) {
        this.granted = granted;
    }

    /** Publishes this registry during plugin setup. Only one registry can be active. */
    public synchronized void install() {
        ensureOpen();
        if (!INSTANCE.compareAndSet(null, this)) throw new IllegalStateException("OpenMenu already installed");
    }

    /** Returns the running registry, throwing if the plugin is unavailable. */
    @Nonnull
    public static OpenMenu get() {
        OpenMenu current = INSTANCE.get();
        if (current == null) throw new IllegalStateException("OpenMenu is not set up");
        return current;
    }

    /** Registers a tab gated only by its declared permission. */
    @Nonnull
    public Registration register(@Nonnull TabSpec spec, @Nonnull TabAction action) {
        return register(spec, player -> true, action);
    }

    /**
     * Registers a tab with an additional live availability check, evaluated on display and activation.
     * @throws IllegalArgumentException if the ID is already registered
     */
    @Nonnull
    public synchronized Registration register(@Nonnull TabSpec spec, @Nonnull Predicate<PlayerRef> available, @Nonnull TabAction action) {
        ensureOpen();
        Entry entry = new Entry(spec, Objects.requireNonNull(available), Objects.requireNonNull(action));
        if (entries.putIfAbsent(spec.id(), entry) != null) {
            throw new IllegalArgumentException("Duplicate tab ID: " + spec.id());
        }
        return () -> entries.remove(spec.id(), entry);
    }

    /** Returns an immutable snapshot in default order. Call on the player's world thread. */
    @Nonnull
    public List<TabSpec> visible(@Nonnull PlayerRef player) {
        return entries.values().stream().filter(entry -> allowed(player, entry))
                .map(entry -> entry.spec).sorted(ORDER).toList();
    }

    /** Dispatches on the player's world thread supplied by the caller. Returns false if unavailable. */
    public boolean activate(@Nonnull PlayerRef player, @Nullable String id) {
        Entry entry = id == null ? null : entries.get(id);
        if (entry == null || !allowed(player, entry) || entries.get(id) != entry) return false;
        entry.action.open(player);
        return true;
    }

    /** Unpublishes the registry and releases all contributions at plugin shutdown. */
    @Override
    public synchronized void close() {
        closed = true;
        INSTANCE.compareAndSet(this, null);
        entries.clear();
    }

    private boolean allowed(@Nonnull PlayerRef player, @Nonnull Entry entry) {
        String node = entry.spec.permission();
        return (node == null || granted.test(player, node)) && entry.available.test(player);
    }

    private void ensureOpen() {
        if (closed) throw new IllegalStateException("OpenMenu is closed");
    }

    // Identity keeps an old handle from removing an identical replacement.
    private static final class Entry {
        private final TabSpec spec;
        private final Predicate<PlayerRef> available;
        private final TabAction action;

        private Entry(@Nonnull TabSpec spec, @Nonnull Predicate<PlayerRef> available, @Nonnull TabAction action) {
            this.spec = spec;
            this.available = available;
            this.action = action;
        }
    }
}
