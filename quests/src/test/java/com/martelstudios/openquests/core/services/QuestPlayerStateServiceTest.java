package com.martelstudios.openquests.core.services;

import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.persistence.PlayerQuestRecord;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import com.martelstudios.openquests.core.persistence.QuestStorageException;
import com.martelstudios.openquests.core.persistence.TestQuestReward;
import com.martelstudios.openquests.core.persistence.disk.DiskQuestStorage;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.rewards.models.PendingRewards;
import com.martelstudios.openquests.core.rewards.stores.PendingRewardStore;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * What a player's record keeps when a write does not go alone or does not go through.
 */
class QuestPlayerStateServiceTest {

    @TempDir
    private Path folder;

    private QuestHarness harness;
    private QuestPlayerStateService service;
    private UUID player;
    private QuestStoreComponent quests;
    private PendingRewardStore rewards;

    /** Run once, as the next record is written: after it was read from memory, before it is stored. */
    private Runnable duringWrite;

    @BeforeEach
    void open() {
        QuestStorage disk = new DiskQuestStorage(folder);
        harness = new QuestHarness((QuestStorage) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {QuestStorage.class}, (proxy, method, args) -> {
            if (method.getName().equals("savePlayer") && duringWrite != null) {
                Runnable once = duringWrite;
                duringWrite = null;
                once.run();
            }
            return method.invoke(disk, args);
        }));
        service = harness.services().getQuestPlayerStateService();
        player = harness.players().connect();
        service.host(player, harness.players().of(player));
        quests = harness.players().of(player).ensureAndGetComponent(harness.players().types().questStore());
        rewards = harness.players().of(player).ensureAndGetComponent(harness.players().types().pendingRewards()).pending;
    }

    @AfterEach
    void close() {
        harness.close();
    }

    @Test
    void aTeamJoinedDuringAWriteIsWrittenByTheNext() {
        UUID joined = UUID.randomUUID();
        quests.setTeam("party", UUID.randomUUID());

        duringWrite = () -> quests.setTeam("party", joined);
        service.saveNow(player);
        service.saveNow(player);

        assertEquals(joined, harness.storage().loadPlayer(player).getTeams().get("party"));
    }

    @Test
    void aRewardOwedDuringAWriteIsWrittenByTheNext() {
        PendingRewards owed = new PendingRewards(harness.register(), new QuestReward[] {new TestQuestReward()});
        quests.setTeam("party", UUID.randomUUID());

        duringWrite = () -> rewards.add(owed);
        service.saveNow(player);
        service.saveNow(player);

        assertEquals(1, harness.storage().loadPlayer(player).getPendingRewards().size());
    }

    @Test
    void whatAFailedWriteLeftIsWrittenByTheNext() {
        UUID team = UUID.randomUUID();
        quests.setTeam("party", team);
        rewards.add(new PendingRewards(harness.register(), new QuestReward[] {new TestQuestReward()}));

        duringWrite = () -> { throw new QuestStorageException("storage blip"); };
        assertThrows(QuestStorageException.class, () -> service.saveNow(player));
        service.saveNow(player);

        PlayerQuestRecord stored = harness.storage().loadPlayer(player);
        assertEquals(team, stored.getTeams().get("party"));
        assertEquals(1, stored.getPendingRewards().size());
    }
}
