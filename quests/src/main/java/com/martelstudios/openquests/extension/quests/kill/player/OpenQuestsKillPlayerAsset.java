package com.martelstudios.openquests.extension.quests.kill.player;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

import javax.annotation.Nullable;

/**
 * Kill a number of players, optionally a designated one. The target is a username or a uuid, and
 * is left out to mean any player.
 */
public class OpenQuestsKillPlayerAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsKillPlayerAsset> CODEC =
        BuilderCodec.builder(OpenQuestsKillPlayerAsset.class, OpenQuestsKillPlayerAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("PlayerToKill", Codec.STRING), (asset, player) -> asset.playerToKill = player, asset -> asset.playerToKill)
                    .documentation("Username or UUID of the player to kill, with any player counting when omitted or empty.")
                    .add()
                    .documentation("Defines a quest for killing players.")
                    .build();

    @Nullable
    protected String playerToKill;

    private OpenQuestsKillPlayerAsset() {}

    @Override
    public KillPlayerQuestProgression.Builder builder() {
        return new KillPlayerQuestProgression.Builder(this);
    }

    /**
     * @return the username or uuid to hunt, or {@code null} when any player counts.
     */
    @Nullable
    public String getPlayerToKill() {
        return playerToKill;
    }
}
