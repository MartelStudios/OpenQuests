package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * One page of a settings group: its components, in declaration order, and who may open it.
 * Every builder method returns the page, so a page is declared in one chain.
 */
public final class SettingsPage {

    private final String namespace;
    private final String key;
    private final String nameKey;
    private final int order;
    private final Set<String> permissionGroups;
    private final List<Component> components = new CopyOnWriteArrayList<>();

    SettingsPage(@Nonnull String namespace, @Nonnull String key, @Nonnull String nameKey, int order, @Nonnull String... permissionGroups) {
        if (permissionGroups.length == 0) throw new IllegalArgumentException("Page " + namespace + "/" + key + " names no permission group");

        this.namespace = namespace;
        this.key = key;
        this.nameKey = nameKey;
        this.order = order;
        this.permissionGroups = Set.of(permissionGroups);
        // A node of its own rather than group membership, so operators and custom grants see it too
        PermissionsModule.registerPermission(permission(), permissionGroups);
    }

    /**
     * Adds a section heading.
     */
    @Nonnull
    public SettingsPage title(@Nonnull String key) {
        return add(new Component.Title(key));
    }

    /**
     * Adds a line of explanation.
     */
    @Nonnull
    public SettingsPage help(@Nonnull String key) {
        return add(new Component.Help(key));
    }

    /**
     * Adds an on or off switch.
     */
    @Nonnull
    public SettingsPage toggle(@Nonnull Setting<Boolean> setting) {
        return add(new Component.Toggle(setting));
    }

    /**
     * Adds a choice among {@code options}.
     */
    @Nonnull
    public <T> SettingsPage dropdown(@Nonnull Setting<T> setting, @Nonnull Options<T> options) {
        return add(new Component.Dropdown<>(setting, options));
    }

    /**
     * Adds a whole number between {@code min} and {@code max}.
     */
    @Nonnull
    public SettingsPage slider(@Nonnull Setting<Integer> setting, int min, int max, int step) {
        return add(new Component.Slider(setting, min, max, step));
    }

    /**
     * Adds a free text field.
     */
    @Nonnull
    public SettingsPage text(@Nonnull Setting<String> setting) {
        return add(new Component.Text(setting));
    }

    /**
     * Adds a button running {@code action} at once, outside the page's draft.
     */
    @Nonnull
    public SettingsPage button(@Nonnull String labelKey, @Nonnull Consumer<PlayerRef> action) {
        return add(new Component.Button(labelKey, action));
    }

    /**
     * @return whether the page edits the server layer: a page players at large cannot open is an
     * admin page, and a player setting there sets what every player without a choice sees.
     */
    public boolean editsServerDefault() {
        return !permissionGroups.contains(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    /**
     * @return the permission node a player needs to see the page, granted to its groups.
     */
    @Nonnull
    public String permission() {
        return "opensettings.page." + namespace + "." + key;
    }

    /**
     * @return the components, in declaration order.
     */
    @Nonnull
    public List<Component> components() {
        return List.copyOf(components);
    }

    /**
     * @return the owning mod.
     */
    @Nonnull
    public String namespace() {
        return namespace;
    }

    /**
     * @return the page's name inside its group.
     */
    @Nonnull
    public String key() {
        return key;
    }

    /**
     * @return the translation key of the page's label.
     */
    @Nonnull
    public String nameKey() {
        return nameKey;
    }

    /**
     * @return the sort priority inside the group, ties sorted by key.
     */
    public int order() {
        return order;
    }

    @Nonnull
    private SettingsPage add(@Nonnull Component component) {
        components.add(component);
        return this;
    }
}
