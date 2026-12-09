package com.martelstudios.opensettings.api;

import com.martelstudios.opensettings.SettingValues;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Changes gathered before they are saved, as a settings page holds them until its Save button.
 * Saved all or nothing: one refused value keeps every other one unsaved.
 */
public final class SettingsDraft {

    private final SettingValues values;
    private final Consumer<SettingsChangedEvent> dispatcher;
    private final UUID player;
    // An empty Optional stands for a reset, which clears the layer instead of writing it
    private final Map<Setting<?>, Optional<Object>> changes = new LinkedHashMap<>();

    SettingsDraft(@Nonnull SettingValues values, @Nonnull Consumer<SettingsChangedEvent> dispatcher, @Nullable UUID player) {
        this.values = values;
        this.dispatcher = dispatcher;
        this.player = player;
    }

    /**
     * Sets a value to save, replacing an earlier change to the same setting. A value equal to the
     * one already shown drops the change, so the draft only holds what Save would alter.
     */
    @Nonnull
    public <T> SettingsDraft set(@Nonnull Setting<T> setting, @Nonnull T value) {
        T shown = player == null ? values.readServer(setting) : values.read(setting, player);
        if (value.equals(shown)) changes.remove(setting);
        else changes.put(setting, Optional.of(value));
        return this;
    }

    /**
     * Marks a setting to clear on save, handing it back to the layer below.
     */
    @Nonnull
    public SettingsDraft reset(@Nonnull Setting<?> setting) {
        changes.put(setting, Optional.empty());
        return this;
    }

    /**
     * @return the value this draft would save for {@code setting}, empty when it changes nothing
     * there or resets it.
     */
    @Nonnull
    @SuppressWarnings("unchecked")
    public <T> Optional<T> pending(@Nonnull Setting<T> setting) {
        return (Optional<T>) changes.getOrDefault(setting, Optional.empty());
    }

    /**
     * @return whether nothing would be saved.
     */
    public boolean isEmpty() {
        return changes.isEmpty();
    }

    /**
     * Saves every change, then fires one {@link SettingsChangedEvent} per namespace touched.
     *
     * @throws IllegalArgumentException when a value is refused, in which case nothing is saved.
     */
    public void commit() {
        changes.forEach((setting, change) -> change.ifPresent(value -> check(setting, value)));

        Map<String, Set<Setting<?>>> touched = new LinkedHashMap<>();
        changes.forEach((setting, change) -> {
            if (change.isPresent()) write(setting, change.get());
            else values.clear(setting, player);
            touched.computeIfAbsent(setting.namespace(), namespace -> new LinkedHashSet<>()).add(setting);
        });
        changes.clear();

        touched.forEach((namespace, settings) -> dispatcher.accept(new SettingsChangedEvent(namespace, settings, player)));
    }

    /**
     * Drops every change.
     */
    public void discard() {
        changes.clear();
    }

    @SuppressWarnings("unchecked")
    private <T> void check(@Nonnull Setting<T> setting, @Nonnull Object value) {
        values.check(setting, (T) value);
        if (player != null && setting.scope() == SettingScope.SERVER) throw new IllegalArgumentException(setting + " has no player values");
    }

    @SuppressWarnings("unchecked")
    private <T> void write(@Nonnull Setting<T> setting, @Nonnull Object value) {
        values.write(setting, player, (T) value);
    }
}
