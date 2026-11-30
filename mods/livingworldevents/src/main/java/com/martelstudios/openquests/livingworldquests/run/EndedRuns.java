package com.martelstudios.openquests.livingworldquests.run;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.util.BsonUtil;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Remembers how recent runs ended, so a participant offline at the end is settled on return. */
public final class EndedRuns {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    // Past this, a returning participant's run quest fails as if the result were unknown.
    static final Duration RETENTION = Duration.ofDays(30);

    @Nullable
    private final Path file;
    private final Clock clock;
    private final Map<RunIdentity, Entry> runs = new LinkedHashMap<>();

    /** Keeps records in memory only when {@code file} is null. */
    public EndedRuns(@Nullable Path file, Clock clock) {
        this.file = file;
        this.clock = clock;
    }

    /** Reads the records a previous server session left. */
    public synchronized void load() {
        if (file == null || !Files.exists(file)) return;

        try {
            var stored = RawJsonReader.readSync(file, Stored.CODEC, LOGGER);
            if (stored == null || stored.runs == null) return;
            for (var entry : stored.runs) runs.put(entry.identity(), entry);
        } catch (IOException | RuntimeException failure) {
            LOGGER.atWarning().withCause(failure).log("Failed to read %s, offline participants settle as unknown", file);
        }
    }

    /** Records an ending and writes the records out, dropping those past retention. */
    public synchronized void record(RunOutcome outcome) {
        long now = clock.millis();
        runs.values().removeIf(entry -> now - entry.endedAt > RETENTION.toMillis());
        var entry = Entry.of(outcome, now);
        runs.put(entry.identity(), entry);
        write();
    }

    /** Returns the recorded ending of a run, empty for one never recorded or past retention. */
    public synchronized Optional<RunOutcome> find(RunIdentity run) {
        return Optional.ofNullable(runs.get(run))
            .filter(entry -> clock.millis() - entry.endedAt <= RETENTION.toMillis())
            .map(Entry::outcome);
    }

    private void write() {
        if (file == null) return;

        try {
            Files.createDirectories(file.getParent());
            var stored = new Stored();
            stored.runs = runs.values().toArray(Entry[]::new);
            BsonUtil.writeSync(file, Stored.CODEC, stored, LOGGER);
        } catch (IOException | RuntimeException failure) {
            LOGGER.atWarning().withCause(failure).log("Failed to write %s, records last until the server stops", file);
        }
    }

    private static final class Stored {
        static final BuilderCodec<Stored> CODEC = BuilderCodec.builder(Stored.class, Stored::new)
            .append(new KeyedCodec<>("Runs", new ArrayCodec<>(Entry.CODEC, Entry[]::new)),
                (stored, runs) -> stored.runs = runs, stored -> stored.runs)
            .add()
            .build();

        @Nullable
        Entry[] runs;
    }

    private static final class Entry {
        static final BuilderCodec<Entry> CODEC = BuilderCodec.builder(Entry.class, Entry::new)
            .append(new KeyedCodec<>("World", Codec.STRING), (entry, value) -> entry.world = value, entry -> entry.world).add()
            .append(new KeyedCodec<>("Token", Codec.LONG), (entry, value) -> entry.token = value, entry -> entry.token).add()
            .append(new KeyedCodec<>("Event", Codec.STRING), (entry, value) -> entry.event = value, entry -> entry.event).add()
            .append(new KeyedCodec<>("EventName", Codec.STRING), (entry, value) -> entry.eventName = value, entry -> entry.eventName).add()
            .append(new KeyedCodec<>("Participants", Codec.STRING_ARRAY),
                (entry, value) -> entry.participants = value, entry -> entry.participants).add()
            .append(new KeyedCodec<>("Ending", Codec.STRING), (entry, value) -> entry.ending = value, entry -> entry.ending).add()
            .append(new KeyedCodec<>("Reason", Codec.STRING), (entry, value) -> entry.reason = value, entry -> entry.reason).add()
            .append(new KeyedCodec<>("Result", Codec.STRING), (entry, value) -> entry.result = value, entry -> entry.result).add()
            .append(new KeyedCodec<>("Stage", Codec.INTEGER), (entry, value) -> entry.stage = value, entry -> entry.stage).add()
            .append(new KeyedCodec<>("EndedAt", Codec.LONG), (entry, value) -> entry.endedAt = value, entry -> entry.endedAt).add()
            .build();

        String world = "";
        long token;
        String event = "";
        String eventName = "";
        String[] participants = new String[0];
        @Nullable
        String ending;
        String reason = "";
        @Nullable
        String result;
        int stage;
        long endedAt;

        static Entry of(RunOutcome outcome, long endedAt) {
            var run = outcome.run();
            var entry = new Entry();
            entry.world = run.world();
            entry.token = run.token();
            entry.event = run.eventId();
            entry.eventName = run.eventName();
            entry.participants = run.participants().stream().map(UUID::toString).toArray(String[]::new);
            entry.ending = outcome.ending().map(Enum::name).orElse(null);
            entry.reason = outcome.reason();
            entry.result = outcome.result();
            entry.stage = outcome.stage();
            entry.endedAt = endedAt;
            return entry;
        }

        RunIdentity identity() {
            return new RunIdentity(world, token);
        }

        // Final credit reads only the event, participants, ending, result and stage.
        RunOutcome outcome() {
            List<UUID> players = Arrays.stream(participants).map(UUID::fromString).toList();
            var run = new RunSnapshot(world, event, eventName, token, "ended", 0, null, players, Map.of(), result);
            Optional<RunEnding> parsed = Arrays.stream(RunEnding.values()).filter(value -> value.name().equals(ending)).findFirst();
            return new RunOutcome(run, parsed, reason, result, stage);
        }
    }
}
