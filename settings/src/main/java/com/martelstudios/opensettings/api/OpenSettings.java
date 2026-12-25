package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Where mods read and write their settings. A player value falls back to the server default, then
 * to the declared default; every change fires a {@link SettingsChangedEvent} keyed on the namespace.
 */
public final class OpenSettings {

    /** The group holding the keys of every mod. */
    private static final String CONTROLS = "opensettings-controls";
    private static final String CONTROLS_PAGE = "keys";

    private static OpenSettings instance;

    private final SettingValues values;
    private final SettingsRegistry registry;
    private final Consumer<SettingsChangedEvent> dispatcher;
    private final Consumer<PlayerRef> opener;
    private final PageBars bars = new PageBars();

    /**
     * Settings without a screen: {@link #open} is refused.
     */
    public OpenSettings(@Nonnull SettingValues values, @Nonnull SettingsRegistry registry, @Nonnull Consumer<SettingsChangedEvent> dispatcher) {
        this(values, registry, dispatcher, player -> {
            throw new IllegalStateException("OpenSettings has no screen");
        });
    }

    /**
     * Built by the plugin at setup; mods use {@link #get()}.
     *
     * @param opener shows the settings screen to a player
     */
    public OpenSettings(@Nonnull SettingValues values, @Nonnull SettingsRegistry registry, @Nonnull Consumer<SettingsChangedEvent> dispatcher, @Nonnull Consumer<PlayerRef> opener) {
        this.values = values;
        this.registry = registry;
        this.dispatcher = dispatcher;
        this.opener = opener;
    }

    /**
     * @return the running service.
     * @throws IllegalStateException before OpenSettings set up, which a mod depending on it never sees.
     */
    @Nonnull
    public static OpenSettings get() {
        if (instance == null) throw new IllegalStateException("OpenSettings is not set up");
        return instance;
    }

    /**
     * Makes {@code settings} the one {@link #get()} returns. Called by the plugin.
     */
    public static void install(@Nullable OpenSettings settings) {
        if (instance != null && instance != settings) instance.bars.clear();
        instance = settings;
    }

    /**
     * Opens the settings screen where {@code player} left it. Called on their world thread, once the
     * caller has checked they may use the settings command.
     */
    public void open(@Nonnull PlayerRef player) {
        opener.accept(player);
    }

    /**
     * Installs the sole optional page bar provider until the returned registration closes.
     */
    @Nonnull
    public AutoCloseable registerPageBar(@Nonnull PageBarProvider provider) {
        return bars.register(Objects.requireNonNull(provider));
    }

    /**
     * Opens a session for one host page, if navigation is available for this player.
     */
    @Nonnull
    public Optional<PageBar> createPageBar(@Nonnull PlayerRef player, @Nonnull String activeId, @Nonnull String themeId) {
        return bars.create(player, activeId, themeId);
    }

    /**
     * @return what {@code player} sees: their choice, else the server default, else the declared default.
     */
    @Nonnull
    public <T> T read(@Nonnull PlayerRef player, @Nonnull Setting<T> setting) {
        return values.read(setting, player.getUuid());
    }

    /**
     * Same as {@link #read(PlayerRef, Setting)} for a player who may be offline.
     */
    @Nonnull
    public <T> T read(@Nonnull UUID player, @Nonnull Setting<T> setting) {
        return values.read(setting, player);
    }

    /**
     * @return the server value of {@code setting}, which is also the default its players fall back to.
     */
    @Nonnull
    public <T> T readServer(@Nonnull Setting<T> setting) {
        return values.readServer(setting);
    }

    /**
     * Stores a value at once and fires the change.
     *
     * @param player whose value, {@code null} for the server layer.
     * @throws IllegalArgumentException for a refused value or a player value of a server setting.
     */
    public <T> void write(@Nullable UUID player, @Nonnull Setting<T> setting, @Nonnull T value) {
        values.write(setting, player, value);
        dispatcher.accept(new SettingsChangedEvent(setting.namespace(), Set.of(setting), player));
    }

    /**
     * Removes a value at once, handing the setting back to the layer below, and fires the change.
     *
     * @param player whose value, {@code null} for the server layer.
     */
    public void clear(@Nullable UUID player, @Nonnull Setting<?> setting) {
        values.clear(setting, player);
        dispatcher.accept(new SettingsChangedEvent(setting.namespace(), Set.of(setting), player));
    }

    /**
     * @param player whose layer, {@code null} for the server layer.
     * @return whether that layer holds a value of its own, as a migration asks before copying one.
     */
    public boolean isSet(@Nullable UUID player, @Nonnull Setting<?> setting) {
        return values.isSet(setting, player);
    }

    /**
     * @param player whose values the draft edits, {@code null} for the server layer.
     * @return an empty draft, saved by {@link SettingsDraft#commit()}.
     */
    @Nonnull
    public SettingsDraft draft(@Nullable UUID player) {
        return new SettingsDraft(values, dispatcher, player);
    }

    /**
     * Declares a mod's group in the settings screen, replacing an earlier declaration and its pages.
     *
     * @param icon a path under {@code Common/}, or {@code null}
     */
    @Nonnull
    public SettingsGroup group(@Nonnull String namespace, @Nonnull String nameKey, int order, @Nullable String icon) {
        return registry.group(namespace, nameKey, order, icon);
    }

    /**
     * Lists an input action on the Controls page every mod shares, declaring the page with the first one.
     *
     * @param actionId the file name of a {@code Server/InputActions} asset
     */
    public synchronized void control(@Nonnull String actionId) {
        SettingsPage page = registry.find(CONTROLS, CONTROLS_PAGE);
        if (page == null) {
            page = registry.group(CONTROLS, "opensettings.settings.controls", 90, null)
                           .page(CONTROLS_PAGE, "opensettings.settings.controls.keys", 0, HytalePermissionsProvider.GROUP_ADVENTURER)
                           .help("opensettings.settings.controls.help");
        }
        // A reloaded mod lists its actions again
        if (!page.components().contains(new Component.Binding(actionId))) page.binding(actionId);
    }

    /**
     * @return the groups with at least one page {@code player} may open, sorted.
     */
    @Nonnull
    public List<SettingsGroup> visibleGroups(@Nonnull PlayerRef player) {
        UUID id = player.getUuid();
        return registry.visibleGroups(node -> PermissionsModule.get().hasPermission(id, node));
    }
}
