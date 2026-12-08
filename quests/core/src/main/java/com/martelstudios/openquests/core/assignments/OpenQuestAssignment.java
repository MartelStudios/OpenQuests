package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.codec.ContainedAssetCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.assignments.pick.AllPick;
import com.martelstudios.openquests.core.assignments.pick.AssignmentPick;
import com.martelstudios.openquests.core.assignments.policy.AssignmentPolicy;
import com.martelstudios.openquests.core.assignments.scope.AssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.ChainAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.PlayerAssignmentScope;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OnDemandSource;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.utils.V5Fields;
import org.bson.BsonDocument;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Who is handed which quests, and when: a {@code Source} says where occasions come from, a
 * {@code Scope} who it is for, a {@code Policy} whether it hands the quest out again. Kept apart
 * from the quests, which describe what is asked and nothing of who plays it.
 */
public class OpenQuestAssignment implements JsonAssetWithMap<String, DefaultAssetMap<String, OpenQuestAssignment>> {

    private static final String[] NO_QUESTS = new String[0];

    private static final OnDemandSource ON_DEMAND = new OnDemandSource();

    public static final AssetBuilderCodec<String, OpenQuestAssignment> CODEC = AssetBuilderCodec.builder(OpenQuestAssignment.class, OpenQuestAssignment::new, Codec.STRING, (assignment, id) -> assignment.id = id, assignment -> assignment.id, (assignment, data) -> assignment.data = data, assignment -> assignment.data)
                                                                                                .append(new KeyedCodec<>("Trigger", Codec.BSON_DOCUMENT), (assignment, trigger, info) -> assignment.v5Trigger = refuseAsV5(trigger, info), (assignment, info) -> assignment.v5Trigger)
                                                                                                .addValidator(V5Fields.movedInV6("Trigger is now Source"))
                                                                                                .documentation("Removed in v6: write Source.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("Repeat", Codec.BSON_DOCUMENT), (assignment, repeat, info) -> assignment.v5Repeat = refuseAsV5(repeat, info), (assignment, info) -> assignment.v5Repeat)
                                                                                                .addValidator(V5Fields.movedInV6("Repeat is now Policy"))
                                                                                                .documentation("Removed in v6: write Policy.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("Source", AssignmentSource.CODEC), (assignment, source) -> assignment.source = source, assignment -> assignment.source)
                                                                                                .documentation("Event or schedule the occasions to offer the quests come from; required in an assignment file, OnDemand when left out of one written where it is used.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("Scope", AssignmentScope.CODEC), (assignment, scope) -> assignment.scope = scope, assignment -> assignment.scope)
                                                                                                .documentation("Recipients who receive or share each quest, defaulting to Player.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("Policy", AssignmentPolicy.CODEC), (assignment, policy) -> assignment.policy = policy, assignment -> assignment.policy)
                                                                                                .documentation("Rule for handing out a quest again, defaulting to once per occasion, stacking, uncapped.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("Pick", AssignmentPick.CODEC), (assignment, pick) -> { if (pick != null) assignment.pick = pick; }, assignment -> assignment.pick)
                                                                                                .documentation("Which listed quests one occasion hands out: All (default) or One drawn by weight.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("Chance", Codec.DOUBLE), (assignment, chance) -> { if (chance != null) assignment.chance = chance; }, assignment -> assignment.chance == 1 ? null : Double.valueOf(assignment.chance))
                                                                                                .documentation("Chance from 0 to 1 that one occasion hands anything out, rolled once per holder, 1 by default.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("Line", new EnumCodec<>(Line.class)), (assignment, line) -> { if (line != null) assignment.line = line; }, assignment -> assignment.line == Line.NEW ? null : assignment.line)
                                                                                                .documentation("Whether each quest opens a line of its own (New, default) or continues the chain of the quest the occasion follows.")
                                                                                                .add()
                                                                                                .append(new KeyedCodec<>("QuestAssetIds", new ArrayCodec<>(Codec.STRING, String[]::new)), (assignment, ids) -> assignment.questAssetIds = ids, assignment -> assignment.questAssetIds)
                                                                                                .addValidator(Validators.nonEmptyArray())
                                                                                                // Late: an assignment written in a dialogue loads before the quests it names
                                                                                                .addValidatorLate(() -> OpenQuestAsset.VALIDATOR_CACHE.getArrayValidator().late())
                                                                                                .documentation("Quest asset IDs offered by this assignment, empty by default.")
                                                                                                .add()
                                                                                                .validator((assignment, results) -> {
                                                                                                    String error = assignment.findInconsistency();
                                                                                                    if (error != null) results.fail(error);
                                                                                                })
                                                                                                .documentation("Defines when, to whom, and how often quests are handed out.")
                                                                                                .build();

    /**
     * An assignment named by id, or written where it is used. A written one takes the id of its
     * place in the containing asset ({@code *Quest_Rewards_0_Assignment}), which a reload keeps
     * and moving it in a list changes, its records starting over.
     */
    public static final Codec<String> CONTAINED_CODEC = new ContainedAssetCodec<>(OpenQuestAssignment.class, CODEC);

    protected String id;
    protected AssetExtraInfo.Data data;
    protected AssignmentSource source;

    @Nonnull
    protected AssignmentScope scope = new PlayerAssignmentScope();

    @Nonnull
    protected AssignmentPolicy policy = new AssignmentPolicy();

    @Nonnull
    protected AssignmentPick pick = new AllPick();

    protected double chance = 1;

    @Nonnull
    protected Line line = Line.NEW;

    @Nonnull
    protected String[] questAssetIds = NO_QUESTS;

    private static final Set<String> REFUSED_AS_V5 = ConcurrentHashMap.newKeySet();

    private BsonDocument v5Trigger;
    private BsonDocument v5Repeat;

    protected OpenQuestAssignment() {}

    @Override
    public String getId() {
        return id;
    }

    /**
     * @return where the occasions to hand the quests out come from, on demand when unwritten.
     */
    @Nonnull
    public AssignmentSource getSource() {
        return source == null ? ON_DEMAND : source;
    }

    /**
     * @return whether it is written inside another asset, an item, an answer or a reward.
     */
    public boolean isInline() {
        return data != null && data.getContainerData() != null;
    }

    /**
     * @return whether an assignment file names no source, as a v5 one read without its
     * {@code Trigger} does.
     */
    public boolean isSourceMissing() {
        return source == null && !isInline();
    }

    /**
     * @return who the quests are handed to, a quest of their own for the player when unwritten.
     */
    @Nonnull
    public AssignmentScope getScope() {
        return scope;
    }

    /**
     * @return whether the quests are handed out again, once per occasion when unwritten.
     */
    @Nonnull
    public AssignmentPolicy getPolicy() {
        return policy;
    }

    /**
     * @return which of the listed quests one occasion hands out, all of them when unwritten.
     */
    @Nonnull
    public AssignmentPick getPick() {
        return pick;
    }

    /**
     * @return the chance, from 0 to 1, that one occasion hands anything out to a holder.
     */
    public double getChance() {
        return chance;
    }

    /**
     * @return whether each quest opens its own line or continues the parent's chain, a new line
     * when unwritten.
     */
    @Nonnull
    public Line getLine() {
        return line;
    }

    /**
     * Every listed quest with a sure chance draws nothing, so it keeps no draw record either.
     */
    public boolean draws() {
        return pick.drawsOne() || chance < 1;
    }

    /**
     * @return the ids of the quest assets handed out, in the order written.
     */
    @Nonnull
    public String[] getQuestAssetIds() {
        return questAssetIds;
    }

    /**
     * The combinations that cannot mean anything, refused as the asset loads rather than doing
     * nothing in game with no word as to why.
     *
     * @return what is wrong with this assignment, {@code null} when nothing is.
     */
    @Nullable
    String findInconsistency() {
        if (isSourceMissing()) return "Source is required in an assignment file: only one written where it is used may leave it out, meaning OnDemand";

        AssignmentSource source = getSource();
        String error = source.findInconsistency();
        if (error == null) error = scope.findInconsistency(source);
        if (error == null) error = policy.findInconsistency();
        if (error == null && !(chance >= 0 && chance <= 1)) error = "Chance must be between 0 and 1";
        if (error == null) error = pick.findInconsistency(questAssetIds);
        if (error == null && line == Line.CONTINUE) error = findContinuationInconsistency();
        if (error == null && line != Line.CONTINUE && scope instanceof ChainAssignmentScope) error = "The Chain scope needs Line Continue: only a follow-up has a chain to share";
        return error;
    }

    /**
     * The line belongs to the assignment that opened it, so only that one says what to do while
     * it runs.
     */
    @Nullable
    private String findContinuationInconsistency() {
        if (!(scope instanceof PlayerAssignmentScope || scope instanceof ChainAssignmentScope)) return "Line Continue needs the Player or the Chain scope";
        if (policy.isWhileRunningWritten()) return "Line Continue cannot set WhileRunning: the assignment that opened the chain does";
        return null;
    }

    /**
     * @return the ids of the assignments refused for a v5 field, which never reach the store: the
     * save migration needs them to know their saved keys cannot be mapped yet.
     */
    @Nonnull
    public static Set<String> refusedAsV5() {
        return Set.copyOf(REFUSED_AS_V5);
    }

    @Nullable
    private static BsonDocument refuseAsV5(@Nullable BsonDocument field, @Nonnull ExtraInfo info) {
        if (field != null && info instanceof AssetExtraInfo<?> asset && asset.getKey() != null) REFUSED_AS_V5.add(asset.getKey().toString());
        return field;
    }

    /**
     * @return the store every pack's assignments are loaded into, wherever their files sit.
     */
    public static AssetStore<String, OpenQuestAssignment, DefaultAssetMap<String, OpenQuestAssignment>> getAssetStore() {
        return AssetRegistry.getAssetStore(OpenQuestAssignment.class);
    }

    /**
     * @return the loaded assignments, by id.
     */
    public static DefaultAssetMap<String, OpenQuestAssignment> getAssetMap() {
        return getAssetStore().getAssetMap();
    }

    /**
     * @return the loaded assignment of that id, {@code null} when none is or no store is registered.
     */
    @Nullable
    public static OpenQuestAssignment getAsset(@Nullable String id) {
        var store = getAssetStore();
        return store == null || id == null ? null : store.getAssetMap().getAsset(id);
    }
}
