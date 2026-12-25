package com.martelstudios.openmenu.screen;

import com.martelstudios.openmenu.api.TabSpec;
import com.martelstudios.openmenu.domain.CommandPolicy;
import com.martelstudios.openmenu.domain.MenuIds;
import com.martelstudios.openmenu.domain.TabOrder;
import com.martelstudios.openmenu.storage.MenuPreferences;
import com.martelstudios.openmenu.storage.Shortcut;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

final class MenuDraft {
    private final MenuPreferences original;
    private final List<TabSpec> tabs;
    private final boolean shortcutsAllowed;
    private final List<Shortcut> shortcuts;
    private final Set<String> hidden;
    private List<String> order;

    MenuDraft(@Nonnull MenuPreferences original, @Nonnull List<TabSpec> tabs, boolean shortcutsAllowed) {
        this.original = original;
        this.tabs = List.copyOf(tabs);
        this.shortcutsAllowed = shortcutsAllowed;
        shortcuts = new ArrayList<>(original.shortcuts());
        hidden = new HashSet<>(original.hidden());
        order = TabOrder.reconcile(original.order(), defaults());
    }

    @Nonnull
    private List<String> defaults() {
        var ids = new ArrayList<String>();
        tabs.forEach(tab -> ids.add(tab.id()));
        if (shortcutsAllowed) shortcuts.forEach(shortcut -> ids.add(shortcut.id()));
        return ids;
    }

    /** @return the entries the player may use, those they {@linkplain #hidden(String) hid} included. */
    @Nonnull
    List<String> visible() {
        return TabOrder.visible(order, Set.copyOf(defaults()));
    }

    boolean hidden(@Nonnull String id) {
        return hidden.contains(id);
    }

    /** Hides an entry, or shows it again. */
    void toggle(@Nonnull String id) {
        if (!hidden.remove(id)) hidden.add(id);
    }

    boolean current(@Nonnull MenuPreferences saved, @Nonnull List<TabSpec> available, boolean allowed) {
        return original.equals(saved) && tabs.equals(available) && shortcutsAllowed == allowed;
    }

    @Nonnull
    MenuPreferences snapshot() {
        return new MenuPreferences(original.revision(), order, shortcuts, hidden);
    }

    void move(@Nonnull String id, int delta) {
        order = TabOrder.move(order, Set.copyOf(defaults()), id, delta);
    }

    @Nonnull
    Optional<String> add(@Nullable String title, @Nullable String input, @Nonnull CommandPolicy policy, @Nonnull Function<String, CommandPolicy.Failure> access) {
        if (!shortcutsAllowed) return Optional.of("openmenu.add.permission");
        if (shortcuts.size() >= 64) return Optional.of("openmenu.add.limit");
        if (title == null || title.isBlank() || title.length() > 64 || title.chars().anyMatch(Character::isISOControl)) {
            return Optional.of("openmenu.add.title");
        }
        var decision = policy.check(input, access);
        if (decision.failure() != null) {
            return Optional.of("openmenu.add." + decision.failure().name().toLowerCase(Locale.ROOT));
        }
        var shortcut = Shortcut.create(title.strip(), decision.command());
        shortcuts.add(shortcut);
        order = TabOrder.reconcile(order, List.of(shortcut.id()));
        return Optional.empty();
    }

    void remove(@Nonnull String id) {
        if (shortcutsAllowed && shortcuts.removeIf(shortcut -> shortcut.id().equals(id))) {
            order = order.stream().filter(entry -> !entry.equals(id)).toList();
            hidden.remove(id);
        }
    }

    @Nonnull
    Optional<String> command(@Nonnull MenuPreferences saved, @Nonnull String id, @Nonnull CommandPolicy policy) {
        if (!shortcutsAllowed || !original.equals(saved)) return Optional.empty();
        return saved.shortcuts().stream().filter(shortcut -> shortcut.id().equals(id))
                .findFirst().flatMap(shortcut -> policy.resolve(shortcut.command()));
    }

    /** @return the command a shortcut runs, as typed in the chat. */
    @Nonnull
    String commandLine(@Nonnull String id) {
        return "/" + shortcuts.stream().filter(shortcut -> shortcut.id().equals(id)).findFirst().orElseThrow().command();
    }

    boolean runnable(@Nonnull String id, @Nonnull CommandPolicy policy, @Nonnull Function<String, CommandPolicy.Failure> access) {
        return shortcuts.stream().filter(shortcut -> shortcut.id().equals(id))
                .anyMatch(shortcut -> policy.check(shortcut.command(), access).failure() == null);
    }

    /** @return the image a tab asked for, {@code null} for none and for a shortcut. */
    @Nullable
    String icon(@Nonnull String id) {
        return tabs.stream().filter(tab -> tab.id().equals(id)).findFirst().map(TabSpec::icon).orElse(null);
    }

    @Nonnull
    String title(@Nonnull String id) {
        if (MenuIds.isShortcut(id)) {
            return shortcuts.stream().filter(shortcut -> shortcut.id().equals(id))
                    .findFirst().orElseThrow().title();
        }
        return tabs.stream().filter(tab -> tab.id().equals(id)).findFirst().orElseThrow().translationKey();
    }
}
