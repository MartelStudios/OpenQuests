package com.martelstudios.openquests.extension.quests.reachvalue;

import com.hypixel.hytale.builtin.crafting.window.BenchWindow;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The tier a bench reaches through the player's own upgrade, vanilla or modded. The server tells
 * nobody when a bench is upgraded, so the player's open bench windows are read instead: closing
 * the window cancels an upgrade, so a tier rising while it stays open is the player's doing.
 */
public class OpenQuestsBenchTierSource extends ValueSource {
    public static final String TYPE = "BenchTier";

    public static final BuilderCodec<OpenQuestsBenchTierSource> CODEC =
        BuilderCodec.builder(OpenQuestsBenchTierSource.class, OpenQuestsBenchTierSource::new)
                    .append(new KeyedCodec<>("Bench", Codec.STRING, true), (source, bench) -> source.bench = bench, source -> source.bench)
                    .addValidator(Validators.nonNull())
                    .addValidator(Validators.nonEmptyString())
                    .documentation("Bench id from the block's Bench.Id, such as Workbench or Fishing_Bench.")
                    .add()
                    .documentation("Reads the tier a bench reaches by an upgrade made while the player keeps it open.")
                    .build();

    private String bench;

    /**
     * The tier each open window showed when first read. A window is opened anew each time, so
     * every opening starts from the tier it shows.
     */
    private final Map<Object, Integer> openedAt = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * @return the bench id, as the block's {@code Bench.Id} gives it.
     */
    public String getBench() {
        return bench;
    }

    @Override
    public int read(@Nonnull Ref<EntityStore> player, @Nonnull Store<EntityStore> store) {
        Player component = store.getComponent(player, Player.getComponentType());
        if (component == null) return 0;

        int tier = 0;
        for (var window : component.getWindowManager().getWindows()) {
            if (window instanceof BenchWindow benchWindow && matches(benchWindow)) {
                // The window data is the one place a bench's tier is public, and upgrades update it
                var level = benchWindow.getData().get("tierLevel");
                if (level == null) continue;

                int now = level.getAsInt();
                tier = Math.max(tier, upgradedTier(benchWindow, now));
            }
        }
        return tier;
    }

    /**
     * @return the tier a window shows now when it is above the one it showed when first read, else 0.
     */
    int upgradedTier(@Nonnull Object window, int now) {
        return now > openedAt.computeIfAbsent(window, opened -> now) ? now : 0;
    }

    private boolean matches(@Nonnull BenchWindow window) {
        var blockType = window.getBlockType();
        return blockType != null && blockType.getBench() != null && bench.equals(blockType.getBench().getId());
    }

    @Nonnull
    @Override
    public Message title(int target) {
        return Message.translation("openquests.quest.default.reach-value.bench-tier").param("bench", bench).param("quantity", target);
    }
}
