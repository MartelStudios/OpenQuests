package com.martelstudios.openquests.livingworldquests.run;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunEndSettlementTest {

    private final RunSnapshot run = new RunSnapshot("world", "test", "Test", 42, "running", 0,
        null, List.of(), Map.of(), null);
    private final RunOutcome outcome = new RunOutcome(run, Optional.of(RunEnding.DAWN), "DAWN", null, 0);

    @Test
    void finalCreditOnEveryPlayerThreadPrecedesClosing() {
        var settlement = new RunEndSettlement();
        var firstPlayer = new CompletableFuture<Void>();
        var secondPlayer = new CompletableFuture<Void>();
        var closed = new ArrayList<RunOutcome>();
        settlement.subscribe((RunEndCreditListener) (moment, within) -> firstPlayer);
        settlement.subscribe((RunEndCreditListener) (moment, within) -> secondPlayer);
        settlement.subscribe((RunCloseListener) closed::add);

        settlement.onEnded(outcome);
        firstPlayer.complete(null);
        assertTrue(settlement.isSettling(run.identity()));
        assertTrue(closed.isEmpty());

        secondPlayer.complete(null);
        assertEquals(List.of(outcome), closed);
        assertFalse(settlement.isSettling(run.identity()));
    }

    @Test
    void failedCreditStillClosesTheRun() {
        var settlement = new RunEndSettlement();
        var closed = new ArrayList<RunOutcome>();
        settlement.subscribe((RunEndCreditListener) (moment, within) -> CompletableFuture.failedFuture(new IllegalStateException("Test credit failure")));
        settlement.subscribe((RunCloseListener) closed::add);

        settlement.onEnded(outcome);

        assertEquals(List.of(outcome), closed);
    }

    @Test
    void secondEndWhileSettlingIsIgnored() {
        var settlement = new RunEndSettlement();
        var pending = new CompletableFuture<Void>();
        var closed = new ArrayList<RunOutcome>();
        settlement.subscribe((RunEndCreditListener) (moment, within) -> pending);
        settlement.subscribe((RunCloseListener) closed::add);

        settlement.onEnded(outcome);
        settlement.onEnded(outcome);
        pending.complete(null);

        assertEquals(List.of(outcome), closed);
    }
}
