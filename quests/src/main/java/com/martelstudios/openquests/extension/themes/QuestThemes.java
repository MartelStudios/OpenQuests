package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.extension.feedback.QuestBannerLook;
import com.martelstudios.openquests.extension.hud.HudDocuments;
import com.martelstudios.openquests.extension.journal.JournalDocuments;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The displays registered for the journal and the HUD, and the theme each is drawn with. Themes
 * are resolved on every call, so a pack reloaded while the server runs is drawn from its next draw.
 */
public final class QuestThemes {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final Object NONE = new Object();

    private final QuestThemeSettings settings;

    private final Map<String, JournalDisplay> journalDisplays = new ConcurrentHashMap<>();

    private final Map<String, HudDisplay> hudDisplays = new ConcurrentHashMap<>();

    // Bumped on each registration, so a resolution made before a display arrived is made again
    private final AtomicInteger hudRegistrations = new AtomicInteger();

    private final ThemeResolution<HudDisplay> hud;

    /**
     * @param settings the server's choice, already loaded
     */
    public QuestThemes(@Nonnull QuestThemeSettings settings) {
        this.settings = settings;
        this.hud = new ThemeResolution<>(this::hudKey, () -> {
            Theme theme = hudCatalog().resolve(settings.getHud());
            return new ThemeResolution.Resolved<>(theme, displayOf(theme, OpenQuestHudTheme.getAssetMap(), hudDisplays));
        });
    }

    /**
     * @return the Classic journal documents as a theme, for code drawing outside a themed screen.
     */
    @Nonnull
    public static Theme classicJournalTheme() {
        return new Theme(ThemeCatalog.DEFAULT, Map.of(), JournalDocuments.CLASSIC);
    }

    /**
     * @return the Classic tracker documents as a theme, for code drawing outside a themed screen.
     */
    @Nonnull
    public static Theme classicHudTheme() {
        return new Theme(ThemeCatalog.DEFAULT, Map.of(), HudDocuments.CLASSIC);
    }

    /**
     * Makes a journal display available to themes naming its id.
     */
    public void registerJournalDisplay(@Nonnull JournalDisplay display) {
        journalDisplays.put(display.getId(), display);
    }

    /**
     * Makes a HUD display available to themes naming its id.
     */
    public void registerHudDisplay(@Nonnull HudDisplay display) {
        hudDisplays.put(display.getId(), display);
        hudRegistrations.incrementAndGet();
    }

    /**
     * @return the server's choice, which the theme command changes.
     */
    @Nonnull
    public QuestThemeSettings getSettings() {
        return settings;
    }

    /**
     * @return the journal theme the server chose, or Classic when it cannot be drawn.
     */
    @Nonnull
    public Theme journalTheme() {
        return journalCatalog().resolve(settings.getJournal());
    }

    /**
     * @return the HUD theme the server chose, or Classic when it cannot be drawn.
     */
    @Nonnull
    public Theme hudTheme() {
        return hud.get().theme();
    }

    /**
     * @return the display the journal theme dresses.
     */
    @Nonnull
    public JournalDisplay journalDisplay() {
        return displayOf(journalTheme(), OpenQuestJournalTheme.getAssetMap(), journalDisplays);
    }

    /**
     * @return the banner of the HUD theme drawn now, empty when it has none or fell back to Classic.
     */
    @Nonnull
    public Optional<QuestBannerLook> hudBanner() {
        OpenQuestHudTheme theme = OpenQuestHudTheme.getAssetMap().getAsset(hudTheme().id());
        return Optional.ofNullable(theme == null ? null : theme.getBanner());
    }

    /**
     * @return the display the HUD theme dresses.
     */
    @Nonnull
    public HudDisplay hudDisplay() {
        return hud.get().display();
    }

    /**
     * @return the journal themes the server can switch to, sorted.
     */
    @Nonnull
    public List<String> availableJournalThemes() {
        return journalCatalog().available();
    }

    /**
     * @return the HUD themes the server can switch to, sorted.
     */
    @Nonnull
    public List<String> availableHudThemes() {
        return hudCatalog().available();
    }

    // A reloaded or removed asset is another object, so the key changes with the pack
    @Nonnull
    private List<Object> hudKey() {
        DefaultAssetMap<String, OpenQuestHudTheme> assets = OpenQuestHudTheme.getAssetMap();
        String id = settings.getHud();
        return List.of(id, Objects.requireNonNullElse(assets.getAsset(id), NONE),
                       Objects.requireNonNullElse(assets.getAsset(ThemeCatalog.DEFAULT), NONE), hudRegistrations.get());
    }

    @Nonnull
    private ThemeCatalog journalCatalog() {
        return catalog(journalDisplays.values().stream().collect(Collectors.toMap(JournalDisplay::getId,
                display -> new ThemeCatalog.DisplayContract(display.getId(), display.getContract(), display.getDocuments()))), OpenQuestJournalTheme.getAssetMap());
    }

    @Nonnull
    private ThemeCatalog hudCatalog() {
        return catalog(hudDisplays.values().stream().collect(Collectors.toMap(HudDisplay::getId,
                display -> new ThemeCatalog.DisplayContract(display.getId(), display.getContract(), display.getDocuments()))), OpenQuestHudTheme.getAssetMap());
    }

    @Nonnull
    private static <T extends OpenQuestTheme<T>> ThemeCatalog catalog(@Nonnull Map<String, ThemeCatalog.DisplayContract> displays, @Nonnull DefaultAssetMap<String, T> assets) {
        Supplier<List<ThemeDeclaration>> all = () -> assets.getAssetMap().values().stream().map(OpenQuestTheme::toDeclaration).toList();
        return ThemeCatalog.shared(displays, id -> {
            T theme = assets.getAsset(id);
            return theme == null ? null : theme.toDeclaration();
        }, all, message -> LOGGER.atWarning().log(message));
    }

    @Nonnull
    private static <D, T extends OpenQuestTheme<T>> D displayOf(@Nonnull Theme theme, @Nonnull DefaultAssetMap<String, T> assets, @Nonnull Map<String, D> displays) {
        T declared = assets.getAsset(theme.id());
        D display = declared == null ? null : displays.get(declared.toDeclaration().display());
        if (display == null) display = displays.get(ThemeCatalog.DEFAULT);
        if (display == null) throw new IllegalStateException("The Classic display is not registered");
        return display;
    }
}
