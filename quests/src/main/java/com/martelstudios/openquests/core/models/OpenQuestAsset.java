package com.martelstudios.openquests.core.models;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetKeyValidator;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetCodecMapCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.ValidatorCache;
import com.hypixel.hytale.server.core.asset.common.CommonAssetValidator;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.rewards.QuestReward;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;

/**
 * Defines the generic quest template configuration. Extend it to create new quest types or to add new serialized data.
 * Do not use it to declare runtime data. Look at {@link AbstractQuestProgression} for runtime data declaration.
 */
public abstract class OpenQuestAsset implements JsonAssetWithMap<String, DefaultAssetMap<String, OpenQuestAsset>> {
    public static final ValidatorCache<String> VALIDATOR_CACHE = new ValidatorCache<>(new AssetKeyValidator<>(OpenQuestAsset::getAssetStore));

    /**
     * Any icon any pack ships under {@code Common/Icons}, which is also what the asset editor's
     * file picker offers. A UI asset, so an icon shipped only as {@code @2x} passes too.
     */
    public static final CommonAssetValidator ICON_VALIDATOR = new CommonAssetValidator("png", true, "Icons");

    public static final AssetCodecMapCodec<String, OpenQuestAsset> CODEC = new AssetCodecMapCodec<>(Codec.STRING, (asset, value) -> asset.id = value, asset -> asset.id, (asset, value) -> asset.data = value, asset -> asset.data);

    /**
     * Serializes the fields shared by every quest asset; concrete codecs chain from this.
     */
    public static final BuilderCodec<OpenQuestAsset> BASE_CODEC = BuilderCodec.abstractBuilder(OpenQuestAsset.class)
                                                                          .append(new KeyedCodec<>("TitleKey", Codec.STRING), (asset, key) -> asset.titleKey = key, asset -> asset.titleKey)
                                                                          .documentation("Translation key for the quest title, with a generated title by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("DescriptionKey", Codec.STRING), (asset, key) -> asset.descriptionKey = key, asset -> asset.descriptionKey)
                                                                          .documentation("Translation key for the full quest description, omitted by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("ShortDescriptionKey", Codec.STRING), (asset, key) -> asset.shortDescriptionKey = key, asset -> asset.shortDescriptionKey)
                                                                          .documentation("Translation key for the brief objective shown under the title in the tracker, omitted by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("StopOnComplete", Codec.BOOLEAN), (asset, value) -> asset.stopOnComplete = value, asset -> Boolean.valueOf(asset.stopOnComplete))
                                                                          .documentation("Stops the quest from updating after it ends, true by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("PersistProgression", Codec.BOOLEAN), (asset, value) -> asset.persistProgression = value, asset -> Boolean.valueOf(asset.persistProgression))
                                                                          .documentation("Saves quest progress across restarts, true by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("PersistHistory", Codec.BOOLEAN), (asset, value) -> asset.persistHistory = value, asset -> Boolean.valueOf(asset.persistHistory))
                                                                          .documentation("Keeps ended quests in the player's history, true by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("CanBeAbandoned", Codec.BOOLEAN), (asset, value) -> asset.canBeAbandoned = value, asset -> Boolean.valueOf(asset.canBeAbandoned))
                                                                          .documentation("Lets players abandon the quest, true by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("AutoTrack", Codec.BOOLEAN), (asset, value) -> asset.autoTrack = value, asset -> Boolean.valueOf(asset.autoTrack))
                                                                          .documentation("Tracks the quest automatically when assigned, false by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("SuccessfulRewards", new ArrayCodec<>(QuestReward.CODEC, QuestReward[]::new)), (asset, rewards) -> asset.successfulRewards = rewards, asset -> asset.successfulRewards)
                                                                          .documentation("Rewards offered when the quest succeeds, empty by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("FailedRewards", new ArrayCodec<>(QuestReward.CODEC, QuestReward[]::new)), (asset, rewards) -> asset.failedRewards = rewards, asset -> asset.failedRewards)
                                                                          .documentation("Rewards offered when the quest fails, empty by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("AbandonedRewards", new ArrayCodec<>(QuestReward.CODEC, QuestReward[]::new)), (asset, rewards) -> asset.abandonedRewards = rewards, asset -> asset.abandonedRewards)
                                                                          .documentation("Rewards offered when the quest is abandoned, empty by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("Visibility", QuestVisibility.CODEC), (asset, visibility) -> asset.visibility = visibility, asset -> asset.visibility)
                                                                          .documentation("Controls when the quest appears in the journal and tracker, defaulting to Always.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("Secret", QuestSecret.CODEC), (asset, secret) -> asset.secret = secret, asset -> asset.secret)
                                                                          .documentation("Shows the quest as a question mark until a given moment, omitted by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("AnnounceOutcome", Codec.BOOLEAN), (asset, value) -> asset.announceOutcome = value, asset -> Boolean.valueOf(asset.announceOutcome))
                                                                          .documentation("Shows and sounds the outcome when the quest ends, true by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("SuccessfulSound", Codec.STRING), (asset, sound) -> asset.successfulSound = sound, asset -> asset.successfulSound)
                                                                          .documentation("Sound event for success, using the server default when omitted and playing nothing when empty.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("FailedSound", Codec.STRING), (asset, sound) -> asset.failedSound = sound, asset -> asset.failedSound)
                                                                          .documentation("Sound event for failure, using the server default when omitted and playing nothing when empty.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("AbandonedSound", Codec.STRING), (asset, sound) -> asset.abandonedSound = sound, asset -> asset.abandonedSound)
                                                                          .documentation("Sound event for abandonment, using the server default when omitted and playing nothing when empty.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("Constraints", new ArrayCodec<>(QuestConstraint.CODEC, QuestConstraint[]::new)), (asset, constraints) -> asset.constraints = constraints, asset -> asset.constraints)
                                                                          .documentation("Rules governing assignment, progress, or expiration, empty by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("Categories", new ArrayCodec<>(Codec.STRING, String[]::new)), (asset, categories) -> asset.categories = categories, asset -> asset.categories)
                                                                          .addValidator(OpenQuestCategory.VALIDATOR_CACHE.getArrayValidator())
                                                                          .documentation("Category asset IDs displayed in the listed order, empty by default.")
                                                                          .add()
                                                                          .append(new KeyedCodec<>("Icon", Codec.STRING), (asset, icon) -> asset.icon = icon, asset -> asset.icon)
                                                                          .addValidator(ICON_VALIDATOR)
                                                                          .documentation("Image path under Common/Icons for the chapter graph, with a book shown by default unless the chapter entry supplies its own image.")
                                                                          .add()
                                                                          .documentation("Defines the presentation, lifecycle, and outcomes shared by quest assets.")
                                                                          .build();


    private static final QuestReward[] NO_REWARDS = new QuestReward[0];

    private static final QuestConstraint[] NO_CONSTRAINTS = new QuestConstraint[0];

    private static final String[] NO_CATEGORIES = new String[0];

    protected String id;
    protected AssetExtraInfo.Data data;
    protected String titleKey;
    protected String descriptionKey;
    protected String shortDescriptionKey;
    protected boolean stopOnComplete = true;
    protected boolean persistProgression = true;
    protected boolean persistHistory = true;
    protected boolean canBeAbandoned = true;
    protected boolean autoTrack;
    protected QuestReward[] successfulRewards = NO_REWARDS;
    protected QuestReward[] failedRewards = NO_REWARDS;
    protected QuestReward[] abandonedRewards = NO_REWARDS;

    protected QuestVisibility visibility = QuestVisibility.ALWAYS;

    @Nullable
    private transient QuestVisibility resolvedVisibility;

    @Nullable
    protected QuestSecret secret;

    @Nullable
    protected String icon;
    protected boolean announceOutcome = true;

    /**
     * Sound events overriding what an outcome sounds like, {@code null} for the one the server
     * plays by default and empty for none at all.
     */
    @Nullable
    protected String successfulSound;
    @Nullable
    protected String failedSound;
    @Nullable
    protected String abandonedSound;

    protected QuestConstraint[] constraints = NO_CONSTRAINTS;
    protected String[] categories = NO_CATEGORIES;

    protected OpenQuestAsset() {}

    @Override
    public String getId() {
        return id;
    }

    /**
     * @return the translation key of the title, or {@code null} when the asset leaves the type to
     * name itself.
     */
    @Nullable
    public String getTitleKey() {
        return titleKey;
    }

    @Nullable
    public String getDescriptionKey() {
        return descriptionKey;
    }

    /**
     * @return the translation key of the line saying concretely what to do, or {@code null} when the
     * asset leaves it to the type. The description is then free to tell the story.
     */
    @Nullable
    public String getShortDescriptionKey() {
        return shortDescriptionKey;
    }

    /**
     * Tags are how an asset says something no field covers, and they carry down from a parent asset.
     *
     * @return {@code true} if this asset declares the tag, whatever values it holds.
     */
    public boolean hasTag(@Nonnull String tag) {
        if (data == null) return false;

        Map<String, String[]> tags = data.getRawTags();
        return tags != null && tags.containsKey(tag);
    }

    /**
     * @return the names of the tags the asset declares, empty without any.
     */
    @Nonnull
    public Set<String> getTagNames() {
        Map<String, String[]> tags = data == null ? null : data.getRawTags();
        return tags == null ? Set.of() : tags.keySet();
    }

    /**
     * @return the values written on a tag, empty when the asset declares it without any, and
     * {@code null} when it does not declare it at all. "Declared, deliberately empty" is
     * something a bare tag cannot say, and it is what silences what a value would have named.
     */
    @Nullable
    public String[] getTagValues(@Nonnull String tag) {
        if (data == null) return null;

        Map<String, String[]> tags = data.getRawTags();
        return tags == null ? null : tags.get(tag);
    }

    /**
     * @return {@code false} to keep the quest running once it completed, so its state stays
     * readable and can still change. Every outcome it reaches is paid, which is how a repeatable
     * quest is written; the history keeps the last outcome, filed under the quest own id.
     */
    public boolean isStopOnComplete() {
        return stopOnComplete;
    }

    /**
     * @return {@code false} to keep this quest's progression in memory only, so a restart forgets it.
     */
    public boolean isPersistProgression() {
        return persistProgression;
    }

    /**
     * @return {@code false} to leave no trace once the quest completed. AutoClaim must be enabled to allow rewards.
     * Failed rewards cannot be retried on reconnection, so rewards requiring online players will be lost for offline players.
     */
    public boolean isPersistHistory() {
        return persistHistory;
    }

    /**
     * @return {@code false} to refuse a player giving this quest up. Written on a step of a
     * chain, which abandoned on its own would leave the group asking for something that can
     * no longer be finished: the chain is what the player gives up, not one of its parts.
     */
    public boolean canBeAbandoned() {
        return canBeAbandoned;
    }

    /**
     * @return {@code true} to track every quest made from this asset from the moment it is handed
     * out. What the player does with it afterwards is written on the quest, not here.
     */
    public boolean isAutoTrack() {
        return autoTrack;
    }

    /**
     * @return the rewards matching a terminal state, empty for a quest still in progress.
     */
    @Nonnull
    public QuestReward[] getRewards(@Nonnull QuestState state) {
        return switch (state) {
            case SUCCESSFUL -> successfulRewards;
            case FAILED -> failedRewards;
            case ABANDONED -> abandonedRewards;
            default -> NO_REWARDS;
        };
    }

    /**
     * @return {@code true} if reaching that state grants anything at all.
     */
    public boolean hasRewards(@Nonnull QuestState state) {
        return getRewards(state).length > 0;
    }

    /**
     * @return when this quest is worth putting in front of the player. Never {@code null}: an
     * asset saying nothing is listed like any other.
     */
    @Nonnull
    public QuestVisibility getVisibility() {
        // Resolved once: a visibility may borrow from the asset, such as the dates of its Period constraint
        if (resolvedVisibility == null) resolvedVisibility = visibility.forAsset(this);
        return resolvedVisibility;
    }

    /**
     * @return what keeps this quest a question mark once listed, or {@code null} for one read as it is.
     */
    @Nullable
    public QuestSecret getSecret() {
        return secret;
    }

    /**
     * @return the icon a chapter's graph draws the quest as, a path under {@code Common/}, or
     * {@code null} for the plain mark of its state.
     */
    @Nullable
    public String getIcon() {
        return icon;
    }

    /**
     * @return {@code false} to let this quest end without saying so. Separate from whether the
     * quest is shown anywhere: one is about the moment it ends, the other about the lists it
     * belongs on, and a quest kept off both still deserves its fanfare.
     */
    public boolean isAnnounceOutcome() {
        return announceOutcome;
    }

    /**
     * @return the sound event this outcome is to play, {@code null} to leave the choice to the
     * server, and empty to ask for silence, which no absent field could say.
     */
    @Nullable
    public String getSound(@Nonnull QuestState state) {
        return switch (state) {
            case SUCCESSFUL -> successfulSound;
            case FAILED -> failedSound;
            case ABANDONED -> abandonedSound;
            default -> null;
        };
    }

    /**
     * @return the rules laid on every quest made from this asset, on top of what its type asks
     * for. Empty for none, never {@code null}.
     */
    @Nonnull
    public QuestConstraint[] getConstraints() {
        return constraints;
    }

    /**
     * @return the ids of the {@link OpenQuestCategory categories} this quest is filed under, in the
     * order the journal shows them. Empty for none, never {@code null}.
     */
    @Nonnull
    public String[] getCategories() {
        return categories;
    }

    /**
     * @return whether everything a quest made from this asset needs is loaded, a step removed
     * while the server runs included. One that is not is never handed out.
     */
    public boolean isComplete() {
        return true;
    }

    /**
     * @return a builder for one quest made from this asset, whose parameters it may override for
     * that quest alone.
     */
    @Nonnull
    public abstract AbstractQuestProgression.Builder<?, ?> builder();

    /**
     * @return a quest made from this asset, nothing overridden.
     */
    @Nonnull
    public final AbstractQuestProgression<?> create() {
        return builder().build();
    }

    public static AssetStore<String, OpenQuestAsset, DefaultAssetMap<String, OpenQuestAsset>> getAssetStore() {
        return AssetRegistry.getAssetStore(OpenQuestAsset.class);
    }

    public static DefaultAssetMap<String, OpenQuestAsset> getAssetMap() {
        return getAssetStore().getAssetMap();
    }

    /**
     * @return the asset under that id, {@code null} if there is none or no store is registered yet.
     */
    public static OpenQuestAsset getAsset(String assetId) {
        var store = getAssetStore();
        return store == null ? null : store.getAssetMap().getAsset(assetId);
    }
}
