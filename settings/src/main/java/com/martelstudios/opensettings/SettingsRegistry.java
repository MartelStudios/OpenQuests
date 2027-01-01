package com.martelstudios.opensettings;

import com.martelstudios.opensettings.api.SettingsGroup;
import com.martelstudios.opensettings.api.SettingsPage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Every group mods declared, by namespace.
 */
public final class SettingsRegistry {

    private static final Comparator<SettingsGroup> GROUP_ORDER = Comparator.comparingInt(SettingsGroup::order).thenComparing(SettingsGroup::namespace);

    private final Map<String, SettingsGroup> groups = new ConcurrentHashMap<>();

    /**
     * Declares a mod's group, replacing an earlier declaration and its pages, as a reloaded plugin
     * declares everything again.
     */
    @Nonnull
    public SettingsGroup group(@Nonnull String namespace, @Nonnull String nameKey, int order, @Nullable String icon) {
        SettingsGroup group = new SettingsGroup(namespace, nameKey, order, icon);
        groups.put(namespace, group);
        return group;
    }

    /**
     * @return the group already declared under {@code namespace}, {@code null} for none.
     */
    @Nullable
    public SettingsGroup group(@Nonnull String namespace) {
        return groups.get(namespace);
    }

    /**
     * @param hasPermission whether the player holds a permission node
     * @return the groups with at least one page the player may open, sorted.
     */
    @Nonnull
    public List<SettingsGroup> visibleGroups(@Nonnull Predicate<String> hasPermission) {
        return groups.values().stream().filter(group -> !group.pagesFor(hasPermission).isEmpty()).sorted(GROUP_ORDER).toList();
    }

    /**
     * @return the page, {@code null} when its group or the page itself is not declared.
     */
    @Nullable
    public SettingsPage find(@Nonnull String namespace, @Nonnull String key) {
        SettingsGroup group = groups.get(namespace);
        return group == null ? null : group.page(key);
    }
}
