package com.martelstudios.openquests.core.persistence.migration;

import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import org.bson.BsonDocument;
import org.bson.BsonString;
import org.bson.BsonValue;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * The one-time rewrite of v5 saved occasion keys, run at the first v6 start. Removed in v7, which
 * then requires upgrading through v6 first.
 */
public final class V6Migration {

    private V6Migration() {}

    /**
     * Runs after the assets load: mapping {@code once} needs each assignment's source type. Refuses
     * while a pack is still v5, whose keys would stay {@code once} and hand everything out again.
     * A v5 asset refused at load is not in {@code assignments}, so its id comes in {@code refusedAsV5}.
     */
    public static void run(@Nonnull QuestStorage storage, @Nonnull Collection<OpenQuestAssignment> assignments, @Nonnull Set<String> refusedAsV5) {
        Map<String, String> sourceTypes = new HashMap<>();
        Set<String> v5 = new TreeSet<>(refusedAsV5);
        for (OpenQuestAssignment assignment : assignments) {
            if (assignment.isSourceMissing()) v5.add(assignment.getId());
            else sourceTypes.put(assignment.getId(), sourceTypeOf(assignment.getSource()));
        }
        if (!v5.isEmpty()) {
            throw new IllegalStateException("Assignments " + v5 + " have no Source: convert their packs with tools/migrate-v6/migrate-v6.mjs or by hand (see docs/migration-v6.md) before the first v6 start");
        }
        storage.migrateOccasionKeys(new V6OccasionKeys(id -> Optional.ofNullable(sourceTypes.get(id))));
    }

    /** The {@code Type} a source is registered under, which {@link V6OccasionKeys} matches on. */
    static String sourceTypeOf(@Nonnull AssignmentSource source) {
        return AssignmentSource.CODEC.getIdFor(source.getClass());
    }

    /**
     * Rewrites the records of a stored {@code {"Assignments": {assignment: {quest: record}}}}, as both
     * shared assignment files and player records hold them, telling whether any changed.
     */
    public static boolean rewriteAssignments(@Nonnull BsonDocument document, @Nonnull V6OccasionKeys keys) {
        boolean changed = false;
        for (Map.Entry<String, BsonValue> byAssignment : document.getDocument("Assignments", new BsonDocument()).entrySet()) {
            for (BsonValue value : byAssignment.getValue().asDocument().values()) {
                BsonDocument record = value.asDocument();
                if (!record.isString("Occasion")) continue;

                String occasion = record.getString("Occasion").getValue();
                String next = keys.rewrite(byAssignment.getKey(), occasion);
                if (next.equals(occasion)) continue;
                record.put("Occasion", new BsonString(next));
                changed = true;
            }
        }
        return changed;
    }

    /** Rewrites the origin of a stored quest record ({@code {"Quest": {"Origin": ...}}}), telling whether it changed. */
    public static boolean rewriteOrigin(@Nonnull BsonDocument record, @Nonnull V6OccasionKeys keys) {
        BsonDocument quest = record.getDocument("Quest", null);
        BsonDocument origin = quest == null ? null : quest.getDocument("Origin", null);
        if (origin == null || !origin.isString("Assignment") || !origin.isString("Occasion")) return false;

        String occasion = origin.getString("Occasion").getValue();
        String next = keys.rewrite(origin.getString("Assignment").getValue(), occasion);
        if (next.equals(occasion)) return false;

        origin.put("Occasion", new BsonString(next));
        return true;
    }
}
