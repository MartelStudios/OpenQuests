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
import com.hypixel.hytale.server.core.asset.type.inputaction.InputActionDefinition;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.ui.Anchor;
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
import com.martelstudios.opensettings.api.PageBar;
import com.martelstudios.opensettings.api.PageExitGuard;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsDraft;
import com.martelstudios.opensettings.api.SettingsGroup;
import com.martelstudios.opensettings.api.SettingsPage;
import com.martelstudios.opensettings.storage.SettingsStorageException;
import com.martelstudios.opensettings.themes.SettingsDocuments;
import com.martelstudios.opensettings.themes.SettingsThemes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The settings screen: the groups and pages the player may open on the side, the open page's
 * components in the middle. Changes wait in a draft until Save. Groups fold like the chapters of
 * the OpenQuests journal.
 */
public final class SettingsScreen extends InteractiveCustomUIPage<SettingsScreen.ScreenEvent> implements PageExitGuard {

    private static final String GROUPS = "#Groups";
    private static final String COMPONENTS = "#Components";
    // What the exit prompt resumes when the player asked to close rather than to follow a bar tab
    private static final String CLOSE_REQUEST = "close";
    // Its own document: a theme's Binding lacking the element would disconnect whoever is sent it
    private static final String BINDING_KEY = "OpenSettings/BindingKey.ui";
    private static final String BINDING_HINT = "OpenSettings/BindingHint.ui";
    private static final String SWITCH_ROW = "OpenSettings/SwitchRow.ui";
    // The pickers a component may hold: a dropdown's, and an Entries list's add row and fallback
    private static final String INPUT = "input";
    private static final String CHOICE = "choice";
    private static final String FALLBACK = "fallback";

    private final SettingsRegistry registry;
    // Namespaces of the groups the player unfolded; the open page's group always starts unfolded
    private final Set<String> unfolded = new HashSet<>();

    @Nullable
    private SettingsPage page;
    private SettingsDraft draft;
    private final SettingsBar bar = new SettingsBar();
    private final ExitPrompt exit = new ExitPrompt();
    private final PanelButtons panelButtons = new PanelButtons();
    // The picker standing open, as "<component>:<slot>", null when none
    @Nullable
    private String picker;
    // The option each Entries add row will add, by component position; the first until the player picks
    private final Map<Integer, Integer> addChoices = new HashMap<>();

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
        String frame = SettingsThemes.document(SettingsDocuments.FRAME);
        commandBuilder.append(frame);
        exit.close();
        if (bar.open(playerRef, frame, commandBuilder, eventBuilder)) exit.draw(commandBuilder, eventBuilder);
        commandBuilder.set("#Save.Text", Message.translation("opensettings.screen.save"))
                      .set("#Cancel.Text", Message.translation("opensettings.screen.cancel"))
                      .set("#Reset.Text", Message.translation("opensettings.screen.reset"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.CLOSE), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#Save", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.SAVE), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#Cancel", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.CANCEL), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#Reset", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.RESET), false);

        panelButtons.clear();
        renderGroups(commandBuilder, eventBuilder);
        if (page != null) renderPage(page, commandBuilder, eventBuilder);
        if (page != null && page.panel() != null && granted().test(page.permission())) panelButtons.draw(page.panel(), playerRef, COMPONENTS, commandBuilder, eventBuilder);
        renderActions(commandBuilder);
    }

    /**
     * Ends the page's navigation session when another page replaces it.
     */
    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        bar.close();
        exit.close();
        super.onDismiss(ref, store);
    }

    /**
     * Keeps pending changes on screen until the player explicitly saves or cancels them.
     */
    @Override
    public boolean mayLeave() {
        if (draft.isEmpty()) return true;
        playerRef.sendMessage(Message.translation("opensettings.screen.unsaved"));
        return false;
    }

    private boolean isCurrent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        if (!ref.equals(playerRef.getReference())) return false;
        Player player = store.getComponent(ref, Player.getComponentType());
        return player != null && player.getPageManager().getCustomPage() == this;
    }

    private void followBar(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nullable String token) {
        if (!isCurrent(ref, store)) return;
        UICommandBuilder commandBuilder = new UICommandBuilder();
        UIEventBuilder eventBuilder = new UIEventBuilder();
        if (bar.redraw(token, () -> requestExit(token), commandBuilder, eventBuilder)) sendUpdate(commandBuilder, eventBuilder, false);
    }

    private boolean requestExit(@Nonnull String request) {
        if (draft.isEmpty()) return true;
        UICommandBuilder commandBuilder = new UICommandBuilder();
        exit.ask(request, commandBuilder);
        sendUpdate(commandBuilder, false);
        return false;
    }

    private void closeScreen(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player != null) player.getPageManager().setPage(ref, store, Page.None);
    }

    private void answerExit(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull ExitPrompt.Choice choice) {
        String request = exit.answer(choice, draft, this::save);
        if (request == null) {
            UICommandBuilder commandBuilder = new UICommandBuilder();
            exit.hide(commandBuilder);
            sendUpdate(commandBuilder, false);
        } else if (CLOSE_REQUEST.equals(request)) {
            closeScreen(ref, store);
        } else {
            followBar(ref, store, request);
            // A refused destination or a shortcut can leave this page on screen
            if (isCurrent(ref, store)) rebuild();
        }
    }

    private void pressPanel(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull ScreenEvent event) {
        PanelButtons.Button button = panelButtons.find(event.target);
        if (button != null && runPanel(ref, store, button, event.text, event.detail)) rebuild();
    }

    /**
     * @return whether the panel took the press; the player is told of a refusal.
     */
    private boolean runPanel(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull PanelButtons.Button button, @Nullable String first, @Nullable String second) {
        if (page == null || !isCurrent(ref, store) || !granted().test(page.permission())) return false;

        try {
            Optional<String> refusal = button.action().apply(first, second);
            refusal.ifPresent(error -> refusePanel(button, error));
            return refusal.isEmpty();
        } catch (SettingsStorageException e) {
            playerRef.sendMessage(Message.translation("opensettings.screen.refused"));
            return false;
        }
    }

    private void refusePanel(@Nonnull PanelButtons.Button button, @Nonnull String error) {
        if (button.refusal() == null) playerRef.sendMessage(Message.translation(error));
        else sendUpdate(new UICommandBuilder().set(button.refusal(), Message.translation(error)), false);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull ScreenEvent event) {
        if (event.action == null) return;

        if (exit.isPending()) {
            ExitPrompt.Choice choice = ExitPrompt.choice(event.action);
            if (choice != null && isCurrent(ref, store)) answerExit(ref, store, choice);
            return;
        }
        switch (event.action) {
            case PageBar.ACTION -> followBar(ref, store, event.target);
            case ScreenEvent.CLOSE -> {
                if (isCurrent(ref, store) && (!bar.isOpen() || requestExit(CLOSE_REQUEST))) closeScreen(ref, store);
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
            case ScreenEvent.FLIP -> flip(event.index);
            case ScreenEvent.SAVE -> {
                save(draft);
                rebuild();
            }
            case ScreenEvent.CANCEL -> {
                draft.discard();
                rebuild();
            }
            case ScreenEvent.RESET -> reset(ref, store);
            case ScreenEvent.PANEL -> pressPanel(ref, store, event);
            case ScreenEvent.PRESS -> press(event.index);
            case ScreenEvent.ADD, ScreenEvent.REMOVE, ScreenEvent.RAISE, ScreenEvent.LOWER -> editEntries(event);
            case ScreenEvent.TOGGLE -> toggle(event.target);
            case ScreenEvent.PICK -> pick(event.target, event.option);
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
        picker = null;
        addChoices.clear();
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

    private void reset(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        if (page == null) return;
        PanelButtons.Button panel = panelButtons.reset();
        if (panel != null && !runPanel(ref, store, panel, null, null)) return;

        var resets = OpenSettings.get().draft(SettingsScreenEvents.layer(page, playerRef.getUuid()));
        SettingsScreenEvents.settingsOf(page, playerRef.getUuid()).forEach(resets::reset);
        if (save(resets)) draft.discard();
        rebuild();
    }

    private void flip(@Nullable String index) {
        if (page == null || index == null) return;

        List<Component> components = page.components();
        int position = parse(index);
        Setting<Boolean> setting = position >= 0 && position < components.size() ? SettingsScreenEvents.switchOf(components.get(position)) : null;
        if (setting == null) return;

        boolean flipped = !shown(setting);
        if (!SettingsScreenEvents.change(page, granted(), position, flipped, null, null, draft)) return;

        UICommandBuilder commandBuilder = new UICommandBuilder().set(COMPONENTS + "[" + position + "] #CheckBox.Value", flipped);
        renderActions(commandBuilder);
        sendUpdate(commandBuilder, false);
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
                case ScreenEvent.ADD -> SettingsScreenEvents.add(page, granted(), index, event.text, String.valueOf(addChoices.getOrDefault(index, 0)));
                case ScreenEvent.REMOVE -> SettingsScreenEvents.remove(page, granted(), index, event.target);
                case ScreenEvent.RAISE -> SettingsScreenEvents.move(page, granted(), index, event.target, -1);
                case ScreenEvent.LOWER -> SettingsScreenEvents.move(page, granted(), index, event.target, 1);
                default -> false;
            };
        } catch (IllegalArgumentException | SettingsStorageException e) {
            took = false;
        }
        if (!took) playerRef.sendMessage(Message.translation("opensettings.screen.refused"));
        // A refused addition leaves the page as drawn, so the player corrects what they typed
        if (took || !event.action.equals(ScreenEvent.ADD)) rebuild();
    }

    private boolean save(@Nonnull SettingsDraft changes) {
        String failure = SettingsScreenEvents.save(changes, page != null && granted().test(page.permission()));
        if (failure == null) return true;
        playerRef.sendMessage(Message.translation(failure));
        return false;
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
        commandBuilder.set(bar.titleLabel() + ".TextSpans", Message.translation(open.nameKey()));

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
                    appendSwitchRow(selector, position, commandBuilder, eventBuilder);
                    commandBuilder.append(selector, SettingsThemes.document(SettingsDocuments.TOGGLE))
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
                    bindToggle(eventBuilder, selector + " #Input", pickerId(index, INPUT));
                    renderPicker(index, INPUT, commandBuilder, eventBuilder);
                }
                case Component.Button button -> {
                    commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.BUTTON))
                                  .set(selector + " #Button.Text", Message.translation(button.labelKey()));
                    eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #Button", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.PRESS)
                                                                                                                       .append(ScreenEvent.KEY_INDEX, position), false);
                }
                case Component.Binding binding -> {
                    InputActionDefinition action = InputActionDefinition.getAssetMap().getAsset(binding.actionId());
                    boolean known = action != null && action.getName() != null;
                    boolean switchable = binding.hint() != null;
                    if (switchable) appendSwitchRow(selector, position, commandBuilder, eventBuilder);
                    String row = switchable ? selector + "[0]" : selector;
                    commandBuilder.append(switchable ? selector : COMPONENTS, SettingsThemes.document(SettingsDocuments.BINDING))
                                  .set(selector + " #Name.TextSpans", known ? Message.translation(action.getName()) : Message.raw(binding.actionId()))
                                  .set(selector + " #Key.TextSpans", Message.translation("opensettings.screen.unbound"))
                                  .set(selector + " #Key.Visible", !known);
                    if (switchable) {
                        commandBuilder.insertBefore(selector + " #Name", BINDING_HINT)
                                      .set(selector + " #CheckBox.Value", shown(binding.hint()));
                        bindChange(eventBuilder, selector + " #CheckBox", position, ScreenEvent.KEY_FLAG);
                    }
                    if (known) {
                        // Written inline: set by selector on an open page, the key was seen left blank
                        commandBuilder.append(row, BINDING_KEY)
                                      .appendInline(selector + " #Badge", "HotkeyLabel { InputBindingKey: \"" + binding.actionId() + "\"; }");
                    }
                }
                case Component.Entries entries -> renderEntries(entries, index, commandBuilder, eventBuilder);
                case Component.Cards cards -> {
                    CardChecks checks = new CardChecks(OpenSettings.get(), SettingsScreenEvents.layer(open, playerRef.getUuid()));
                    commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.CARDS));
                    new CardsView(checks, commandBuilder, panelButtons.binder(eventBuilder)).draw(cards.cards().apply(playerRef.getUuid()), selector);
                }
            }
        }
    }

    private void renderEntries(@Nonnull Component.Entries entries, int component,
                               @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        String selector = COMPONENTS + "[" + component + "]";
        String position = String.valueOf(component);
        Options<String> choices = entries.choices();
        commandBuilder.append(COMPONENTS, SettingsThemes.document(SettingsDocuments.ENTRIES));
        bindToggle(eventBuilder, selector + " #Choice", pickerId(component, CHOICE));
        renderPicker(component, CHOICE, commandBuilder, eventBuilder);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector + " #Add", EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.ADD)
                                                                                                    .append(ScreenEvent.KEY_INDEX, position)
                                                                                                    .append(ScreenEvent.KEY_TEXT, selector + " #Key.Value"), false);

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
        commandBuilder.set(selector + " #FallbackRow.Visible", fallback != null);
        if (fallback != null) {
            commandBuilder.set(selector + " #FallbackLabel.TextSpans", label(fallback));
            bindToggle(eventBuilder, selector + " #Fallback", pickerId(component, FALLBACK));
            renderPicker(component, FALLBACK, commandBuilder, eventBuilder);
        }
    }

    /**
     * The list grows with its rows and its open picker so the page scrolls, not a box inside it; the
     * sizes are those of the Classic documents, which {@link SettingsDocuments#ENTRIES} asks themes to keep.
     */
    @Nonnull
    private static Anchor entriesAnchor(int rows, boolean fallback, int options) {
        Anchor anchor = new Anchor();
        anchor.setHeight(Value.of(16 + 44 + 42 * rows + (fallback ? 44 : 0) + SettingsDocuments.CHOICE_HEIGHT * options));
        anchor.setBottom(Value.of(4));
        return anchor;
    }

    /**
     * Draws one picker of component {@code component}: its chosen option on the button, and the
     * options under it while it stands open. An Entries list also takes the height they need.
     */
    private void renderPicker(int component, @Nonnull String slot, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        if (page == null || component < 0 || component >= page.components().size()) return;

        String selector = COMPONENTS + "[" + component + "]";
        String id = pickerId(component, slot);
        boolean open = id.equals(picker);
        switch (page.components().get(component)) {
            case Component.Dropdown<?> dropdown when slot.equals(INPUT) ->
                    renderOptions(dropdown.options(), dropdown.options().values().indexOf(shown(dropdown.setting())), selector + " #Input", selector + " #Options", id, open, commandBuilder, eventBuilder);
            case Component.Entries entries -> {
                Options<String> choices = entries.choices();
                int count = choices.values().size();
                if (slot.equals(CHOICE)) {
                    int chosen = Math.min(addChoices.getOrDefault(component, 0), count - 1);
                    renderOptions(choices, chosen, selector + " #Choice", selector + " #ChoiceOptions", id, open, commandBuilder, eventBuilder);
                } else if (slot.equals(FALLBACK) && entries.fallback() != null) {
                    renderOptions(choices, choices.values().indexOf(shown(entries.fallback())), selector + " #Fallback", selector + " #FallbackOptions", id, open, commandBuilder, eventBuilder);
                }
                boolean anyOpen = picker != null && picker.startsWith(component + ":");
                commandBuilder.setObject(selector + ".Anchor", entriesAnchor(entries.rows().get().size(), entries.fallback() != null, anyOpen ? count : 0));
            }
            default -> {}
        }
    }

    private static <T> void renderOptions(@Nonnull Options<T> options, int chosen, @Nonnull String button, @Nonnull String list, @Nonnull String id, boolean open,
                                          @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        List<T> values = options.values();
        commandBuilder.set(button + " #Value.TextSpans", chosen < 0 ? Message.raw("") : optionLabel(options, values.get(chosen)))
                      .clear(list)
                      .set(list + ".Visible", open);
        if (!open) return;

        for (int index = 0; index < values.size(); index++) {
            String entry = list + "[" + index + "]";
            Message label = optionLabel(options, values.get(index));
            // Two labels, as a label's colour cannot follow its button's state
            commandBuilder.append(list, SettingsThemes.document(SettingsDocuments.CHOICE))
                          .set(entry + ".Disabled", index == chosen)
                          .set(entry + " #Label.TextSpans", label)
                          .set(entry + " #Label.Visible", index != chosen)
                          .set(entry + " #Chosen.TextSpans", label)
                          .set(entry + " #Chosen.Visible", index == chosen);
            // The option's position is its value on the wire, so any type round-trips as text
            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, entry, EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.PICK)
                                                                                     .append(ScreenEvent.KEY_TARGET, id)
                                                                                     .append(ScreenEvent.KEY_OPTION, String.valueOf(index)), false);
        }
    }

    @Nonnull
    private static <T> Message optionLabel(@Nonnull Options<T> options, @Nonnull T value) {
        String key = options.labelKey(value);
        return key == null ? Message.raw(String.valueOf(value)) : Message.translation(key);
    }

    /**
     * Holds the row of a checkbox in a button, whatever theme draws it, so a click beside the box counts too.
     */
    private static void appendSwitchRow(@Nonnull String selector, @Nonnull String position, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        commandBuilder.append(COMPONENTS, SWITCH_ROW);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, selector, EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.FLIP)
                                                                                             .append(ScreenEvent.KEY_INDEX, position), false);
    }

    private static void bindToggle(@Nonnull UIEventBuilder eventBuilder, @Nonnull String button, @Nonnull String id) {
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, button, EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.TOGGLE)
                                                                                         .append(ScreenEvent.KEY_TARGET, id), false);
    }

    @Nonnull
    private static String pickerId(int component, @Nonnull String slot) {
        return component + ":" + slot;
    }

    /**
     * Opens picker {@code id}, closing the one standing open, or closes it when it was the open one.
     * Only the two pickers are redrawn, so the page keeps its scroll and what the player typed.
     */
    private void toggle(@Nullable String id) {
        if (page == null || id == null) return;

        String previous = picker;
        picker = id.equals(previous) ? null : id;
        UICommandBuilder commandBuilder = new UICommandBuilder();
        UIEventBuilder eventBuilder = new UIEventBuilder();
        if (previous != null) redraw(previous, commandBuilder, eventBuilder);
        if (picker != null) redraw(picker, commandBuilder, eventBuilder);
        sendUpdate(commandBuilder, eventBuilder, false);
    }

    /**
     * The player chose option {@code option} of picker {@code id}: a dropdown's goes to the draft,
     * an add row's waits for Add, a fallback's is saved at once like the rest of its list.
     */
    private void pick(@Nullable String id, @Nullable String option) {
        if (page == null || id == null || option == null || !id.equals(picker)) return;

        picker = null;
        int colon = id.indexOf(':');
        int component = parse(id.substring(0, colon));
        String slot = id.substring(colon + 1);
        switch (slot) {
            case INPUT -> SettingsScreenEvents.change(page, granted(), component, null, null, option, draft);
            case CHOICE -> {
                int chosen = parse(option);
                if (chosen >= 0) addChoices.put(component, chosen);
            }
            case FALLBACK -> {
                boolean took;
                try {
                    took = SettingsScreenEvents.fallback(page, granted(), component, option, OpenSettings.get(), SettingsScreenEvents.layer(page, playerRef.getUuid()));
                } catch (IllegalArgumentException | SettingsStorageException e) {
                    took = false;
                }
                if (!took) playerRef.sendMessage(Message.translation("opensettings.screen.refused"));
                // Saved at once, and the notes of the rows may follow it
                rebuild();
                return;
            }
            default -> {}
        }

        UICommandBuilder commandBuilder = new UICommandBuilder();
        UIEventBuilder eventBuilder = new UIEventBuilder();
        redraw(id, commandBuilder, eventBuilder);
        renderActions(commandBuilder);
        sendUpdate(commandBuilder, eventBuilder, false);
    }

    private void redraw(@Nonnull String id, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        int colon = id.indexOf(':');
        if (colon > 0) renderPicker(parse(id.substring(0, colon)), id.substring(colon + 1), commandBuilder, eventBuilder);
    }

    private static void bindRow(@Nonnull UIEventBuilder eventBuilder, @Nonnull String button, @Nonnull String action, @Nonnull String position, @Nonnull String key) {
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, button, EventData.of(ScreenEvent.KEY_ACTION, action)
                                                                                         .append(ScreenEvent.KEY_INDEX, position)
                                                                                         .append(ScreenEvent.KEY_TARGET, key), false);
    }

    /**
     * Save and Cancel wait for a change, and are left out where changes apply at once; Reset waits for a saved value to clear.
     */
    private void renderActions(@Nonnull UICommandBuilder commandBuilder) {
        boolean resettable = page != null && (panelButtons.reset() != null || SettingsScreenEvents.resettable(page, playerRef.getUuid(), OpenSettings.get()));
        boolean drafted = page != null && SettingsScreenEvents.drafted(page);
        commandBuilder.set("#Save.Visible", drafted)
                      .set("#Cancel.Visible", drafted);
        commandBuilder.set("#Save.Disabled", draft.isEmpty())
                      .set("#Cancel.Disabled", draft.isEmpty())
                      .set("#Reset.Disabled", !resettable);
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
        return Message.translation(setting.labelKey());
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
        static final String KEY_DETAIL = "@Detail";
        static final String KEY_OPTION = "Option";

        static final String CLOSE = "close";
        static final String OPEN = "open";
        static final String FOLD = "fold";
        static final String CHANGE = "change";
        static final String FLIP = "flip";
        static final String SAVE = "save";
        static final String CANCEL = "cancel";
        static final String RESET = "reset";
        static final String PRESS = "press";
        static final String PANEL = "panel";
        static final String ADD = "add";
        static final String REMOVE = "remove";
        static final String RAISE = "raise";
        static final String LOWER = "lower";
        static final String TOGGLE = "toggle";
        static final String PICK = "pick";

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
                                                                          .append(new KeyedCodec<>(KEY_DETAIL, Codec.STRING), (event, value) -> event.detail = value, event -> event.detail)
                                                                          .documentation("Optional second text field for a panel button, absent by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>(KEY_OPTION, Codec.STRING), (event, value) -> event.option = value, event -> event.option)
                                                                          .add()
                                                                          .build();

        private String action;
        private String target;
        private String index;
        private Boolean flag;
        private Double number;
        private String text;
        private String detail;
        private String option;
    }
}
