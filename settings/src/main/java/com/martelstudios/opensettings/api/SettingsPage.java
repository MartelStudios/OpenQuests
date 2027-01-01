package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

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
    @Nullable
    private SettingsPanel panel;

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
     * Draws controls of the mod's own under the page's components.
     */
    @Nonnull
    public SettingsPage panel(@Nonnull SettingsPanel panel) {
        this.panel = panel;
        return this;
    }

    /**
     * @return the mod's own controls, {@code null} when the page has none.
     */
    @Nullable
    public SettingsPanel panel() {
        return panel;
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
     * Adds a short label, then a sample value shown as is and set apart, such as a format or an example.
     */
    @Nonnull
    public SettingsPage example(@Nonnull String key, @Nonnull String sample) {
        return add(new Component.Example(key, sample));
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
     * Adds the name and key of an input action, the file name of a {@code Server/InputActions} asset.
     */
    @Nonnull
    public SettingsPage binding(@Nonnull String actionId) {
        return add(new Component.Binding(actionId));
    }

    /**
     * Lists an action once, however often a reloaded mod declares it.
     */
    void bindingOnce(@Nonnull Component.Binding binding) {
        boolean listed = components.stream().anyMatch(component -> component instanceof Component.Binding other && other.actionId().equals(binding.actionId()));
        if (!listed) add(binding);
    }

    /**
     * Adds a priority list of pairs the mod keeps itself, which the player edits at once.
     *
     * @param rows     read on every draw, first one first
     * @param add      takes a key and a choice, returns whether it stored them
     * @param remove   takes a key, returns whether it removed its pair
     * @param move     takes a key and -1 (up) or 1 (down), returns whether it moved its pair one place
     * @param fallback the choice closing the list, applying when no pair does; {@code null} for none
     */
    @Nonnull
    public SettingsPage entries(@Nonnull Supplier<List<Component.Entries.Row>> rows, @Nonnull Options<String> choices,
                                @Nonnull BiPredicate<String, String> add, @Nonnull Predicate<String> remove, @Nonnull BiPredicate<String, Integer> move,
                                @Nullable Setting<String> fallback) {
        return add(new Component.Entries(rows, choices, add, remove, move, fallback));
    }

    /**
     * Adds cards whose checks give settings a value at once. The page's Reset clears those settings.
     *
     * @param cards what to show a player, read on every draw
     */
    @Nonnull
    public SettingsPage cards(@Nonnull Function<UUID, List<Component.Cards.Card>> cards) {
        return add(new Component.Cards(cards));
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
