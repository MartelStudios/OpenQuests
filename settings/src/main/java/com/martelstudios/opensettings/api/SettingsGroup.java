package com.martelstudios.opensettings.api;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * The settings of one mod, shown as one entry of the screen's side list with its pages under it.
 */
public final class SettingsGroup {

    private static final Comparator<SettingsPage> PAGE_ORDER = Comparator.comparingInt(SettingsPage::order).thenComparing(SettingsPage::key);

    private final String namespace;
    private final String nameKey;
    private final int order;
    private final String icon;
    private final Map<String, SettingsPage> pages = new ConcurrentHashMap<>();

    /**
     * Built by {@link OpenSettings#group}; mods never build one themselves.
     */
    public SettingsGroup(@Nonnull String namespace, @Nonnull String nameKey, int order, @Nullable String icon) {
        this.namespace = namespace;
        this.nameKey = nameKey;
        this.order = order;
        this.icon = icon;
    }

    /**
     * Declares a page, replacing one declared under the same key.
     *
     * @param permissionGroups the Hytale permission groups allowed to open it, such as
     *                         {@code HytalePermissionsProvider.GROUP_ADVENTURER} for every player
     */
    @Nonnull
    public SettingsPage page(@Nonnull String key, @Nonnull String nameKey, int order, @Nonnull String... permissionGroups) {
        SettingsPage page = new SettingsPage(namespace, key, nameKey, order, permissionGroups);
        pages.put(key, page);
        return page;
    }

    /**
     * @param hasPermission whether the player holds a permission node
     * @return the pages the player may open, sorted.
     */
    @Nonnull
    public List<SettingsPage> pagesFor(@Nonnull Predicate<String> hasPermission) {
        return pages.values().stream().filter(page -> hasPermission.test(page.permission())).sorted(PAGE_ORDER).toList();
    }

    /**
     * @return the page declared under {@code key}, {@code null} for none.
     */
    @Nullable
    public SettingsPage page(@Nonnull String key) {
        return pages.get(key);
    }

    /**
     * @return the owning mod.
     */
    @Nonnull
    public String namespace() {
        return namespace;
    }

    /**
     * @return the translation key of the group's label.
     */
    @Nonnull
    public String nameKey() {
        return nameKey;
    }

    /**
     * @return the sort priority in the side list, ties sorted by namespace.
     */
    public int order() {
        return order;
    }

    /**
     * @return the icon drawn before the name, as a path under {@code Common/}, or {@code null}.
     */
    @Nullable
    public String icon() {
        return icon;
    }
}
