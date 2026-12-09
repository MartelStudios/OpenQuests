package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opennavigation.routes.Route;
import com.martelstudios.opennavigation.services.NavigationService;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsDraft;
import com.martelstudios.opensettings.api.SettingsGroup;
import com.martelstudios.opensettings.api.SettingsPage;
import com.martelstudios.opensettings.storage.SettingsStorageException;
import com.martelstudios.opensettings.themes.SettingsDocuments;
import com.martelstudios.opensettings.themes.SettingsThemes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The settings screen: the groups and pages the player may open on the side, the open page's
 * components in the middle. Changes wait in a draft until Save. Groups fold like the chapters of
 * the OpenQuests journal.
 */
public final class SettingsScreen extends InteractiveCustomUIPage<SettingsScreen.ScreenEvent> {

    private static final String GROUPS = "#Groups";
    private static final String COMPONENTS = "#Components";

    private final SettingsRegistry registry;
    // Namespaces of the groups the player unfolded; the open page's group always starts unfolded
    private final Set<String> unfolded = new HashSet<>();

    @Nullable
    private SettingsPage page;
    private SettingsDraft draft;

    public SettingsScreen(@Nonnull PlayerRef playerRef, @Nonnull SettingsRegistry registry, @Nonnull Route route) {
        super(playerRef, CustomPageLifetime.CanDismiss, ScreenEvent.CODEC);
        this.registry = registry;
        show(route);
    }

    /**
     * Opens the page {@code route} names on the screen already standing, dropping unsaved changes.
     */
    public void navigatedTo(@Nonnull Route route) {
        show(route);
        rebuild();
    }

    /**
     * @return the first page {@code player} may open, {@code null} when they may open none.
     */
    @Nullable
    public static SettingsPage firstPage(@Nonnull SettingsRegistry registry, @Nonnull UUID player) {
        Predicate<String> granted = node -> PermissionsModule.get().hasPermission(player, node);
        List<SettingsGroup> groups = registry.visibleGroups(granted);

        return groups.isEmpty() ? null : groups.getFirst().pagesFor(granted).getFirst();
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        commandBuilder.append(SettingsThemes.document(SettingsDocuments.FRAME));
        commandBuilder.set("#Save.Text", Message.translation("opensettings.screen.save"))
                      .set("#Cancel.Text", Message.translation("opensettings.screen.cancel"))
                      .set("#Reset.Text", Message.translation("opensettings.screen.reset"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.CLOSE), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#Save", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.SAVE), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#Cancel", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.CANCEL), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#Reset", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.RESET), false);

        renderGroups(commandBuilder, eventBuilder);
        if (page != null) renderPage(page, commandBuilder, eventBuilder);
        renderActions(commandBuilder);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull ScreenEvent event) {
        if (event.action == null) return;

        switch (event.action) {
            case ScreenEvent.CLOSE -> {
                Player player = store.getComponent(ref, Player.getComponentType());
                if (player != null) player.getPageManager().setPage(ref, store, Page.None);
            }
            case ScreenEvent.OPEN -> open(event.target);
            case ScreenEvent.FOLD -> fold(event.target);
            case ScreenEvent.CHANGE -> {
                if (page != null && event.index != null) {
                    SettingsScreenEvents.change(page, granted(), parse(event.index), event.flag, event.number, event.text, draft);
                    UICommandBuilder commandBuilder = new UICommandBuilder();
                    renderActions(commandBuilder);
                    sendUpdate(commandBuilder, false);
                }
            }
            case ScreenEvent.SAVE -> {
                save(draft);
                rebuild();
            }
            case ScreenEvent.CANCEL -> {
                draft.discard();
                rebuild();
            }
            case ScreenEvent.RESET -> reset();
            case ScreenEvent.PRESS -> press(event.index);
            case ScreenEvent.ADD, ScreenEvent.REMOVE, ScreenEvent.RAISE, ScreenEvent.LOWER, ScreenEvent.FALLBACK -> editEntries(event);
            default -> {}
        }
    }

    private void show(@Nonnull Route route) {
        UUID player = playerRef.getUuid();
        String[] target = SettingsRoutes.target(route);
        SettingsPage named = target == null ? null : registry.find(target[0], target[1]);

        // A page undeclared since, or one the player lost access to, opens the first one instead
        page = named != null && granted().test(named.permission()) ? named : firstPage(registry, player);
        draft = OpenSettings.get().draft(page == null ? player : SettingsScreenEvents.layer(page, player));
        if (page != null) unfolded.add(page.namespace());
    }

    private void fold(@Nullable String namespace) {
        if (namespace == null) return;
        if (!unfolded.remove(namespace)) unfolded.add(namespace);

        UICommandBuilder commandBuilder = new UICommandBuilder();
        UIEventBuilder eventBuilder = new UIEventBuilder();
        renderGroups(commandBuilder, eventBuilder);
        sendUpdate(commandBuilder, eventBuilder, false);
    }

    private void open(@Nullable String target) {
        if (target == null) return;

        String[] parts = target.split(":", 2);
        SettingsPage chosen = parts.length == 2 ? registry.find(parts[0], parts[1]) : null;
        if (chosen == null || !granted().test(chosen.permission())) return;

        NavigationService.get().replace(playerRef, SettingsRoutes.ROUTER, SettingsRoutes.page(chosen));
    }

    private void reset() {
        if (page == null) return;

        // Saved at once, so what the page shows afterwards is what players get
        draft.discard();
        for (Component component : page.components()) {
            Setting<?> setting = SettingsScreenEvents.settingOf(component);
            if (setting != null) draft.reset(setting);
        }
        save(draft);
        rebuild();
    }

    private void press(@Nullable String index) {
        if (page == null || index == null || !granted().test(page.permission())) return;

        List<Component> components = page.components();
        int position = parse(index);
        if (position >= 0 && position < components.size() && components.get(position) instanceof Component.Button button) button.action().accept(playerRef);
    }

    private void editEntries(@Nonnull ScreenEvent event) {
        if (page == null || event.index == null) return;

        int index = parse(event.index);
        boolean took;
        try {
            took = switch (event.action) {
                case ScreenEvent.ADD -> SettingsScreenEvents.add(page, granted(), index, event.text, event.choice);
                case ScreenEvent.REMOVE -> SettingsScreenEvents.remove(page, granted(), index, event.target);
                case ScreenEvent.RAISE -> SettingsScreenEvents.move(page, granted(), index, event.target, -1);
                case ScreenEvent.LOWER -> SettingsScreenEvents.move(page, granted(), index, event.target, 1);
                default -> SettingsScreenEvents.fallback(page, granted(), index, event.choice, OpenSettings.get(), SettingsScreenEvents.layer(page, playerRef.getUuid()));
            };
        } catch (IllegalArgumentException | SettingsStorageException e) {
            took = false;
        }
        if (!took) playerRef.sendMessage(Message.translation("opensettings.screen.refused"));
        // A refused addition leaves the page as drawn, so the player corrects what they typed
        if (took || !event.action.equals(ScreenEvent.ADD)) rebuild();
    }

    private void save(@Nonnull SettingsDraft changes) {
        try {
            changes.commit();
        } catch (IllegalArgumentException e) {
            changes.discard();
            playerRef.sendMessage(Message.translation("opensettings.screen.refused"));
        } catch (SettingsStorageException e) {
            changes.discard();
            playerRef.sendMessage(Message.translation("opensettings.screen.failed"));
        }
    }

    private void renderGroups(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        Predicate<String> granted = granted();
        int index = 0;

        commandBuilder.clear(GROUPS);
        for (SettingsGroup group : registry.visibleGroups(granted)) {
            boolean open = unfolded.contains(group.namespace());
            String heading = GROUPS + "[" + index++ + "]";
            commandBuilder.append(GROUPS, SettingsThemes.document(SettingsDocuments.GROUP_ENTRY))
                          .set(heading + " #Fold.Text", open ? "-" : "+")
                          .set(heading + " #Name.TextSpans", Message.translation(group.nameKey()));
            if (group.icon() != null) {
                commandBuilder.set(heading + " #Icon.AssetPath", group.icon())
                              .set(heading + " #Icon.Visible", true);
            }
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, heading, EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.FOLD)
                                                                                                .append(ScreenEvent.KEY_TARGET, group.namespace()), false);
            if (!open) continue;

            for (SettingsPage entry : group.pagesFor(granted)) {
                String link = GROUPS + "[" + index++ + "]";
                commandBuilder.append(GROUPS, SettingsThemes.document(SettingsDocuments.PAGE_ENTRY))
                              .set(link + ".Text", Message.translation(entry.nameKey()))
                              .set(link + ".Disabled", entry == page);
                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, link, EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.OPEN)
                                                                                                 .append(ScreenEvent.KEY_TARGET, entry.namespace() + ":" + entry.key()), false);
            }
        }
    }

    private void renderPage(@Nonnull SettingsPage open, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        commandBuilder.set("#PageTitle.TextSpans", Message.translation(open.nameKey()));

        List<Component> components = open.components();
        for (int index = 0; index < components.size(); index++) {
            String selector = COMPONENTS + "[" + index + "]";
            String position = String.valueOf(index);

            switch (components.get(index)) {
                case Component.Title title -> commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.TITLE))
                                                            .set(selector + ".TextSpans", Message.translation(title.key()));
                case Component.Help help -> commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.HELP))
                                                          .set(selector + ".TextSpans", Message.translation(help.key()));
                case Component.Example example -> commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.EXAMPLE))
                                                                .set(selector + " #Sample.TextSpans", Message.raw(example.sample()))
                                                                .set(selector + " #Text.TextSpans", Message.translation(example.key()));
                case Component.Toggle toggle -> {
                    commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.TOGGLE))
                                  .set(selector + " #Label.TextSpans", label(toggle.setting()))
                                  .set(selector + " #CheckBox.Value", shown(toggle.setting()));
                    bindChange(eventBuilder, selector + " #CheckBox", position, ScreenEvent.KEY_FLAG);
                }
                case Component.Slider slider -> {
                    commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.SLIDER))
                                  .set(selector + " #Label.TextSpans", label(slider.setting()))
                                  .set(selector + " #Input.Min", slider.min())
                                  .set(selector + " #Input.Max", slider.max())
                                  .set(selector + " #Input.Step", slider.step())
                                  .set(selector + " #Input.Value", shown(slider.setting()));
                    bindChange(eventBuilder, selector + " #Input", position, ScreenEvent.KEY_NUMBER);
                }
                case Component.Text text -> {
                    commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.TEXT))
                                  .set(selector + " #Label.TextSpans", label(text.setting()))
                                  .set(selector + " #Input.Value", shown(text.setting()));
                    bindChange(eventBuilder, selector + " #Input", position, ScreenEvent.KEY_TEXT);
                }
                case Component.Dropdown<?> dropdown -> {
                    commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.DROPDOWN))
                                  .set(selector + " #Label.TextSpans", label(dropdown.setting()));
                    renderChoices(dropdown, selector + " #Input", commandBuilder);
                    bindChange(eventBuilder, selector + " #Input", position, ScreenEvent.KEY_TEXT);
                }
                case Component.Button button -> {
                    commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.BUTTON))
                                  .set(selector + " #Button.Text", Message.translation(button.labelKey()));
                    eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #Button", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.PRESS)
                                                                                                                       .append(ScreenEvent.KEY_INDEX, position), false);
                }
                case Component.Entries entries -> renderEntries(entries, selector, position, commandBuilder, eventBuilder);
            }
        }
    }

    private void renderEntries(@Nonnull Component.Entries entries, @Nonnull String selector, @Nonnull String position,
                               @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        Options<String> choices = entries.choices();
        List<DropdownEntryInfo> options = options(choices);
        commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.ENTRIES))
                      .set(selector + " #Choice.Entries", options)
                      .set(selector + " #Choice.Value", options.isEmpty() ? "" : "0");
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #Add", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.ADD)
                                                                                                    .append(ScreenEvent.KEY_INDEX, position)
                                                                                                    .append(ScreenEvent.KEY_TEXT, selector + " #Key.Value")
                                                                                                    .append(ScreenEvent.KEY_CHOICE, selector + " #Choice.Value"), false);

        List<Component.Entries.Row> rows = entries.rows().get();
        for (int index = 0; index < rows.size(); index++) {
            Component.Entries.Row row = rows.get(index);
            String rowSelector = selector + " #Rows[" + index + "]";
            String labelKey = choices.labelKey(row.choice());
            commandBuilder.append(selector + " #Rows", SettingsThemes.document(SettingsDocuments.ENTRY_ROW))
                          .set(rowSelector + " #Key.TextSpans", Message.raw(row.key()))
                          .set(rowSelector + " #Choice.TextSpans", labelKey == null ? Message.raw(row.choice()) : Message.translation(labelKey))
                          .set(rowSelector + " #Raise.Disabled", index == 0)
                          .set(rowSelector + " #Lower.Disabled", index == rows.size() - 1);
            if (row.noteKey() != null) {
                commandBuilder.set(rowSelector + " #Note.TextSpans", Message.translation(row.noteKey()))
                              .set(rowSelector + " #Note.Visible", true);
            }
            bindRow(eventBuilder, rowSelector + " #Remove", ScreenEvent.REMOVE, position, row.key());
            if (index > 0) bindRow(eventBuilder, rowSelector + " #Raise", ScreenEvent.RAISE, position, row.key());
            if (index < rows.size() - 1) bindRow(eventBuilder, rowSelector + " #Lower", ScreenEvent.LOWER, position, row.key());
        }

        Setting<String> fallback = entries.fallback();
        commandBuilder.setObject(selector + ".Anchor", entriesAnchor(rows.size(), fallback != null))
                      .set(selector + " #FallbackRow.Visible", fallback != null);
        if (fallback == null) return;

        int chosen = choices.values().indexOf(shown(fallback));
        commandBuilder.set(selector + " #FallbackLabel.TextSpans", label(fallback))
                      .set(selector + " #Fallback.Entries", options)
                      .set(selector + " #Fallback.Value", chosen < 0 ? "" : String.valueOf(chosen));
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, selector + " #Fallback", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.FALLBACK)
                                                                                                         .append(ScreenEvent.KEY_INDEX, position)
                                                                                                         .append(ScreenEvent.KEY_CHOICE, selector + " #Fallback.Value"), false);
    }

    /**
     * The list grows with its rows so the page scrolls, not a box inside it; the sizes are those of
     * the Classic documents, which {@link SettingsDocuments#ENTRIES} asks themes to keep.
     */
    @Nonnull
    private static Anchor entriesAnchor(int rows, boolean fallback) {
        Anchor anchor = new Anchor();
        anchor.setHeight(Value.of(16 + 44 + 42 * rows + (fallback ? 44 : 0)));
        anchor.setBottom(Value.of(4));
        return anchor;
    }

    private static void bindRow(@Nonnull UIEventBuilder eventBuilder, @Nonnull String button, @Nonnull String action, @Nonnull String position, @Nonnull String key) {
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, button, EventData.of(ScreenEvent.KEY_ACTION, action)
                                                                                         .append(ScreenEvent.KEY_INDEX, position)
                                                                                         .append(ScreenEvent.KEY_TARGET, key), false);
    }

    /**
     * Save and Cancel wait for a change, Reset for a saved value to clear.
     */
    private void renderActions(@Nonnull UICommandBuilder commandBuilder) {
        boolean resettable = page != null && SettingsScreenEvents.resettable(page, playerRef.getUuid(), OpenSettings.get());
        commandBuilder.set("#Save.Disabled", draft.isEmpty())
                      .set("#Cancel.Disabled", draft.isEmpty())
                      .set("#Reset.Disabled", !resettable);
    }

    private <T> void renderChoices(@Nonnull Component.Dropdown<T> dropdown, @Nonnull String input, @Nonnull UICommandBuilder commandBuilder) {
        int chosen = dropdown.options().values().indexOf(shown(dropdown.setting()));
        commandBuilder.set(input + ".Entries", options(dropdown.options()))
                      .set(input + ".Value", chosen < 0 ? "" : String.valueOf(chosen));
    }

    @Nonnull
    private static <T> List<DropdownEntryInfo> options(@Nonnull Options<T> options) {
        List<T> values = options.values();
        List<DropdownEntryInfo> entries = new ArrayList<>();
        for (int index = 0; index < values.size(); index++) {
            String key = options.labelKey(values.get(index));
            LocalizableString label = key == null ? LocalizableString.fromString(String.valueOf(values.get(index))) : LocalizableString.fromMessageId(key);
            // The option's position is its value on the client, so any type round-trips as text
            entries.add(new DropdownEntryInfo(label, String.valueOf(index)));
        }
        return entries;
    }

    private static void bindChange(@Nonnull UIEventBuilder eventBuilder, @Nonnull String input, @Nonnull String position, @Nonnull String valueKey) {
        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, input, EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.CHANGE)
                                                                                         .append(ScreenEvent.KEY_INDEX, position)
                                                                                         .append(valueKey, input + ".Value"), false);
    }

    /**
     * @return the draft's value when the player changed it, else the stored one of the layer the page edits.
     */
    @Nonnull
    private <T> T shown(@Nonnull Setting<T> setting) {
        UUID layer = page == null ? null : SettingsScreenEvents.layer(page, playerRef.getUuid());
        OpenSettings settings = OpenSettings.get();

        return draft.pending(setting).orElseGet(() -> layer == null ? settings.readServer(setting) : settings.read(layer, setting));
    }

    /**
     * A setting's label is found by convention, so a mod names it once in its language file.
     */
    @Nonnull
    private static Message label(@Nonnull Setting<?> setting) {
        return Message.translation(setting.namespace() + ".settings." + setting.key());
    }

    @Nonnull
    private Predicate<String> granted() {
        UUID player = playerRef.getUuid();
        return node -> PermissionsModule.get().hasPermission(player, node);
    }

    private static int parse(@Nonnull String index) {
        try {
            return Integer.parseInt(index);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * What the client sends: an action, and for a change the component's position and its value
     * under the key matching its kind.
     */
    public static final class ScreenEvent {

        static final String KEY_ACTION = "Action";
        static final String KEY_TARGET = "Target";
        static final String KEY_INDEX = "Index";
        static final String KEY_FLAG = "@Flag";
        static final String KEY_NUMBER = "@Number";
        static final String KEY_TEXT = "@Text";
        static final String KEY_CHOICE = "@Choice";

        static final String CLOSE = "close";
        static final String OPEN = "open";
        static final String FOLD = "fold";
        static final String CHANGE = "change";
        static final String SAVE = "save";
        static final String CANCEL = "cancel";
        static final String RESET = "reset";
        static final String PRESS = "press";
        static final String ADD = "add";
        static final String REMOVE = "remove";
        static final String RAISE = "raise";
        static final String LOWER = "lower";
        static final String FALLBACK = "fallback";

        public static final BuilderCodec<ScreenEvent> CODEC = BuilderCodec.builder(ScreenEvent.class, ScreenEvent::new)
                                                                          .append(new KeyedCodec<>(KEY_ACTION, Codec.STRING), (event, value) -> event.action = value, event -> event.action)
                                                                          .add()
                                                                          .append(new KeyedCodec<>(KEY_TARGET, Codec.STRING), (event, value) -> event.target = value, event -> event.target)
                                                                          .add()
                                                                          .append(new KeyedCodec<>(KEY_INDEX, Codec.STRING), (event, value) -> event.index = value, event -> event.index)
                                                                          .add()
                                                                          .append(new KeyedCodec<>(KEY_FLAG, Codec.BOOLEAN), (event, value) -> event.flag = value, event -> event.flag)
                                                                          .add()
                                                                          .append(new KeyedCodec<>(KEY_NUMBER, Codec.DOUBLE), (event, value) -> event.number = value, event -> event.number)
                                                                          .add()
                                                                          .append(new KeyedCodec<>(KEY_TEXT, Codec.STRING), (event, value) -> event.text = value, event -> event.text)
                                                                          .add()
                                                                          .append(new KeyedCodec<>(KEY_CHOICE, Codec.STRING), (event, value) -> event.choice = value, event -> event.choice)
                                                                          .add()
                                                                          .build();

        private String action;
        private String target;
        private String index;
        private Boolean flag;
        private Double number;
        private String text;
        private String choice;
    }
}
